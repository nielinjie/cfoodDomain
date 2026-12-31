package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.facility.Gate
import xyz.nietongxue.cfood.domain.facility.gateLocation
import xyz.nietongxue.cfood.domain.story.CardBase
import xyz.nietongxue.cfood.domain.story.Faction
import xyz.nietongxue.cfood.domain.world.Names.FACILITY
import xyz.nietongxue.cfood.domain.world.Names.GATE
import xyz.nietongxue.cfood.domain.world.World





data class CustomerCard(
    val name: String,
    val wish: Wish,
    val character: Character = Character.Silence,
    override val id: Id = v7()
) : CardBase(id) {
    override val faction: Faction = Faction.Negative
    override val brief: String
        get() = "顾客卡"
    override val description: String
        get() = "一个顾客来了 - $name"

    override fun apply(world: World): Any? {
        with(world) {
            val gateId = (stuffService.getStuff("$FACILITY:type:$GATE") as Gate).id
            val customer = Simple(
                name = name, world = this,
                wish = wish, character = character
            )
            customer.location = gateLocation.plus(5,5)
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