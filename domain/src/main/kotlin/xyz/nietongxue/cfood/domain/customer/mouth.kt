package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.order.WishOrder
import xyz.nietongxue.cfood.domain.story.Balance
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
    id: Id = v7(),
    override val name: String,
    world: World,
    val wish: Wish,
    override var order: Order? = null,
    override var state: CustomerState = CustomerState(CustomerHistory(emptyList())),
    override var satisfy: Satisfy = Satisfy(100),
    override val maxWaiting: Int = Balance.Custom.Mouth.maxWait
) : Customer, Actor(id, world) {
    override val jobs: List<Job> = listOf(
        CustomerJob(world, this)
    )

    init {
        initQueue()
    }

    override fun wish(): Wish {
        return wish
    }

    override var location: Location = XY(0, 0)
    override var maxSpeed: Int = 10
    override var speed: Speed = Speed.zero

}

class CustomerJob(
    val world: World,
    val actor: Actor
) : Job {
    override val name: String = "customer"

    override val initActions: List<Action> = listOf(FindSeatAction())


    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, world.objectService, world.locationService, world),
            TakeSeatAbility(actor, this, actor as Customer, world.houseService, world),
            OrderRequestAbility(actor, this, actor as Customer, world.orderingService, world),
            WaitAndEatAbility(actor, this, actor as Customer, world),
            LeaveAbility(actor, this, actor as Customer, world)
        )


}

