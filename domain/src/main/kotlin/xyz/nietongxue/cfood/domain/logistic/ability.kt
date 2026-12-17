package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.carry.LoadAction
import xyz.nietongxue.cfood.domain.carry.TransformToAction
import xyz.nietongxue.cfood.domain.carry.UnloadAction
import xyz.nietongxue.cfood.domain.facility.rangerToStorageAction
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.MoveAction
import xyz.nietongxue.cfood.domain.move.PathPlan
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.staff.CheckLogisticTaskAction
import xyz.nietongxue.cfood.domain.staff.LogisticTaskStateUpdate
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World

/**
 * 物流能力
 */
class LogisticAbility(
    val actor: Actor,
    val job: Job,
    val logisticService: LogisticService,
    val objectService: ObjectService,
    val locationService: LocationService,
    val localMap: GameMap,
    val world: World
) : Ability() {

    private fun LogisticUnloadTask.toActions(actor: Movable): List<Action> {
        val obj = objectService.getOneFree(this.productId)?.id ?: return listOf()
        val objLocation = objectService.getLocation(obj)

        return listOf(
            MoveAction(
                objLocation,
                PathPlan.create(
                    locationService.position(actor.location),
                    locationService.position(objLocation),
                    localMap
                )
            ),
            LoadAction(objLocation, obj),
            MoveAction(
                this.dest,
                PathPlan.create(locationService.position(objLocation), locationService.position(this.dest), localMap)
            ),
            UnloadAction(this.dest),
            LogisticTaskStateUpdate(this.id),
            rangerToStorageAction(this.dest, world = world)
        )
    }

    private fun LogisticTransformTask.toActions(actor: Movable): List<Action> {
        val obj = objectService.getOneFree(this.productId)?.id ?: return listOf<Action>().also {
            logTrace((actor as Actor).id, "没有可用的 ${this.productId}")
        }
        val objLocation = objectService.getLocation(obj)

        return listOf(
            MoveAction(
                objLocation,
                PathPlan.create(
                    locationService.position(actor.location),
                    locationService.position(objLocation),
                    localMap
                )
            ),
            LoadAction(objLocation, obj),
            MoveAction(
                this.dest,
                PathPlan.create(
                    locationService.position(objLocation),
                    locationService.position(this.dest),
                    localMap
                )
            ),
            TransformToAction(
                this.dest,
                obj,
                this.accepter
            ),
            LogisticTaskStateUpdate(this.id)
            ,
            rangerToStorageAction(this.dest, world = world)
        )
    }

    override fun act(action: Action, map: GameMap): DoAction {
        return if (job is TaskHandle<*>) {
            when (action) {
                is LogisticTaskStateUpdate -> {
                    if (job.task == null) error("No task")
                    logisticService.finish(job.task as LogisticTask)
                    job.task = null
                    logEvent(actor.id, "任务执行完成", action.taskId)
                    finish()
                }

                is CheckLogisticTaskAction -> {
                    if (job.task != null) {
                        logMutter(actor.id, "已有任务进行中")
                        action.nextTure()
                    } else {
                        val task = logisticService.dispatch(actor.id)
                        if (actor !is Movable) error("Not movable")

                        if (task != null) {
                            @Suppress("UNCHECKED_CAST")
                            (job as TaskHandle<LogisticTask>).task = task

                            val actions = when (task) {
                                is LogisticUnloadTask -> task.toActions(actor)
                                is LogisticTransformTask -> task.toActions(actor)
                                else -> error("Unknown task type")
                            }

                            if (actions.isEmpty()) action.nextTure()
                            else {
                                logEvent(actor.id, "接受任务", task.id)
                                action.changeAndNextTure(actions)
                            }
                        } else {
                            logMutter(actor.id, "没有可以承担的任务")
                            action.nextTure()
                        }
                    }
                }

                else -> notMe()
            }
        } else notMe()
    }
}
