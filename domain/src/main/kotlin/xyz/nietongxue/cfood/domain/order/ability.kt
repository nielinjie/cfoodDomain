package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.deliver.DeliverService
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.station.Counter
import xyz.nietongxue.cfood.domain.task.Task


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
                val deliverTasks = assigned.map { DeliverTask(it.objectId, it.orderId) }
                deliverService.request(*deliverTasks.toTypedArray())
                action.nextTurn()
            }

            else -> notMe()
        }
    }
}
