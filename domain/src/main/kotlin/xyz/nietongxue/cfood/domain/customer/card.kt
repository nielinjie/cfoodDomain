package xyz.nietongxue.cfood.domain.customer

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject
import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.NotMe
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.Gate
import xyz.nietongxue.cfood.domain.facility.gateLocation
import xyz.nietongxue.cfood.domain.story.Card
import xyz.nietongxue.cfood.domain.story.CardRecognizer
import xyz.nietongxue.cfood.domain.story.CardResult
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.GATE
import xyz.nietongxue.cfood.domain.world.World
import kotlin.js.Json

data class CustomerCard(val name: String, val wish: Wish, override val id: Id = v7()) : Card {
    override val brief: String
        get() = "顾客卡"
    override val description: String
        get() = "一个顾客来了 - $name"

    override fun apply(world: World): Any? {
        with(world) {
            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id
            val customer = Mouth(

                name = name, world = this,
                /*
                ProductWish("TOMATO_EGG"),
                 */
                wish = ProductWish("TOMATO_EGG"),

            )
            customer.location = gateLocation
            customer.state.inShop = true
            this.customerService.add(customer)
            ActionLogging.shop(gateId, "顾客进入。", listOf(customer.id))
        }
        return null
    }
}

//class CustomerCardRecognizer() : CardRecognizer {
//
////    override fun recognize(
////        json: JsonElement,
////        world: World
////    ): CardResult {
////        return if (type == "customer") {
////            (json["name"] as String).let { name ->
////                (json["wish"] as Json).let { wish ->
////
////                    Either.Right(CustomerCard(name))
////                }
////            }
////        } else {
////            Either.Left(NotMe)
////        }
////    }
//
//}