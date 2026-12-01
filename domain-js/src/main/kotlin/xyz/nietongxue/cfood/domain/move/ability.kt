package xyz.nietongxue.cfood.domain.move

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.obj.ObjectService

/**
 * 移动到目标位置
 */
fun Movable.moveTo(dest: Position, map: GameMap): MoveAction {
    return MoveAction(
        XY(dest),
        PathPlan.create(this.location.position(), dest, map)
    )
}

/**
 * 移动能力
 */
class MoveAbility(val actor: Actor, val objectService: ObjectService) : Ability() {

    override fun act(action: Action, map: GameMap): DoAction {
        return if (actor is Movable) {
            when (action) {
                is MoveAction -> {
                    if (actor.location.samePosition(action.dest)) {
                        actor.speed = Speed.zero
                        logEvent(actor.id,"到达目的地 - ${action.dest}")
                        finish()
                    } else {
                        val index = action.plan.positions.indexOf(actor.location.position())
                        console.log(action.plan.positions)
                        console.log(actor.location.position())
                        if (index < 0) error("路径规划错误")
                        
                        val nextIndex = minOf(index + actor.maxSpeed, action.plan.positions.size - 1)
                        val next = action.plan.positions[nextIndex]
                        val next2Index = minOf(index + (actor.maxSpeed * 2), action.plan.positions.size - 1)
                        val next2 = action.plan.positions[next2Index]
                        
                        val speed = Speed.fromTwoPositions(next, next2)
                        actor.speed = speed
                        actor.location = XY(next.x, next.y)
                        
                        if (actor is Carriable && actor.carrying != null) {
                            objectService.setLocation(
                                actor.carrying!!,
                                actor.location,
                                actor.id
                            )
                        }
                        
                        logTrace(actor.id,"移动中，已到 - ${actor.location} ，速度 - ${actor.speed}，下个位置 - $next2")
                        action.keep()
                    }
                }
                else -> notMe()
            }
        } else notMe()
    }
}
