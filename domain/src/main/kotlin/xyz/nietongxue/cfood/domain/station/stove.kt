package xyz.nietongxue.cfood.domain.station

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.Port
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.Size
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.operation.OperateAbility
import xyz.nietongxue.cfood.domain.operation.OperateTaskHandleAbility
import xyz.nietongxue.cfood.domain.operation.OperationTask
import xyz.nietongxue.cfood.domain.operation.OperationTaskHandle
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.world.World

/**
 * 炉灶工作站 - 负责加工操作
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class Stove(
    override val name: Name,
    id: Id = v7(),
    override val location: Location,
    override val size: Size,
    override val ports: List<Port>,
    val orchestrateService: OrchestrateService,
    val objectService: ObjectService,
    val logisticService: LogisticService,
    world: World
) : Actor(id, world), Station, TaskHandle<OperationTask> {
    
    override var task: OperationTask? = null
    
    fun init() {
        // 添加检查任务动作到队列
        queue.add(CheckTaskAction)
    }
    
    override val abilities: List<Ability> = listOf(
        OperateAbility(
            this@Stove,
            this@Stove,
            this@Stove,
            logisticService,
            objectService,
            orchestrateService = orchestrateService,
            world
        ),
        OperateTaskHandleAbility(
            this@Stove,
            this@Stove,
            this@Stove,
            logisticService,
            objectService,
            orchestrateService = orchestrateService,
            world
        )
    )
}
