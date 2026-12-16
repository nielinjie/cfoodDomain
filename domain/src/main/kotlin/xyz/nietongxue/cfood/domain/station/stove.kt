package xyz.nietongxue.cfood.domain.station

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.operation.OperateAbility
import xyz.nietongxue.cfood.domain.operation.OperateTaskHandleAbility
import xyz.nietongxue.cfood.domain.operation.OperationTask
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World

/**
 * 炉灶工作站 - 负责加工操作
 */
class Stove(
    val orchestrateService: OrchestrateService,
    val objectService: ObjectService,
    val logisticService: LogisticService,
    val world: World,
    val actor: Actor,
) : Job, TaskHandle<OperationTask> {

    override val name: String = "stove"

    override var task: OperationTask? = null

    override val manager: TaskManager<OperationTask> = orchestrateService

    override val initActions: List<Action> =
        // 添加检查任务动作到队列
        listOf(CheckOperationTaskAction)


    override val abilities: List<Ability> =
        // Station 既承担动作的 actor，也提供操作产物的落地位置
        listOf(
            OperateAbility(
                actor = actor,
                job = this,
                operationTaskHandle = this,
                hasLocation = actor as Station,
                logisticService = logisticService,
                objectService = objectService,
                orchestrateService = orchestrateService,
                world = world
            ),
            OperateTaskHandleAbility(
                actor = actor,
                job = this,
                operationTaskHandle = this,
                hasLocation = actor as Station,
                logisticService = logisticService,
                objectService = objectService,
                orchestrateService = orchestrateService,
                world = world
            )
        )

}
object CheckOperationTaskAction: CheckTaskAction()
data class OperationTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)