package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.world.World

class SmashAction()
class DestructionAction(target: Id)


class SmashAbility(val actor: Actor, val job: Job, val customer: Customer, val world: World) : Ability() {
    override fun act(action: Action): DoAction {
        TODO("Not yet implemented")
    }
}