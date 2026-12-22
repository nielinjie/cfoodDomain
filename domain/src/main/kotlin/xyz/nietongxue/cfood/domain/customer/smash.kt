package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.world.World

/**
 * 搞破坏啊。
 */
class SmashAction()

/**
 * 具体的，拆家具。
 */
class DestructionAction(target: Id)


class SmashAbility(val actor: Actor, val job: Job, val customer: Customer, val world: World) : Ability() {
    override fun act(action: Action): DoAction {
        TODO("Not yet implemented")
    }
}