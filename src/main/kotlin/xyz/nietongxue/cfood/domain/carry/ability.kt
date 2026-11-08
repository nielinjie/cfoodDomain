package xyz.nietongxue.cfood.domain.carry

import xyz.nietongxue.cfood.domain.ObjectService
import xyz.nietongxue.cfood.domain.action.Ability
import xyz.nietongxue.cfood.domain.action.Action
import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.map.GameMap
import xyz.nietongxue.cfood.domain.move.Movable

class CarryAbility(val actor: Actor, val objectService: ObjectService) : Ability() {

    context(map: GameMap)
    override fun act(action: Action): DoAction {
        return if (actor is Movable && actor is Carriable)
            when (action) {
                is LoadAction -> {
                    require(action.location.samePosition(actor.location))
                    require(actor.carrying == null)
                    require(objectService.getLocation(action.obj).samePosition(actor.location))
                    actor.carrying = action.obj
                    objectService.lock(action.obj, actor.id)
                    finish().also {
                        logging.info("载入对象 - ${action.obj}")
                    }
                }

                is UnloadAction -> {
                    require(action.location.samePosition(actor.location))
                    require(actor.carrying != null)
                    val obj = actor.carrying
                    actor.carrying = null
                    objectService.release(obj!!, actor.id)
                    finish().also {
                        logging.info("卸载对象 - $obj")
                    }
                }

                is TransformAction -> {
                    require(action.location.samePosition(actor.location))
                    require(action.location.samePosition(action.accepter.location))
                    require(actor.carrying != null)
                    val obj = actor.carrying
                    actor.carrying = null
                    objectService.transfer(obj!!, action.accepter.id, actor.id)
                    finish().also {
                        logging.info("转交对象 - $obj to ${action.accepter.id}")
                    }
                }

                else -> notMe
            }
        else notMe
    }
}