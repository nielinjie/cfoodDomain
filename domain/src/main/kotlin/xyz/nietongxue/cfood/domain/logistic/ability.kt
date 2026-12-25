package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.action.trace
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
import kotlin.math.log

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
        //TODO 在展开任务时锁定对象，有潜在问题。到锁定时有可能变化。如果此时没有可用对象，如何展开任务？考虑改进为在子任务中寻找、锁定对象。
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
        //TODO 在展开任务时锁定对象，有潜在问题。到锁定时有可能变化。如果此时没有可用对象，如何展开任务？考虑改进为在子任务中寻找、锁定对象。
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
            LogisticTaskStateUpdate(this.id),
            rangerToStorageAction(this.dest, world = world)
        )
    }

    override fun act(action: Action): DoAction {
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

                            if (actions.isEmpty()) {
                                logisticService.back(task)
                                job.task = null
                                action.nextTure().trace(actor.id, "此时不能执行任务。")
                            } else {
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
