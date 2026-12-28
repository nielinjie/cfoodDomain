package xyz.nietongxue.cfood.domain.action

import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.NotMe
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.HasHealth
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.world.World

/**
 * 动作接口
 */
interface Action

/**
 * 动作结果
 */
data class ActionResult(
    val effects: List<ActionOperation>,
    val stepPass: Boolean = true
) {
    constructor(vararg effects: ActionOperation) : this(effects.toList())

    fun right(): DoAction = Either.Right<NotMe, ActionResult>(this)
}

/**
 * 动作操作 - 对 action queue 的操作
 */
sealed class ActionOperation {
    data class ReplaceHead(val actions: List<Action>) : ActionOperation() {
        constructor(vararg actions: Action) : this(actions.toList())
    }

    object Consume : ActionOperation()
    data class Insert(val actions: List<Action>) : ActionOperation() {
        constructor(vararg actions: Action) : this(actions.toList())
    }

    data class Append(val actions: List<Action>) : ActionOperation() {
        constructor(vararg actions: Action) : this(actions.toList())
    }

    data class MoveToEnd(val action: Action) : ActionOperation()

    data class ListenLoop(val toActions: List<Action>, val listenAction: Action) : ActionOperation()
}


typealias DoAction = Either<NotMe, ActionResult>

/**
 * 能力抽象类 - 对特定 action 动作的实现
 */
abstract class Ability {


    protected val logger = getLogger<Ability>()
    protected val logging = ActionLogging


    fun notMe() = Either.Left<NotMe, ActionResult>(NotMe)

    /**
     * 执行动作
     */
    abstract fun act(action: Action): DoAction


    protected fun logEvent(actor: String, message: String, vararg objs: String) {
        logging.event(actor, message, objs.toList())
        logger.info("[$actor] $message ${objs.joinToString()}")
    }


    protected fun logTrace(actor: String, message: String, vararg objs: String) {
        logging.trace(actor, message, objs.toList())
        logger.trace("[$actor] $message ${objs.joinToString()}")
    }

    protected fun logMutter(actor: String, message: String, vararg objs: String) {
        logging.mutter(actor, message, objs.toList())
        logger.debug("[$actor] $message ${objs.joinToString()}")
    }

    /*
     * 动作操作 - 对 action queue 的操作，TODO 考虑命名为更显眼的名称。
     * 有三类 -
     * 1. 完成 - finish
     * 2. 转换为（立即） - changeTo、insert、keep
     * 3. 转换为（空闲时） - nextTure
     */

    /**
     * 完成动作
     */
    protected fun finish(): DoAction {
        return ActionResult(ActionOperation.Consume).right()
    }

    /**
     * 当前动作放到最后等待（循环监听）
     */
    protected fun Action.nextTure(): DoAction {
        return ActionResult(ActionOperation.MoveToEnd(this)).right()
    }

    /**
     * 插入其他动作,当前动作放到最后，
     */
    protected fun Action.changeAndNextTure(toActions: List<Action>): DoAction {
        return ActionResult(ActionOperation.MoveToEnd(this), ActionOperation.Insert(toActions)).right()
    }

    protected fun Action.changeAndNextTure(vararg toActions: Action): DoAction {
        return ActionResult(ActionOperation.MoveToEnd(this), ActionOperation.Insert(toActions.toList())).right()
    }

    /**
     * 改变动作为一系列新动作
     */
    protected fun changeTo(vararg toActions: Action): DoAction {
        return ActionResult(ActionOperation.ReplaceHead(toActions.toList())).right()
    }

    protected fun changeTo(toActions: List<Action>): DoAction {
        return ActionResult(ActionOperation.ReplaceHead(toActions.toList())).right()
    }


    /**
     * 插入动作到队列头部，保留当前动作。
     */
    protected fun insert(actions: List<Action>): DoAction {
        return ActionResult(ActionOperation.Insert(actions)).right()
    }

    protected fun insert(vararg actions: Action): DoAction {
        return insert(actions.toList())
    }

    /**
     * 继续做同一件事
     */
    protected fun Action.keep(): DoAction {
        return ActionResult(ActionOperation.ReplaceHead(listOf(this))).right()
    }
}

/**
 * Actor - 使用 action 实现动作的对象
 */
abstract class Actor(
    val id: String,
    val world: World
) : HasJobs {
    val queue: MutableList<Action> = mutableListOf()
    val history: MutableList<Action> = mutableListOf()


    /**
     * 挂载 job 的初始动作。
     * 由子类在自己的 init 中调用，保证 job 依赖的状态（如 jobNames）已就绪。
     */
    fun initQueue() {
        this.queue.addAll(jobs.flatMap { it.initActions })
    }

    fun abilities(): List<Ability> {
        return this.jobs.flatMap { it.abilities }
    }

    fun current(): Action? = queue.firstOrNull()

    fun tick() {
        val act = current() ?: return
        world.localMap ?: return
        val healthEnough = (this !is HasHealth) || (this is HasHealth && this.health > 0)
        if (!healthEnough) {
            ActionLogging.trace(this.id, "health not enough", listOf())
        }
        this.doOneAction(act)?.also { result ->
            result.effects.forEach { effect ->
                when (effect) {
                    is ActionOperation.Consume -> queue.removeFirstOrNull()
                    is ActionOperation.ReplaceHead -> {
                        queue.removeFirstOrNull()
                        queue.addAll(0, effect.actions)
                    }

                    is ActionOperation.Append -> queue.addAll(effect.actions)
                    is ActionOperation.MoveToEnd -> {
                        queue.removeFirstOrNull()
                        queue.add(effect.action)
                    }

                    is ActionOperation.ListenLoop -> {
                        queue.removeFirstOrNull()
                        queue.addAll(effect.toActions + effect.listenAction)
                    }

                    is ActionOperation.Insert -> {
                        queue.addAll(0, effect.actions)
                    }
                }
            }
            if (!result.stepPass) tick()
        }
    }

    fun doOneAction(action: Action): ActionResult {
        for (worker in abilities()) {
            when (val result = worker.act(action)) {
                is Either.Left<*, *> -> continue
                is Either.Right<*, *> -> return result.value as ActionResult
            }
        }
        console.log("debugging actions")
        console.log(this.abilities())
        error("no worker for ${action::class.simpleName}, actor = ${this::class.simpleName} and staff = ${(this as? Staff)?.name}")
    }
}

/**
 * Ability 扩展函数 - event 和 trace
 */
fun DoAction.event(message: String): DoAction {
    ActionLogging.event(message)
    return this
}

fun DoAction.event(actor: String, message: String, vararg objs: String): DoAction {
    ActionLogging.event(actor, message, objs.toList())
    return this
}

fun DoAction.shop(actor: String, message: String, vararg objs: String): DoAction {
    ActionLogging.shop(actor, message, objs.toList())
    return this
}

fun DoAction.trace(message: String): DoAction {
    ActionLogging.trace(message)
    return this
}

fun DoAction.trace(actor: String, message: String, vararg objs: String): DoAction {
    ActionLogging.trace(actor, message, objs.toList())
    return this
}

fun DoAction.mutter(message: String): DoAction {
    ActionLogging.mutter(message)
    return this
}

fun DoAction.mutter(actor: String, message: String, vararg objs: String): DoAction {
    ActionLogging.mutter(actor, message, objs.toList())
    return this
}

