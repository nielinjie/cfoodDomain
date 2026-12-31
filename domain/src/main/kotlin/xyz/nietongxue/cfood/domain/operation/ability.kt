package xyz.nietongxue.cfood.domain.operation

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.base.percent
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.station.CheckOperationTaskAction
import xyz.nietongxue.cfood.domain.station.OperationTaskStateUpdate
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.station.counterLocation
import xyz.nietongxue.cfood.domain.station.counterStuffStr
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.world.World

/**
 * 操作任务处理器接口
 */
interface OperationTaskHandle {
    var task: OperationTask?
}

/**
 * 操作任务
 */
data class OperationTask(
    override val id: Id,
    val operation: Operation
) : Task

/**
 * 请求输入动作
 */
class RequestInputAction : Action

/**
 * 检查输入动作
 */
class CheckInputAction : Action

/**
 * 工艺执行步骤执行动作
 */
class OperationAction(
    val operation: Operation,
    val taskId: String,
    var progress: Int,
    val startedTime: Time,
) : Action


class OperateTaskHandleAbility(
    val actor: Actor, // Actor - 需要动态类型
    val job: Job,
    val operationTaskHandle: TaskHandle<OperationTask>,
    val hasLocation: HasLocation, // HasLocation - 有位置的
    val logisticService: LogisticService,
    val objectService: ObjectService,
    val orchestrateService: OrchestrateService,
    val world: World
) : Ability() {
    fun OperationTask.toActions(): List<Action> {
        return listOf(
            RequestInputAction(),
            CheckInputAction()
        )
    }

    override fun act(action: Action): DoAction {
        return when (action) {


            // 处理关于任务执行的能力
            is OperationTaskStateUpdate -> {
                require(operationTaskHandle.task != null)
                orchestrateService.finish(operationTaskHandle.task!!)
                finish().event(actor.id, "任务执行完成", operationTaskHandle.task!!.id).also {
                    operationTaskHandle.task = null
                }
            }

            is CheckOperationTaskAction -> {
                if (operationTaskHandle.task != null) action.nextTure().mutter(actor.id, "已有任务进行中")
                else {
                    val task = orchestrateService.dispatch(actor.id)
                    if (task != null) {
                        operationTaskHandle.task = (task as OperationTask)
                        action.changeAndNextTure(task.toActions()).event(actor.id, "接受任务", task.id)
                    } else action.nextTure().mutter(actor.id, "无任务可接")
                }
            }

            else -> {
                notMe()
            }

        }
    }
}


/**
 * 执行步骤的能力
 */
class OperateAbility(
    val actor: Actor, // Actor - 需要动态类型
    val job: Job,
    val operationTaskHandle: TaskHandle<OperationTask>,
    val hasLocation: HasLocation, // HasLocation - 有位置的
    val logisticService: LogisticService,
    val objectService: ObjectService,
    val orchestrateService: OrchestrateService,
    val world: World
) : Ability() {

    fun OperationTask.toActions(): List<Action> {
        return listOf(
            RequestInputAction(),
            CheckInputAction()
        )
    }

    fun Operation.toActions(taskId: String, inputs: List<Object>): List<Action> {
        return listOf(
            OperationAction(this, taskId, 0, world.time),
            OperationTaskStateUpdate(this.id)
        )
    }

    override fun act(action: Action): DoAction {
        return when (action) {
            // 处理操作本身的能力
            is RequestInputAction -> {
                require(operationTaskHandle.task != null)
                val tasks = operationTaskHandle.task!!.operation.consume.group().map { (productId, quantity) ->
                    logisticService.logisticSupplyRequest(productId, quantity, actor as Station)
                }
                finish().event(actor.id, "提交材料请求", *tasks.toTypedArray())
            }

            is CheckInputAction -> {
                if (operationTaskHandle.task == null) return finish()

                val existed = objectService.getByOwner(actor.id)
                when (val checkInput = operationTaskHandle.task!!.operation.checkInput(existed)) {
                    is Either.Left -> action.nextTure()
                        .mutter(actor.id, "输入未满足", checkInput.value)

                    is Either.Right -> {
                        checkInput.value.forEach {
                            objectService.consume(it.id, actor.id)
                        }
                        action.changeAndNextTure(
                            operationTaskHandle.task!!.operation.toActions(
                                operationTaskHandle.task!!.id,
                                checkInput.value
                            )
                        ).event(actor.id, "输入已满足")
                    }
                }
            }

            is OperationAction -> {
                val startedTime = action.startedTime.tick
                val operation = action.operation
                val currentTime = world.time.tick
                val time = currentTime - startedTime
//                val progress = ((time * 100 / operation.time.tick)).toInt()
                val progress = percent(time, operation.time.tick)
                operationTaskHandle.manager.progress(operationTaskHandle.task!!, progress)
                if (progress >= 100) {
                    val product = operation.product
                    // 创建产品对象，添加 orderId 标签
                    val obj = objectService.product(
                        product.id,
                        1,
                        actor.id, actor.id,
                        mutableMapOf("orderId" to operation.orderId)
                    ).first()
                    val counter = world.stuffService.getStuff(counterStuffStr) as Station
                    logisticService.logisticTransformRequest(
                        obj = obj,
                        actor as Facility, counter,
                    )
                    finish().event(actor.id, "工序执行完成", action.operation.id)
                } else {
                    action.progress = progress
                    action.keep().trace(actor.id, "任务进行中 - ${action.operation}, progress = $progress")
                }
            }


            else -> {
                notMe()
            }
        }
    }
}
