package xyz.nietongxue.cfood.domain.logistic

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState

/**
 * 物流服务 - 管理物流任务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class LogisticService : TaskManager {
    private val logger = getLogger<LogisticService>()

    val tasks = mutableListOf<LogisticTask>()
    val states = mutableMapOf<Id, TaskState>()

    fun getTaskById(id: Id): Task? {
        return tasks.firstOrNull { it.id == id }
    }

    fun logisticRequest(productId: String, quantity: Int, dest: Location) {
        val task = LogisticUnloadTask(productId = productId, quantity = quantity, dest = dest)
        tasks.add(task)
        states[task.id] = TaskState.Waiting
        logger.info("logistic task created - $task")
    }

    fun logisticTransformRequest(productId: String, quantity: Int, dest: Station): String {
        val task = LogisticTransformTask(productId = productId, quantity = quantity, destStation = dest)
        tasks.add(task)
        states[task.id] = TaskState.Waiting
        logger.info("logistic transform task created - $task")
        return task.id
    }

    override fun dispatch(acceptId: String): Task? {
        return tasks.firstOrNull { task ->
            states[task.id] == TaskState.Waiting
        }?.also { task ->
            states[task.id] = ProcessingLogistic(acceptId, listOf())
        }?.also {
            logger.info("dispatch task - $it")
        }
    }

    override fun finish(task: Task) {
        require(task is LogisticTask)
        states[task.id] = TaskState.Finished
        logger.info("finish task - $task")
    }
}

/**
 * 任务处理器接口
 */
interface TaskHandle<T : Task> {
    var task: T?
}
