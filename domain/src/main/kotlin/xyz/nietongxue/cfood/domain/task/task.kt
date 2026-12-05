package xyz.nietongxue.cfood.domain.task

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.HasId

/**
 * 任务接口
 */
interface Task : HasId

/**
 * 任务管理器接口
 */
interface TaskManager<T : Task> {
    /**
     * 任务分配给xxx。
     */
    fun dispatch(acceptId: String): T?

    /**
     * 任务完成，交还。
     */
    fun finish(task: T)
}

interface TaskHandle<T : Task> {
    var task: T?
}

/**
 * 任务状态
 */
interface TaskState {
    object Waiting : TaskState
    object Finished : TaskState
}

/**
 * 任务状态更新
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class TaskStateUpdate(val taskId: String) : Action

/**
 * 检查任务动作
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
object CheckTaskAction : Action
