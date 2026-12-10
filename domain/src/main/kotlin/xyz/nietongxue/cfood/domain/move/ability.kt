package xyz.nietongxue.cfood.domain.move

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.obj.ObjectService


/**
 * 移动能力
 */
class MoveAbility(val actor: Actor, val job: Job,val objectService: ObjectService, val locationService: LocationService) :
    Ability() {
    /**
     * 移动到目标位置
     */
    fun Movable.moveTo(dest: Position, map: GameMap): MoveAction {
        return MoveAction(
            XY(dest),
            PathPlan.create(locationService.position(this.location), dest, map)
        )
    }

    override fun act(action: Action, map: GameMap): DoAction {
        return if (actor is Movable) {
            when (action) {
                is MoveAction -> {
                    if (locationService.samePosition(actor.location, action.dest)) {
                        actor.speed = Speed.zero
                        logEvent(actor.id, "到达目的地 - ${action.dest}")
                        finish()
                    } else {
                        val index = action.plan.positions.indexOf(locationService.position(actor.location))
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

                        logTrace(actor.id, "移动中，已到 - ${actor.location} ，速度 - ${actor.speed}，下个位置 - $next2")
                        action.keep()
                    }
                }

                else -> notMe()
            }
        } else notMe()
    }
}
