package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.facility.FindingStrategy
import xyz.nietongxue.cfood.domain.world.World

/**
 * 搞破坏啊。
 */
class SmashAction() : Action

/**
 * 具体的，拆家具。
 */
class AttackAction(target: Id) : Action


class SmashAbility(val actor: Actor, val job: Job, val customer: Customer, val world: World) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is SmashAction -> {
                if (customer.satisfy.score > 0.8) {
                    // find - move - attack
                    TODO()
                } else {
                    val target = world.houseService.findFacility(customer, FindingStrategy.Nearest)
                    if (target != null) {
                        //insert find - move - attack
                        TODO()
                    } else {
                        //leave
                        TODO()
                    }
                }
            }

            else -> notMe()
        }
    }
}