package xyz.nietongxue.cfood.domain.action

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.common.base.LogLevel
import xyz.nietongxue.common.base.Record
import xyz.nietongxue.common.response.ResponseChainResult


/**
 * 对特定 action 动作的实现。
 * 对 Action 的处理，体现了 Actor 的能力，所以叫 ability
 */

abstract class Ability {
    typealias DoAction = Either<ResponseChainResult.NotMe, ActionResult>

    context(map: GameMap)
    abstract fun act(action: Action): DoAction

    val notMe = ResponseChainResult.NotMe.left()
    val logging = ActionLogging

    fun DoAction.event(message: String): DoAction {
        return this.also {
            logging.event(message)
        }
    }

    fun DoAction.trace(message: String): DoAction {
        return this.also {
            logging.trace(message)
        }
    }

    fun ActionResult.done(): DoAction {
        return this.right()
    }

    fun ActionOperation.done(): DoAction {
        return ActionResult(this).right()
    }

    fun List<ActionOperation>.done(): DoAction {
        return ActionResult(this).right()
    }

    /**
     * 当前动作完成。放到最后等待。比如循环监听类动作。
     */
    fun Action.nextTurn() = ActionResult(ActionOperation.MoveToEnd(this)).done()

    /**
     * 当前动作完成。放到最后等待。比如循环监听类动作。
     */
    fun Action.nextTurn(toActions: List<Action>) =
        ActionResult(ActionOperation.ListenLoop(toActions, this)).done()

    /**
     * 当前动作完成。下一件。
     */
    fun finish() = ActionResult(ActionOperation.Consume).done()

    /**
     * 改变动作，比如分解了当前动作，变成一波步骤动作。
     */

    fun changeTo(vararg toActions: Action) = ActionResult(ActionOperation.ReplaceHead(toActions.toList())).done()

    /**
     * 插入动作，然后继续做同一件事。比如插入一些前置条件动作，然后再试。
     */
    fun Action.insert(vararg toActions: Action) = changeTo(*toActions, this)

    /**
     * 继续做同一件事。
     */
    fun Action.keep() = ActionResult(ActionOperation.ReplaceHead(listOf(this))).done()

}

object ActionLogging : Logging() {
    override val logger = LoggerFactory.getLogger(this::class.java)!!
}

abstract class Logging {
    val records = mutableListOf<Record<String>>()
    abstract val logger: Logger
    fun trace(msg: String) {
        records.add(Record(msg, level = LogLevel.TRACE))
        logger.trace(msg)
    }

    fun event(message: String) {
        records.add(Record(message, level = LogLevel.INFO))
        logger.info(message)
    }
}