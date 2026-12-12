package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.customer.Liking
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.logistic.ProcessingLogistic
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.product.ProductType
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState
import xyz.nietongxue.cfood.domain.world.World


class WishOrder(val lines: List<OrderLine>)

class MenuItem(val product: Product, val available: Int = -1)
class Menu(val items: List<MenuItem>) {
    fun available(): List<MenuItem> {
        return items.filter { it.available == -1 || it.available > 0 }
    }
}

class OrderingTask(val customerId: Id, val location: Location, override val id: Id = v7()) : Task {}
class OrderingService(val world: World) : TaskManager<OrderingTask> {
    val logger = getLogger<OrderingService>()

    val tasks = mutableListOf<OrderingTask>()
    val states = mutableMapOf<Id, TaskState>()


    fun menu(): Menu {
        return world.productService.products.filter {
            it.type == ProductType.FINISHED
        }.map { MenuItem(it, -1) }.let {
            Menu(it)
        }
    }

    fun menu(liking: Liking): Menu {
        return world.productService.products.filter {
            it.type == ProductType.FINISHED
        }.sortedByDescending {
            liking.similar(it.likingTags)
        }.let {
            Menu(it.map { MenuItem(it, -1) })
        }
    }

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

