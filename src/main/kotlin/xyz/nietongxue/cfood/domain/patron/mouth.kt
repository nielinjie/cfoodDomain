package xyz.nietongxue.cfood.domain.patron

import xyz.nietongxue.cfood.domain.Location
import xyz.nietongxue.cfood.domain.World
import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.common.base.Id

/**
 * 大口
 * action Seq:
 *  1. 找seat
 *  2. move to seat
 *  3. take seat
 *  4. order。
 *  5. wait for food
 *  6. eat
 */

class Mouth(
    id: Id,
    world: World

) : Patron, Actor(id, world) {
    init {

        queue.addAll(
            listOf(
                FindSeatAction(),
                OrderAction(),
                WaitToEatAction(),
                EatAction()
            )
        )
    }

    override var location: Location = Location.XY(0, 0)
    override var maxSpeed: Int = 1
    override var speed: Speed = Speed.zero
    override val abilities: List<Ability>
        get() = TODO("Not yet implemented")
}

