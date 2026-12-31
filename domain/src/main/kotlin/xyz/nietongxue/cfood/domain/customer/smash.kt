package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.facility.FindingStrategy
import xyz.nietongxue.cfood.domain.facility.toGateAction
import xyz.nietongxue.cfood.domain.move.gotoAction
import xyz.nietongxue.cfood.domain.story.Balance
import xyz.nietongxue.cfood.domain.world.World

/**
 * 搞破坏啊。
 */
class SmashAction() : Action

/**
 * 具体的，拆家具。
 */
class AttackAction(val target: Facility) : Action


class SmashAbility(
    val actor: Actor, val job: Job,
    val customer: Customer, val world: World
) : Ability() {
    override fun act(action: Action): DoAction {
        return when (action) {
            is SmashAction -> {
                if (customer.satisfy.percent > Balance.Custom.Simple.AttackingSatisfy) { //TODO balance
                    changeTo(toGateAction(world), LeaveAction()).event(actor.id, "脾气恢复，离开")
                } else {
                    val target = world.houseService.findFacility(customer, FindingStrategy.Nearest)
                    if (target != null) {
                        action.changeAndNextTure(gotoAction(target), AttackAction(target))
                            .trace(actor.id, "将前往并攻击目标", target.id)
                    } else {
                        changeTo(toGateAction(world), LeaveAction()).trace(actor.id, "没有目标，离开")
                    }
                }
            }

            is AttackAction -> {
                require(world.locationService.canTouch(customer.location, action.target)) {
                    "必须靠近才能攻击"
                }
                action.target.health = (action.target.health - Balance.Custom.Simple.AttackPower).coerceAtLeast(0)
                customer.state.setAttacking(
                    world = world,
                    customer = customer
                )
                finish().event(action.target.id, "受到攻击，剩余生命 ${action.target.health}", customer.id)
                    .trace(actor.id, "攻击目标", action.target.id)
            }

            else -> notMe()
        }
    }
}