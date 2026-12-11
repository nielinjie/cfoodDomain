package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.action.mutter
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.carry.TransformFromAction
import xyz.nietongxue.cfood.domain.carry.TransformToAction
import xyz.nietongxue.cfood.domain.customer.CustomerService
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.deliver.DeliveringForOrder
import xyz.nietongxue.cfood.domain.deliver.toActions
import xyz.nietongxue.cfood.domain.location.Relative
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.orchestrate.OrchestrateService
import xyz.nietongxue.cfood.domain.order.OrderingTaskStateUpdate
import xyz.nietongxue.cfood.domain.staff.DeliverTaskStateUpdate
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.task.CheckTaskAction
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.task.TaskStateUpdate
import xyz.nietongxue.cfood.domain.world.Names.COUNTER
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.world


data object CheckOrderAction : Action


class CheckOrderAbility(
    val actor: Actor,
    val job: Job,
    val objectService: ObjectService, val orderService: OrderService, val deliverService: DeliverService
) : Ability() {
    override fun act(action: Action, map: GameMap): DoAction {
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
                                    de.location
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
    val toLocation = this.location
    val fromStation =
        (world.stuffService.getStuff("$FACILITY:type:$COUNTER") as? Station) ?: error("not a counter there")
    val fromLocation = Relative("$FACILITY:type:$COUNTER")
    return listOf(
        moveAction((actor as HasLocation).location, this.location, world),
        OrderAction(customerId),
        OrderingTaskStateUpdate(this.id)
    )
}

class OrderAction(val customerId: String) : Action

class OrderingAbility(
    val actor: Actor,
    val job: Job,
    val taskHandle: TaskHandle<OrderingTask>,
    val orderingService: OrderingService,
    val customerService: CustomerService,
    val orderService: OrderService,
    val orchestrateService: OrchestrateService,
) : Ability() {
    override fun act(
        action: Action,
        map: GameMap
    ): DoAction {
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
                val order = orderService.createOrder(
                    customer.wish().lines,
                    LocalDateTime.now().plusHours(1),
                    DeliveringForOrder(
                        customer.location, customer.id,
                    )
                )

                orderService.add(order)
                logTrace(actor.id, "点餐 - $order")
                orchestrateService.updatePlan()
                finish()
            }

            else -> notMe()
        }
    }
}

data class OrderingTaskStateUpdate(override val taskId: String) : TaskStateUpdate(taskId)
object OrderingTaskCheck : CheckTaskAction()
