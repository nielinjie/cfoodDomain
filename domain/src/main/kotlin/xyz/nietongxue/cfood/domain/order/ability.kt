package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.station.Counter


data object CheckOrderAction : Action


class CheckOrderAbility(
    val counter: Counter,
    val objectService: ObjectService, val orderService: OrderService, val deliverService: DeliverService
) : Ability() {
    override fun act(action: Action, map: GameMap): DoAction {
        return when (action) {
            is CheckOrderAction -> {
                val inputs = objectService.getByOwner(counter.id)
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
                    action.nextTurn().event(counter.id, "提交送餐请求", *deliverTasks.map { it.id }.toTypedArray())
                } else {
                    action.nextTurn()
                }
            }

            else -> notMe()
        }
    }
}
