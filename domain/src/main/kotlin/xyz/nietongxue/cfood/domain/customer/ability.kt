package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.facility.toGateAction
import xyz.nietongxue.cfood.domain.move.HasLocation
import xyz.nietongxue.cfood.domain.move.moveAction
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.obj.ObjectState
import xyz.nietongxue.cfood.domain.order.OrderingService
import xyz.nietongxue.cfood.domain.order.OrderingTask
import xyz.nietongxue.cfood.domain.world.World


class TakeSeatAbility(
    val actor: Actor,
    val job: Job,
    val customer: Customer,
    val houseService: HouseService,
    val world: World,
    val whenNotPatience: List<Action> = emptyList()
) :
    Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is FindSeatAction -> {
                val seat = houseService.findSeat(customer)
                if (seat == null) {
                    customer.state.setWaiting(world, customer)
                    if (customer.hasPatience())
                        action.keep().mutter(actor.id, "没有找到座位，等待")
                    else
                        changeTo(whenNotPatience).trace(actor.id, "没耐心了。")
                } else {
                    val move = moveAction(seat.location)
                    val seatDown = TryTakeSeatAction(seat)
                    customer.state.setWaiting(world, customer)
                    changeTo(move, seatDown).trace(actor.id, "找到，将移动到座位")
                }
            }

            is TryTakeSeatAction -> {
                //检查位置。
                if (world.locationService.samePosition(action.port.location, customer.location)) {
                    if (houseService.seatAvailable(action.port)) {
                        houseService.takeSeat(action.port, customer.id)
                        customer.state.setWaiting(world, customer)
                        changeTo(OrderRequestAction(action.port.facilityId)).event(actor.id, "已落座，请求点餐")
                    } else {
                        customer.state.setWaiting(world, customer)
                        changeTo(FindSeatAction()).trace(actor.id, "座位已被占用，重新找。")
                    }
                } else {
                    customer.state.setWaiting(world, customer)
                    insert(
                        moveAction(action.port.location)
                    ).trace(actor.id, "将移动到座位")
                }
            }

            else -> {
                notMe()
            }
        }
    }
}

class OrderRequestAbility(
    val actor: Actor,
    val job: Job,
    val customer: Customer,
    val orderingService: OrderingService,
    val world: World,
    val whenNotPatience: List<Action> = emptyList()

) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is OrderRequestAction -> {
                orderingService.request(OrderingTask(actor.id, (actor as HasLocation).location, action.tableId))
                changeTo(WaitAndEatAction())
            }

            else -> notMe()
        }
    }
}

class WaitAndEatAbility(
    val actor: Actor, val job: Job, val customer: Customer,
    val world: World, val whenNotPatience: List<Action> = emptyList()
) : Ability() {
    override fun act(action: Action): DoAction {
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
                    action.nextTure().trace(actor.id, "吃 - $newPercent", eatingObject.id)
                } else {
                    if (customer.state.hasAteAll(customer, world)) {
                        changeTo(ReleaseSeat(), toGateAction(world), LeaveAction()).event(
                            actor.id,
                            "已吃完，开始离开"
                        )
                    } else {
                        customer.state.setWaiting(world, customer)
                        if (customer.hasPatience())
                            action.keep().trace(actor.id, "等餐")
                        else
                            changeTo(whenNotPatience).trace(actor.id, "没耐心了。")
                    }
                }
            }


            else -> notMe()
        }
    }
}

class LeaveAbility(val actor: Actor, val job: Job, val customer: Customer, val world: World) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is ReleaseSeat -> {
                world.houseService.unTakeSeat(customer.id)
                finish().event(customer.id, "主动释放座位")
            }

            is LeaveAction -> {
                world.houseService.unTakeSeat(customer.id)
                customer.state.inShop = false
                finish().event(actor.id, "放弃座位").shop(customer.id, "离开")
            }

            else -> notMe()
        }
    }
}
