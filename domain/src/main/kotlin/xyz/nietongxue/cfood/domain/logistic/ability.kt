package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.carry.LoadFromAction
import xyz.nietongxue.cfood.domain.carry.PutToAction
import xyz.nietongxue.cfood.domain.carry.TransformFromAction
import xyz.nietongxue.cfood.domain.carry.TransformToAction
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.rangerToStorageAction
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.GoToAction
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.staff.CheckLogisticTaskAction
import xyz.nietongxue.cfood.domain.staff.LogisticTaskStateUpdate
import xyz.nietongxue.cfood.domain.task.TaskHandle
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


    private fun LogisticSupplyTask.toActions(actor: Actor): List<Action> {
        //TODO 在展开任务时锁定对象，有潜在问题。到锁定时有可能变化。如果此时没有可用对象，如何展开任务？考虑改进为在子任务中寻找、锁定对象。
        val obj = objectService.getOneFree(this.productId)?.id ?: return listOf<Action>().also {
            ActionLogging.trace(actor.id, "没有可用的 ${this.productId}",emptyList())
        }
        val holder = objectService.heldBy[obj]?.let { world.houseService.getFacility(it) } ?: error("no such facility")
        val dest = world.houseService.getFacility(this.to) ?: error("no such facility")

        return listOf(
            GoToAction(
                holder,
            ),
            LoadFromAction(obj, holder.id),
            TransformFromAction(obj, null),
            GoToAction(dest),
            PutToAction(obj, dest.id),
            TransformToAction(
                obj,
                this.to
            ),
            LogisticTaskStateUpdate(this.id),
            rangerToStorageAction(world = world)
        )
    }
    private fun LogisticTransformTask.toActions(actor: Actor): List<Action> {

        val holder = objectService.heldBy[obj]?.let { world.houseService.getFacility(it) } ?: error("no such facility")
        val dest = world.houseService.getFacility(this.to) ?: error("no such facility")

        return listOf(
            GoToAction(
                holder,
            ),
            LoadFromAction(obj, holder.id),
            TransformFromAction(obj, from),
            GoToAction(dest),
            PutToAction(obj, dest.id),
            TransformToAction(
                obj,
                this.to
            ),
            LogisticTaskStateUpdate(this.id),
            rangerToStorageAction(world = world)
        )
    }

    override fun act(action: Action): DoAction {
        return if (job is TaskHandle<*>) {
            when (action) {
                is LogisticTaskStateUpdate -> {
                    if (job.task == null) error("No task")
                    logisticService.finish(job.task as LogisticTask)
                    job.task = null
                    finish().event(actor.id, "任务执行完成", action.taskId)
                }

                is CheckLogisticTaskAction -> {
                    if (job.task != null) {
                        ActionLogging.mutter(actor.id, "已有任务进行中",emptyList())
                        action.nextTure()
                    } else {
                        val task = logisticService.dispatch(actor.id)
                        if (actor !is Movable) error("Not movable")

                        if (task != null) {
                            @Suppress("UNCHECKED_CAST")
                            (job as TaskHandle<LogisticTask>).task = task

                            val actions = when (task) {
                                is LogisticTransformTask -> task.toActions(actor)
                                is LogisticSupplyTask -> task.toActions(actor)
                                else -> error("Unknown task type")
                            }

                            if (actions.isEmpty()) {
                                logisticService.back(task)
                                job.task = null
                                action.nextTure().trace(actor.id, "此时不能执行任务。")
                            } else {
                                ActionLogging.event(actor.id, "接受任务", listOf(task.id))
                                action.changeAndNextTure(actions)
                            }
                        } else {
                            ActionLogging.mutter(actor.id, "没有可以承担的任务",emptyList())
                            action.nextTure()
                        }
                    }
                }

                else -> notMe()
            }
        } else notMe()
    }
}
