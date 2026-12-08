package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.world.World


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
    world: World,
    val wishOrder: WishOrder,
    override val state: CustomerState = CustomerState(CustomerHistory(emptyList()))
) : Customer, Actor(id, world) {
    init {

        queue.addAll(
            listOf(
                FindSeatAction(),
            )
        )
    }

    override fun wish(): WishOrder {
        return wishOrder
    }

    override var location: Location = XY(0, 0)
    override var maxSpeed: Int = 10
    override var speed: Speed = Speed.zero
    override val abilities: List<Ability> = listOf(
        MoveAbility(this, world.objectService, world.locationService),
        TakeSeatAbility(this, this, world.houseService, world),
        OrderAbility(this, this, world),
        WaitAndEatAbility(this, this, world),
        LeaveAbility(this, world)
    )
}

