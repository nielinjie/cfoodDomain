package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.logistic.ProcessingLogistic
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState
import xyz.nietongxue.cfood.domain.world.World


class WishOrder(val lines: List<OrderLine>)



class OrderingTask(val customerId: Id, val location: Location, override val id: Id = v7()) : Task {}
class OrderingService(val world: World) : TaskManager<OrderingTask> {
    val logger = getLogger<OrderingService>()

    val tasks = mutableListOf<OrderingTask>()
    val states = mutableMapOf<Id, TaskState>()
    fun request(vararg tasks: OrderingTask) {
        tasks.forEach { task ->
            this.tasks.add(task)
            states[task.id] = TaskState.Waiting
        }
    }

    override fun dispatch(acceptId: String): OrderingTask? {
        return tasks.firstOrNull { task ->
            states[task.id] == TaskState.Waiting
        }?.also { task ->
            states[task.id] = ProcessingLogistic(acceptId, listOf())
        }?.also {
            logger.info("dispatch task - $it")
        }
    }

    override fun finish(task: OrderingTask) {
        states[task.id] = TaskState.Finished
        logger.info("finish task - $task")
    }

}