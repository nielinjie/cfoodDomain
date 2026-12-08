package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.action.trace
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.deliver.DeliveringForOrder
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.obj.ObjectState
import xyz.nietongxue.cfood.domain.world.World


class TakeSeatAbility(val actor: Actor, val customer: Customer, val houseService: HouseService, val world: World) :
    Ability() {
    override fun act(action: Action, map: GameMap): DoAction {
        return when (action) {
            is FindSeatAction -> {
                val seat = houseService.findSeat(customer)
                if (seat == null)
                    action.keep().trace("没有找到座位")
                else {
                    val move = moveAction(customer.location, seat.location, world)
                    val seatDown = TryTakeSeatAction(seat)
                    changeTo(move, seatDown).trace("找到，将移动到座位")
                }
            }

            is TryTakeSeatAction -> {
                //检查位置。
                if (world.locationService.samePosition(action.port.location, customer.location)) {
                    if (houseService.seatAvailable(action.port)) {
                        houseService.takeSeat(action.port, customer.id)
                        changeTo(OrderAction()).event(actor.id, "已落座，开始点餐")
                    } else {
                        action.keep().trace("座位已被占用") //TODO 应该是重新找座位。
                    }
                } else {
                    insert(
                        moveAction(customer.location, action.port.location, world)
                    ).trace("将移动到座位")
                }
            }

            else -> {
                notMe()
            }
        }
    }
}

class OrderAbility(val actor: Actor, val customer: Customer, val world: World) : Ability() {
    override fun act(
        action: Action,
        map: GameMap
    ): DoAction {
        return when (action) {
            is OrderAction -> {
                val order = world.orderService.createOrder(
                    customer.wish().lines,
                    LocalDateTime.now().plusHours(1),
                    DeliveringForOrder(
                        customer.location, customer.id,
                    )
                )

                world.orderService.add(order)
                logTrace(actor.id, "点餐 - $order")
                world.orchestrateService.updatePlan()
                changeTo(WaitAndEatAction()).event(actor.id, "已点餐，开始等待", order.id)
            }

            else -> notMe()
        }
    }
}

class WaitAndEatAbility(val actor: Actor, val customer: Customer, val world: World) : Ability() {
    override fun act(
        action: Action,
        map: GameMap
    ): DoAction {
        return when (action) {
            is WaitAndEatAction -> {
                val inputting: List<Object> = world.objectService.getByOwner(actor.id)
                val eating: List<Object> = inputting.filter {
                    world.objectService.state(it.id).let {
                        (it is ObjectState.Locked) && it.percent > 0
                    }
                }
                if (eating.isNotEmpty()) {
                    //吃。
                    val eatingObject: Object = eating.first()
                    val newPercent = customer.state.eat(world, customer, eatingObject.id)
                    action.nextTurn().trace(actor.id, "吃 - $newPercent", eatingObject.id)
                } else {
                    if (customer.state.hasAteAll(customer, world)) {
                        changeTo(LeaveAction()).event(actor.id, "已吃完，开始离开")
                    } else {
                        customer.state.setWaiting(world, customer)
                        action.keep().trace("等待")
                    }
                }
            }


            else -> notMe()
        }
    }
}

class LeaveAbility(val customer: Customer, val world: World) : Ability() {
    override fun act(action: Action, map: GameMap): DoAction {
        return when (action) {
            is LeaveAction -> {
                finish().event(customer.id, "离开。")
            }

            else -> notMe()
        }
    }
}
