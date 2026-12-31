package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.customer.CustomerService
import xyz.nietongxue.cfood.domain.customer.CustomerOrdering
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.deliver.DeliveringForOrder
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.gotoAction
import xyz.nietongxue.cfood.domain.move.gotoActionById
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.staff.OrderingJob
import xyz.nietongxue.cfood.domain.station.rangerToCounterAction
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.World


data object CheckOrderAction : Action


class CheckOrderAbility(
    val actor: Actor,
    val job: Job,
    val objectService: ObjectService, val orderService: OrderService, val deliverService: DeliverService
) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is CheckOrderAction -> {
                val inputs = objectService.getByOwner(actor.id)
                val notUsed = inputs.filter {
                    it.id !in orderService.objectsUsed()
                }
                val assigned = orderService.accept(notUsed)
                if (assigned.isNotEmpty()) {
                    val deliverTasks =
                        assigned.map {
                            deliverService.delivering[it.orderId]!!.let { de ->
                                DeliverTask(
                                    it.objectId,
                                    it.orderId,
                                    de.customerId,
                                    de.tableId,
                                )
                            }
                        }

                    deliverService.request(*deliverTasks.toTypedArray())
                    action.nextTure().event(actor.id, "提交送餐请求", *deliverTasks.map { it.id }.toTypedArray())
                } else {
                    action.nextTure()
                }
            }

            else -> notMe()
        }
    }
}

fun OrderingTask.toActions(actor: Actor, world: World): List<Action> {

    return listOf(
        gotoActionById(this.tableId, world),
        OrderAction(customerId, this.tableId),
        OrderingTaskStateUpdate(this.id),
        rangerToCounterAction(world)
    )
}

class OrderAction(val customerId: String, val tableId: String) : Action

class OrderingAbility(
    val actor: Actor,
    val job: Job,
    val taskHandle: TaskHandle<OrderingTask>,
    val orderingService: OrderingService,
    val customerService: CustomerService,
    val orderService: OrderService,
    val orchestrateService: OrchestrateService,
    val world: World
) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is OrderingTaskStateUpdate -> {
                if (taskHandle.task == null) error("no task")
                orderingService.finish(taskHandle.task as OrderingTask)
                taskHandle.task = null
                finish().event(actor.id, "任务执行完成", action.taskId)
            }

            is OrderingTaskCheck -> {
                if (actor !is Movable) error("not movable")

                if (taskHandle.task != null) {
                    action.nextTure().mutter(actor.id, "已有任务进行中")
                } else {
                    val task = orderingService.dispatch(actor.id)
                    if (task != null) {
                        taskHandle.task = task
                        val actions = task.toActions(actor, world = world!!)
                        action.changeAndNextTure(actions).event(actor.id, "接取任务", task.id)
                    } else {
                        action.nextTure().mutter(actor.id, "没有可接取任务")
                    }
                }
            }

            is OrderAction -> {
                val customer = customerService.getCustomer(action.customerId)!!
                val waiter = job as OrderingJob
                val orderingMatch = waiter.matchWish(customer.wish())
                if (orderingMatch.lines.isEmpty()) {
                    customer.order = CustomerOrdering.NoSuchRecipe
                    finish()
                } else {
                    val order = orderService.createOrder(
                        orderingMatch.lines,
                        world.time.plusHours(1),
                        DeliveringForOrder(
                            customer.location, customer.id, action.tableId
                        )
                    )

                    orderService.add(order)
                    ActionLogging.trace(actor.id, "点餐 - $order", emptyList())
                    orchestrateService.updatePlan()
                    customer.order = CustomerOrdering.Ordered(order) //FIXME 如果此 order 中没有满足任何东西……
                    finish()
                }
            }

            else -> notMe()
        }
    }
}

data class OrderingTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)
object OrderingTaskCheck : CheckTaskAction()
