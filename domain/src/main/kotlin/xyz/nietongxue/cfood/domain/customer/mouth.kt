package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.facility.moveToGateAction
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.move.MoveAbility
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.World


/**
 * 行为类型
 * 	耐心
 * 		一直等待
 * 			始终无法被满足
 * 	沉默
 * 		离开
 * 			产品无法被派送
 * 	暴躁
 * 		破坏
 * 			更多行为
 * 耐心 - patience
 * 沉默 - silence
 * 暴躁 - irritability
 */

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

enum class Character {
    Patience,
    Silence,
    Irritability
}

class Mouth(
    id: Id = v7(),
    override val name: String,
    world: World,
    val wish: Wish,
    override var order: CustomerOrdering = CustomerOrdering.Waiting,
    override var state: CustomerState = CustomerState(CustomerHistory(emptyList())),
    override var satisfy: Satisfy = Satisfy(100),
    override val maxWaiting: Int = Balance.Custom.Mouth.MaxWait,
    val character: Character = Character.Patience// patience, silence, irritability
) : Customer, Actor(id, world) {
    override val jobs: List<Job> = when (character) {
        Character.Patience -> listOf(
            PatienceJob(world, this)
        )

        Character.Silence -> listOf(
            ImpatientJob(
                world, this,
            )
        )

        Character.Irritability -> listOf(
            ImpatientJob(
                world, this,
            ),
            SmashJob(world, this)
        )

    }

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

class PatienceJob(
    val world: World,
    val actor: Actor
) : Job {
    override val name: String = "patience"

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

class ImpatientJob(
    val world: World,
    val actor: Actor,
) : Job {
    val whenPatienceGone: List<Action> = listOf(
        ReleaseSeat(), moveToGateAction(), LeaveAction()
    )

    override val name: String = "impatient"

    override val initActions: List<Action> = listOf(FindSeatAction())


    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, world.objectService, world.locationService, world),
            TakeSeatAbility(actor, this, actor as Customer, world.houseService, world, whenPatienceGone),
            OrderRequestAbility(actor, this, actor as Customer, world.orderingService, world, whenPatienceGone),
            WaitAndEatAbility(actor, this, actor as Customer, world, whenPatienceGone),
            LeaveAbility(actor, this, actor as Customer, world)
        )
}

//smash
class SmashJob(
    val world: World,
    val actor: Actor
) : Job {
    val whenPatienceGone: List<Action> = listOf(
        //TODO Smash Actions
    )

    override val name: String = "smash"
    override val initActions: List<Action> = listOf(FindSeatAction())
    override val abilities: List<Ability> =
        listOf(
            MoveAbility(actor, this, world.objectService, world.locationService, world),
            TakeSeatAbility(actor, this, actor as Customer, world.houseService, world, whenPatienceGone),
            OrderRequestAbility(actor, this, actor as Customer, world.orderingService, world, whenPatienceGone),
            WaitAndEatAbility(actor, this, actor as Customer, world, whenPatienceGone),
            LeaveAbility(actor, this, actor as Customer, world)
        )
}

