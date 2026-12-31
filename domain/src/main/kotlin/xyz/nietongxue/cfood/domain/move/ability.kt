package xyz.nietongxue.cfood.domain.move

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.action.mutter
import xyz.nietongxue.cfood.domain.action.trace
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.location.Position
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.world.World


/**
 * 移动能力
 */
class MoveAbility(
    val actor: Actor,
    val job: Job,
    val objectService: ObjectService,
    val locationService: LocationService,
    val world: World

) :
    Ability() {


    override fun act(action: Action): DoAction {
        return if (actor is Movable) {
            when (action) {
                is MoveAction -> {
                    if (locationService.samePosition(actor.location, action.dest)) {
                        actor.speed = Speed.zero
                        logEvent(actor.id, "到达目的地 - ${action.dest}")
                        finish()
                    } else {
                        val index = action.plan.positions.indexOf(locationService.position(actor.location))
                        if (index < 0 || index >= action.plan.positions.size - 1) {
                            action.plan = PathPlan.create(actor.location, action.dest, world)
                            action.keep().mutter(actor.id, "不在静态路径规划中，需要重新规划")
                        } else {
                            val nextIndex = minOf(index + actor.maxSpeed, action.plan.positions.size - 1)
                            val next = action.plan.positions[nextIndex]
                            val next2Index = minOf(index + (actor.maxSpeed * 2), action.plan.positions.size - 1)
                            val next2 = action.plan.positions[next2Index]

                            val speed = Speed.fromTwoPositions(next, next2)
                            actor.speed = speed
                            actor.location = XY(next.x, next.y)

//                            if (actor is Carriable && actor.carrying != null) {
//                                objectService.setLocation(
//                                    actor.carrying!!,
//                                    actor.location,
//                                    actor.id
//                                )
//                            }
                            if (action.priority) {
                                action.keep().trace(
                                    actor.id,
                                    "移动中，已到 - ${actor.location} ，速度 - ${actor.speed}，下个位置 - $next2"
                                )
                            } else {
                                action.nextTure().trace(actor.id, "游荡中，已到 - ${actor.location} ，下个位置 - $next2")
                            }
                        }
                    }
                }

                is GoToAction -> {
                    if (locationService.canTouch(actor.location, action.dest)) {
                        actor.speed = Speed.zero
                        logEvent(actor.id, "到达目的地 - ${action.dest}")
                        finish()
                    } else {
                        val index = action.plan.positions.indexOf(locationService.position(actor.location))
                        if (index < 0 || index >= action.plan.positions.size - 1) {
                            action.plan = PathPlan.create(actor.location, action.dest, world)
                            action.keep().mutter(actor.id, "不在静态路径规划中，需要重新规划")
                        } else {
                            val nextIndex = minOf(index + actor.maxSpeed, action.plan.positions.size - 1)
                            val next = action.plan.positions[nextIndex]
                            val next2Index = minOf(index + (actor.maxSpeed * 2), action.plan.positions.size - 1)
                            val next2 = action.plan.positions[next2Index]

                            val speed = Speed.fromTwoPositions(next, next2)
                            actor.speed = speed
                            actor.location = XY(next.x, next.y)

//                            if (actor is Carriable && actor.carrying != null) {
//                                objectService.setLocation(
//                                    actor.carrying!!,
//                                    actor.location,
//                                    actor.id
//                                )
//                            }
                            if (action.priority) {
                                action.keep().trace(
                                    actor.id,
                                    "移动中，已到 - ${actor.location} ，速度 - ${actor.speed}，下个位置 - $next2"
                                )
                            } else {
                                action.nextTure().trace(actor.id, "游荡中，已到 - ${actor.location} ，下个位置 - $next2")
                            }
                        }
                    }
                }

                else -> notMe()
            }
        } else notMe()
    }
}
