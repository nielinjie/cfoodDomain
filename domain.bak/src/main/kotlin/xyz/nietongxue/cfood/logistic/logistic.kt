package xyz.nietongxue.cfood.logistic

import org.slf4j.Logger
import org.slf4j.LoggerFactory.getLogger
import xyz.nietongxue.cfood.Location
import xyz.nietongxue.cfood.Task
import xyz.nietongxue.cfood.TaskState
import xyz.nietongxue.cfood.TaskState.Finished
import xyz.nietongxue.cfood.TaskState.Waiting
import xyz.nietongxue.cfood.station.Station
import xyz.nietongxue.common.base.Id

class LogisticService(
) : xyz.nietongxue.cfood.TaskManager {


    val logger: Logger = getLogger(this::class.java)

    val tasks = mutableListOf<LogisticTask>()
    val states = mutableMapOf<Id, TaskState>()
    fun logisticRequest(productId: String, quantity: Int, dest: Location) {
        val task = LogisticUnloadTask(productId = productId, quantity = quantity, dest = dest)
        tasks.add(task)
        states[task.id] = Waiting
        logger.info("logistic task created -  $task")
    }

    fun logisticTransformRequest(productId: String, quantity: Int, dest: Station): String {
        val task = LogisticTransformTask(productId = productId, quantity = quantity, destStation = dest)
        tasks.add(task)
        states[task.id] = Waiting
        logger.info("logistic transform task created - $task")
        return task.id
    }

    override fun dispatch(acceptId: Id): LogisticTask? {
        return tasks.firstOrNull { task ->
            states[task.id] == Waiting
        }?.also { task ->
            states[task.id] = ProcessingLogistic(acceptId, listOf())
        }?.also {
            logger.info("dispatch task - $it")
        }
    }

    override fun finish(task: Task) {
        require(task is LogisticTask)
        states[task.id] = Finished
        logger.info("finish task - $task")
    }
}


interface TaskHandle<T : Task> {
    var task: T?
}

