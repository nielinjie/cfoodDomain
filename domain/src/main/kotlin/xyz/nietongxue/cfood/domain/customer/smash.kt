package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.*
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.facility.FindingStrategy
import xyz.nietongxue.cfood.domain.facility.moveToGateAction
import xyz.nietongxue.cfood.domain.move.lazyFindingMoveAction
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
    fun moveToAction(target: Facility): Action = lazyFindingMoveAction(target.location)
    override fun act(action: Action): DoAction {
        return when (action) {
            is SmashAction -> {
                if (customer.satisfy.percent > Balance.Custom.Simple.AttackingSatisfy) { //TODO balance
                    changeTo(moveToGateAction(), LeaveAction()).event(actor.id, "脾气恢复，离开")
                } else {
                    val target = world.houseService.findFacility(customer, FindingStrategy.Nearest)
                    if (target != null) {
                        action.changeAndNextTure(moveToAction(target), AttackAction(target))
                            .trace(actor.id, "将前往并攻击目标", target.id)
                    } else {
                        changeTo(moveToGateAction(), LeaveAction()).trace(actor.id, "没有目标，离开")
                    }
                }
            }

            is AttackAction -> {
                require(world.locationService.samePosition(customer.location, action.target.location))
                action.target.health = (action.target.health - Balance.Custom.Simple.AttackPower).coerceAtLeast(0)
                customer.state.setAttacking(
                    world = world,
                    customer = customer
                )
                // 以被攻击设施为 actor 记录 TRACE 日志，UI 据此刷新设施 Visible（生命条）
                logTrace(action.target.id, "受到攻击，剩余生命 ${action.target.health}", customer.id)
                finish().trace(actor.id, "攻击目标", action.target.id)
            }

            else -> notMe()
        }
    }
}