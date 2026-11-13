package xyz.nietongxue.cfood.domain.operation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import xyz.nietongxue.cfood.domain.*
import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.common.base.stuff


interface OperationHandler {
    val task: Operation
}

/**
 * 执行步骤的能力。
 */
class OperateAbility(
    val actor: Actor,
    val operationTaskHandle: OperationTaskHandle,
    val hasLocation: HasLocation,
    val logisticService: LogisticService,
    val objectService: ObjectService,
    val orchestrateService: OrchestrateService,

    val world: World
) : Ability() {

    fun OperationTask.toActions(): List<Action> {
        return listOf(
            RequestInputAction(),
            CheckInputAction(),
        )
    }

    fun Operation.toActions(inputs: List<Object>): List<Action> {
        return listOf(
            OperationAction(this, 0, System.currentTimeMillis()),
            TaskStateUpdate(this.id)
        )
    }

    context(map: GameMap)
    override fun act(action: Action): DoAction {
        return when (action) {
            //处理操作本身的能力。
            is RequestInputAction -> {
                require(operationTaskHandle.task != null)
                val tasks = operationTaskHandle.task!!.operation.consume.group().map { (productId, quantity) ->
                    logisticService.logisticTransformRequest(productId, quantity, operationTaskHandle as Station)
                }
                finish().event(actor.id, "提交材料请求", *tasks.toTypedArray())
            }

            is CheckInputAction -> {
                if (operationTaskHandle.task == null) return ActionResult(ActionOperation.Consume).right()
                val existed = objectService.getByOwner(actor.id)
                when (val checkInput = operationTaskHandle.task!!.operation.checkInput(existed)) {
                    is Either.Left -> action.nextTurn().trace("check input not satisfied - ${checkInput.left()}")

                    is Either.Right -> {
                        checkInput.value.forEach {
                            objectService.consume(it.id, actor.id)
                        }
                        action.nextTurn(
                            operationTaskHandle.task!!.operation.toActions(checkInput.value),
                        ).event("输入已满足")
                    }
                }
            }

            is OperationAction -> {
                val startedTime = action.startedTime
                val operation = action.operation
                val time = System.currentTimeMillis() - startedTime
                val progress = (time.toDouble() / operation.time.toMillis()) * 100
                if (progress >= 100) {
                    val product = operation.product
                    objectService.product(product.id, 1, hasLocation.location, stuff("orderId" to operation.orderId))
                    logisticService.logisticTransformRequest(product.id, 1, world.getStation("counter")!!)
                    finish().event(actor.id, "任务完成 - ${action.operation}")
                } else {
                    action.also {
                        it.progress = progress.toInt()
                    }.keep().trace("任务进行中 - ${action.operation}, progress = $progress")
                }
            }
            //处理关于任务执行的能力。
            is TaskStateUpdate -> {
                require(operationTaskHandle.task != null)
                orchestrateService.finish(operationTaskHandle.task!!)
                operationTaskHandle.task = null
                finish().event(actor.id, "任务执行完成", action.taskId)
            }

            is CheckTaskAction -> {
                if (operationTaskHandle.task != null) action.nextTurn().trace("已有任务进行中")
                else {
                    val task = orchestrateService.dispatch(actor.id)
                    if (task != null) {
                        operationTaskHandle.task = task
                        action.nextTurn(task.toActions()).event(actor.id, "接受任务", task.id)
                    } else action.nextTurn().trace("无任务可接")
                }
            }

            else -> {
                notMe
            }
        }
    }
}