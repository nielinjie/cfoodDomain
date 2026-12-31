package xyz.nietongxue.cfood.domain.staff

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.carry.CarryAbility
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.logistic.LogisticAbility
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.logistic.LogisticTask
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World

/**
 * 搬运工
 * 一般是在后台活动。
 * actionSeq -
 *  1. 检查物流任务
 *  2. (loop)
 *  3. 物流任务分解
 *      1. 找到 object
 *      2. 找到 path
 *      3. move to object
 *      4. carry
 *      5. move to dest
 *      6. drop/transform
 */
class Carrier(
    val objectService: ObjectService,
    val logisticService: LogisticService,
    val locationService: LocationService,
    val world: World,
    val actor: Actor,
) : Job, TaskHandle<LogisticTask> {

    override val name: String = "carrier"

    override var task: LogisticTask? = null

    override val manager: TaskManager<LogisticTask> = logisticService


    override val initActions: List<Action> = listOf(CheckLogisticTaskAction)


    override val abilities: List<Ability> = listOf(
        MoveAbility(actor, this, objectService, locationService, world),
        CarryAbility(actor, this, objectService, locationService,world.houseService),
        LogisticAbility(actor, this, logisticService, objectService, locationService, world.localMap!!, world)
    )

}

object CheckLogisticTaskAction : CheckTaskAction()
data class LogisticTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)