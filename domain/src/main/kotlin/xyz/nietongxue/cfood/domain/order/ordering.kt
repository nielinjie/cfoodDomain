package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.customer.Liking
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.product.ProductType
import xyz.nietongxue.cfood.domain.task.BaseTaskManager
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.world.World


class WishOrder(val lines: List<OrderLine>)

/**
 * @arg available 可选数量，-1表示不限制
 */
class MenuItem(val product: Product, val available: Int = -1)
class Menu(val items: List<MenuItem>) {
    fun available(): List<MenuItem> {
        return items.filter { it.available == -1 || it.available > 0 }
    }
}

class OrderingTask(val customerId: Id, val location: Location,val tableId:Id, override val id: Id = v7()) : Task {}
class OrderingService(val world: World) : BaseTaskManager<OrderingTask>() {
    override val logger = getLogger<OrderingService>()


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

}

