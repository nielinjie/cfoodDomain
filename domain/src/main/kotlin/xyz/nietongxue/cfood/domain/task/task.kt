package xyz.nietongxue.cfood.domain.task

import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.logging.Logger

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
     * 任务退回。
     */
    fun back(task: T)

    /**
     * 任务完成，交还。
     */
    fun finish(task: T)

    fun state(task: T): TaskState?
    fun progress(task: T): Int?
    fun progress(task: T, value: Int)
}

/**
 * 任务管理器公共实现：统一维护任务列表与状态流转（Waiting -> Progress -> Finished）。
 */
abstract class BaseTaskManager<T : Task> : TaskManager<T> {
    protected open val logger: Logger = Logger("TaskManager")

    val tasks = mutableListOf<T>()
    val states = mutableMapOf<Id, TaskState>()

    /**
     * 登记新任务，初始状态为 Waiting。
     */
    fun request(vararg newTasks: T) {
        newTasks.forEach { task ->
            tasks.add(task)
            states[task.id] = TaskState.Waiting
        }
    }

    fun getTaskById(id: Id): T? {
        return tasks.firstOrNull { it.id == id }
    }
    override fun state(task: T): TaskState? {
        return states[task.id]
    }

    override fun dispatch(acceptId: String): T? {
        return tasks.firstOrNull { states[it.id] == TaskState.Waiting }?.also { task ->
            states[task.id] = TaskState.Progress(0)
            logger.info("dispatch task - $task")
        }
    }

    override fun back(task: T) {
        states[task.id] = TaskState.Waiting
        logger.info("back task - $task")
    }

    override fun finish(task: T) {
        states[task.id] = TaskState.Finished
        logger.info("finish task - $task")
    }

    override fun progress(task: T): Int? {
        return when (val state = state(task)) {
            is TaskState.Progress -> state.progress
            is TaskState.Finished -> 100
            null -> null
            else -> 0
        }
    }

    override fun progress(task: T, value: Int) {
        if (states[task.id] is TaskState.Progress) {
            states[task.id] = TaskState.Progress(value)
        }
    }
}


interface TaskHandle<T : Task> {
    var task: T?
    val manager: TaskManager<T>
    fun state(): TaskState? {
        return task?.let { manager.state(it) }
    }

    fun progress(value: Int) {

    }

    fun progress(): Int? {
        return when (val state = state()) {
            is TaskState.Progress -> state.progress
            is TaskState.Finished -> 100
            null -> null
            else -> 0
        }
    }
}

/**
 * 任务状态
 */
interface TaskState {
    object Waiting : TaskState
    object Finished : TaskState
    data class Progress(val progress: Int) : TaskState
}

/**
 * 任务状态更新
 */
@JsExport
abstract class TaskStateUpdate(open val taskId: String) : Action

/**
 * 检查任务动作
 */
@JsExport
abstract class CheckTaskAction : Action
