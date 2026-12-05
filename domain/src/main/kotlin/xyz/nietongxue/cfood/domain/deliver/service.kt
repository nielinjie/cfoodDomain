package xyz.nietongxue.cfood.domain.deliver

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.logistic.ProcessingLogistic
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState
import xyz.nietongxue.cfood.domain.world.World


class DeliverTask(val objId: Id, val orderId: Id, val table: Table, override val id: Id = v7()) : Task {}

class DeliverService(val world: World) : TaskManager<DeliverTask> {
    val logger = getLogger<DeliverService>()

    val locationOfOrder = mutableMapOf<Id, Table>()
    fun setLocationOfOrder(orderId: Id, table: Table) {
        locationOfOrder[orderId] = table
    }

    val tasks = mutableListOf<DeliverTask>()
    val states = mutableMapOf<Id, TaskState>()
    fun request(vararg tasks: DeliverTask) {
//        logger.info("request tasks - ${tasks.joinToString()}")
        tasks.forEach { task ->
            this.tasks.add(task)
            states[task.id] = TaskState.Waiting
        }
    }

    override fun dispatch(acceptId: String): DeliverTask? {
        return tasks.firstOrNull { task ->
            states[task.id] == TaskState.Waiting
        }?.also { task ->
            states[task.id] = ProcessingLogistic(acceptId, listOf())
        }?.also {
            logger.info("dispatch task - $it")
        }
    }

    override fun finish(task: DeliverTask) {
        states[task.id] = TaskState.Finished
        logger.info("finish task - $task")
    }
}
