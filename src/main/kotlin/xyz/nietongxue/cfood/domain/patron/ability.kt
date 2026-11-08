package xyz.nietongxue.cfood.domain.patron

import xyz.nietongxue.cfood.domain.World
import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.moveTo

class TakeSeatAbility(val patron: Patron, val houseService: HouseService, val world: World) : Ability() {
    context(map: GameMap)
    override fun act(action: Action): DoAction {
        return when (action) {
            is FindSeatAction -> {
                val seat = houseService.findSeat(patron)
                if (seat == null)
                    action.keep()
                else {
                    val move = patron.moveTo(seat.position())
                    val seatDown = TryTakeSeatAction(seat)
                    changeTo(move, seatDown)
                }
            }

            is TryTakeSeatAction -> {
                //检查位置。
                if (action.port.position() == patron.location.position()) {
                    if (houseService.seatAvailable(action.port)) {
                        houseService.takeSeat(action.port, patron.id)
                        finish()
                    } else {
                        action.keep()
                    }
                } else {
                    action.insert(
                        patron.moveTo(action.port.position())
                    )
                }
            }

            else -> {
                notMe
            }
        }
    }
}

