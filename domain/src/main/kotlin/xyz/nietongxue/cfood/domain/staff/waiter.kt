package xyz.nietongxue.cfood.domain.staff

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.carry.CarryAbility
import xyz.nietongxue.cfood.domain.customer.CustomerService
import xyz.nietongxue.cfood.domain.customer.LikingWish
import xyz.nietongxue.cfood.domain.customer.ProductWish
import xyz.nietongxue.cfood.domain.customer.Wish
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.deliver.DeliverTaskHandleAbility
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.order.OrderLine
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.order.OrderingAbility
import xyz.nietongxue.cfood.domain.order.OrderingService
import xyz.nietongxue.cfood.domain.order.OrderingTask
import xyz.nietongxue.cfood.domain.order.OrderingTaskCheck
import xyz.nietongxue.cfood.domain.order.WishOrder
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World

class Deliverer(
    val objectService: ObjectService,
    val deliverService: DeliverService,
    val locationService: LocationService,
    val actor: Actor,
    val world: World,
) : Job, TaskHandle<DeliverTask> {

    override val name: String = "deliverer"

    override var task: DeliverTask? = null

    override val manager: TaskManager<DeliverTask> = deliverService


    override val initActions: List<Action> = listOf(CheckDeliverTaskAction)


    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, objectService, locationService, world),
            CarryAbility(actor, this, objectService, locationService,world.houseService),
            DeliverTaskHandleAbility(actor, this, this, deliverService)
        )

}

class OrderingJob(
    val objectService: ObjectService,
    val orderingService: OrderingService,
    val locationService: LocationService,
    val orderService: OrderService,
    val orchestrateService: OrchestrateService,
    val customerService: CustomerService,
    val actor: Actor,
    val world: World,
) : Job, TaskHandle<OrderingTask> {

    override val name: String = "ordering"


    /**
     * 帮助点单。waiter 根据顾客意愿，匹配菜品进行点单。
     */
    fun matchWish(wish: Wish): WishOrder {
        return when (wish) {
            is ProductWish -> {
                val lines = orderingService.menu().items.filter { it.product.code == wish.productCode }
                WishOrder(
                    lines.map { OrderLine(productCode = it.product.code, quantity = 1) }
                )
            }

            is LikingWish -> {
                orderingService.menu(wish.liking).items.take(3).map {//TODO line 如何？
                    OrderLine(productCode = it.product.code, quantity = 1)
                }.let {
                    WishOrder(it)
                }
            }

            else -> error("don't know how to create ordering")
        }
    }

    override var task: OrderingTask? = null

    override val manager: TaskManager<OrderingTask> = orderingService


    override val initActions: List<Action> = listOf(OrderingTaskCheck)


    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, objectService, locationService, world),
            OrderingAbility(
                actor,
                this,
                this,
                orderingService = orderingService,
                customerService = customerService,
                orderService = orderService,
                orchestrateService = orchestrateService,
                world = world
            ),
        )
}

object CheckDeliverTaskAction : CheckTaskAction()
data class DeliverTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)