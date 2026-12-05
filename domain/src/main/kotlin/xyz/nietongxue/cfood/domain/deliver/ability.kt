package xyz.nietongxue.cfood.domain.deliver

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.action.trace
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.MoveAction
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate


fun DeliverTask.toActions():List<Action> {
    return listOf(
        MoveAction(TODO(),TODO())
    )
}


class DeliverTaskHandleAbility(
    val actor: Actor,
    val taskHandle: TaskHandle<DeliverTask>,
    val deliverService: DeliverService
) : Ability() {
    override fun act(
        action: Action,
        map: GameMap
    ): DoAction {

        return when (action) {
            is TaskStateUpdate -> {
                if (taskHandle.task == null) error("no task")
                deliverService.finish(taskHandle.task as DeliverTask)
                taskHandle.task = null
                finish().event(actor.id, "任务执行完成", action.taskId)
            }

            is CheckTaskAction -> {
                if(actor !is Movable) error("not movable")

                if(taskHandle.task !=null){
                    action.nextTurn().trace(actor.id, "已有任务进行中")
                }else{
                    val task = deliverService.dispatch(actor.id)
                    if(task!=null){
                        taskHandle.task = task
                        val actions = task.toActions()
                        action.nextTurn(actions).event(actor.id, "接取任务",task.id)
                    }else{
                        action.nextTurn().trace(actor.id, "没有可接取任务")
                    }
                }
            }

            else -> notMe()
        }
    }
}


