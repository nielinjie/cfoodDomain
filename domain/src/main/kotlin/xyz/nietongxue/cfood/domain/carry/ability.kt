package xyz.nietongxue.cfood.domain.carry

import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.DoAction
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.action.event
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.world.world

/**
 * 携带能力
 */
class CarryAbility(
    val actor: Actor,
    val job: Job,
    val objectService: ObjectService,
    val locationService: LocationService,
    val houseService: HouseService
) :
    Ability() {

    override fun act(action: Action): DoAction {
        return if (actor is Movable && actor is Carriable) {
            when (action) {


                is TransformToAction -> {
//                    val facility = houseService.getFacility(action.accepter) ?: error("No such facility")
//                    if (!locationService.canTouch(
//                            actor.location, facility
//                        )
//                    ) error("Not at the same position")

//                    if (actor.carrying == null) error("carrying ==null")

//                    actor.carrying = null
                    objectService.transfer(action.obj, action.to, actor.id)
                    finish().event(actor.id, "转交对象", action.obj, action.to)
                }

                is TransformFromAction -> {
//                    val facility = houseService.getFacility(action.from) ?: error("No such facility")
//                    if (!locationService.canTouch(
//                            actor.location, facility
//                        )
//                    ) error("Not at the same position")
//                    if (actor.carrying != null) error("carrying != null")
                    objectService.transfer(action.obj, actor.id, action.from)
//                    actor.carrying = action.obj
                    finish().event(actor.id, "从...获取对象", action.obj)
                }

                is LoadFromAction -> {
                    val facility = houseService.getFacility(action.from) ?: error("No such facility")
                    if (!locationService.canTouch(
                            actor.location, facility
                        )
                    ) error("Not at the same position")
                    if (actor.carrying != null) error("carrying != null")
                    objectService.loadFrom(action.obj, actor.id, action.from)
                    actor.carrying = action.obj
                    finish().event(actor.id, "拿起对象", action.obj, action.from)
                }

                is PutToAction -> {
                    val facility = houseService.getFacility(action.to) ?: error("No such facility")
                    if (!locationService.canTouch(
                            actor.location, facility
                        )
                    ) error("Not at the same position")

                    if (actor.carrying == null || actor.carrying != action.obj) error("carrying ==null || carrying != obj")
                    actor.carrying = null
                    finish().event(actor.id, "放下对象", action.obj, action.to)
                }

                else -> notMe()
            }
        } else notMe()
    }
}
