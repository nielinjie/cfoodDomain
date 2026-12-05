package xyz.nietongxue.cfood.domain.carry

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.obj.ObjectService

/**
 * 携带能力
 */
class CarryAbility(val actor: Actor, val objectService: ObjectService, val locationService: LocationService) :
    Ability() {

    override fun act(action: Action, map: GameMap): DoAction {
        return if (actor is Movable && actor is Carriable) {
            when (action) {
                is LoadAction -> {
                    if (!locationService.samePosition(
                            action.location,
                            actor.location
                        )
                    ) error("Not at the same position")
                    if (actor.carrying != null) error("carrying !=null")
                    if (!locationService.samePosition(
                            objectService.getLocation(action.obj),
                            actor.location
                        )
                    ) error("Object not at the same position")

                    actor.carrying = action.obj
                    objectService.lock(action.obj, actor.id)
                    logEvent(actor.id, "载入对象", action.obj)
                    finish()
                }

                is UnloadAction -> {
                    if (!locationService.samePosition(
                            action.location,
                            actor.location
                        )
                    ) error("Not at the same position")
                    if (actor.carrying == null) error("carrying ==null")

                    val obj = actor.carrying
                    actor.carrying = null
                    if (obj != null) {
                        objectService.release(obj, actor.id)
                        logEvent(actor.id, "卸载对象", obj)
                    }
                    finish()
                }

                is TransformToAction -> {
                    if (!locationService.samePosition(
                            action.location,
                            actor.location
                        )
                    ) error("Not at the same position")
                    val accepterLocation = action.accepter.location
                    if (!locationService.samePosition(
                            action.location,
                            accepterLocation
                        )
                    ) error("Accepter not at the same position")
                    if (actor.carrying == null) error("carrying ==null")

                    val obj = actor.carrying
                    actor.carrying = null
                    if (obj != null) {
                        objectService.transfer(obj, action.accepter.id, actor.id)
                        logEvent(actor.id, "转交对象", obj, action.accepter.id)
                    }
                    finish()
                }

                is TransformFromAction -> {
                    if (!locationService.samePosition(
                            action.location,
                            actor.location
                        )
                    ) error("Not at the same position")
                    if (actor.carrying != null) error("carrying != null")
                    objectService.transfer(action.obj, actor.id, action.from)
                    actor.carrying = action.obj
                    finish().event(actor.id, "从...获取对象", action.obj, action.from)
                }

                else -> notMe()
            }
        } else notMe()
    }
}
