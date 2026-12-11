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
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.deliver.DeliverTaskHandleAbility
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
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World

class Waiter(
    val objectService: ObjectService,
    val deliverService: DeliverService,
    val locationService: LocationService,
    world: World,
    val actor: Actor,
) : Job, TaskHandle<DeliverTask> {


    override var task: DeliverTask? = null


    override val initActions: List<Action> = listOf(CheckDeliverTaskAction)


    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, objectService, locationService),
            CarryAbility(actor, this, objectService, locationService),
            DeliverTaskHandleAbility(actor, this, this, deliverService)
        )

}

object CheckDeliverTaskAction : CheckTaskAction()
data class DeliverTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)