package xyz.nietongxue.cfood.domain.deliver

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.carry.LoadFromAction
import xyz.nietongxue.cfood.domain.carry.PutToAction
import xyz.nietongxue.cfood.domain.carry.TransformFromAction
import xyz.nietongxue.cfood.domain.carry.TransformToAction
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.location.Relative
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.gotoAction
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.staff.CheckDeliverTaskAction
import xyz.nietongxue.cfood.domain.staff.DeliverTaskStateUpdate
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.station.rangerToCounterAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.world.Names.COUNTER
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.world


fun DeliverTask.toActions(actor: Actor, world: World): List<Action> {
    val fromStation =
        (world.stuffService.getStuff("$FACILITY:type:$COUNTER") as? Station) ?: error("not a counter there")
    val toFacility = world.houseService.getFacility(accepter) as Facility
    return listOf(
        gotoAction(fromStation),
        LoadFromAction(objId, fromStation.id),
        TransformFromAction(
            this.objId,
            fromStation.id
        ),
        gotoAction(toFacility),
        PutToAction(objId, toFacility.id),
        TransformToAction(
            objId,
            this.customerId
        ),
        DeliverTaskStateUpdate(this.id),
        rangerToCounterAction(world)
    )
}


class DeliverTaskHandleAbility(
    val actor: Actor,
    val job: Job,
    val taskHandle: TaskHandle<DeliverTask>,
    val deliverService: DeliverService
) : Ability() {
    override fun act(action: Action): DoAction {

        return when (action) {
            is DeliverTaskStateUpdate -> {
                if (taskHandle.task == null) error("no task")
                deliverService.finish(taskHandle.task as DeliverTask)
                taskHandle.task = null
                finish().event(actor.id, "任务执行完成", action.taskId)
            }

            is CheckDeliverTaskAction -> {
                if (actor !is Movable) error("not movable")

                if (taskHandle.task != null) {
                    action.nextTure().mutter(actor.id, "已有任务进行中")
                } else {
                    val task = deliverService.dispatch(actor.id)
                    if (task != null) {
                        taskHandle.task = task
                        val actions = task.toActions(actor, world = world!!)
                        action.changeAndNextTure(actions).event(actor.id, "接取任务", task.id)
                    } else {
                        action.nextTure().mutter(actor.id, "没有可接取任务")
                    }
                }
            }

            else -> notMe()
        }
    }
}


