package xyz.nietongxue.cfood.domain.deliver

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.carry.TransformFromAction
import xyz.nietongxue.cfood.domain.carry.TransformToAction
import xyz.nietongxue.cfood.domain.location.Relative
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.staff.CheckDeliverTaskAction
import xyz.nietongxue.cfood.domain.staff.DeliverTaskStateUpdate
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.station.rangerToCounterAction
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.Names.COUNTER
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.world


fun DeliverTask.toActions(actor: Actor, world: World): List<Action> {
    val toLocation = this.location
    val fromStation =
        (world.stuffService.getStuff("$FACILITY:type:$COUNTER") as? Station) ?: error("not a counter there")
    val fromLocation = Relative("$FACILITY:type:$COUNTER")
    return listOf(
        moveAction((actor as HasLocation).location, fromLocation, world),
        TransformFromAction(
            fromLocation,
            this.objId,
            fromStation.id
        ),
        moveAction(fromLocation, toLocation, world),
        TransformToAction(
            toLocation,
            objId,
            this.customerId
        ),
        DeliverTaskStateUpdate(this.id),
        rangerToCounterAction(this.location, world)
    )
}


class DeliverTaskHandleAbility(
    val actor: Actor,
    val job: Job,
    val taskHandle: TaskHandle<DeliverTask>,
    val deliverService: DeliverService
) : Ability() {
    override fun act(
        action: Action,
        map: GameMap
    ): DoAction {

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


