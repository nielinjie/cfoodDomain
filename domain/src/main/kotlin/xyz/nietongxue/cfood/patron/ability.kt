package xyz.nietongxue.cfood.patron

import xyz.nietongxue.cfood.World
import xyz.nietongxue.cfood.action.Ability
import xyz.nietongxue.cfood.action.Action
import xyz.nietongxue.cfood.action.Actor
import xyz.nietongxue.cfood.facility.HouseService
import xyz.nietongxue.cfood.map.GameMap
import xyz.nietongxue.cfood.move.moveTo

class TakeSeatAbility(val actor: Actor, val patron: Patron, val houseService: HouseService, val world: World) :
    Ability() {
    context(map: GameMap)
    override fun act(action: Action): DoAction {
        return when (action) {
            is FindSeatAction -> {
                val seat = houseService.findSeat(patron)
                if (seat == null)
                    action.keep().trace("没有找到座位")
                else {
                    val move = patron.moveTo(seat.position())
                    val seatDown = TryTakeSeatAction(seat)
                    changeTo(move, seatDown).trace("找到，将移动到座位")
                }
            }

            is TryTakeSeatAction -> {
                //检查位置。
                if (action.port.position() == patron.location.position()) {
                    if (houseService.seatAvailable(action.port)) {
                        houseService.takeSeat(action.port, patron.id)
                        finish().event(actor.id, "已落座")
                    } else {
                        action.keep().trace("座位已被占用") //TODO 应该是重新找座位。
                    }
                } else {
                    action.insert(
                        patron.moveTo(action.port.position())
                    ).trace("将移动到座位")
                }
            }

            else -> {
                notMe
            }
        }
    }
}

