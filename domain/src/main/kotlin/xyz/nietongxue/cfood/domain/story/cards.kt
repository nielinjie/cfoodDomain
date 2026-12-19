package xyz.nietongxue.cfood.domain.story

import kotlinx.serialization.json.JsonElement
import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.NotMe
import xyz.nietongxue.cfood.domain.world.World

interface Card {
    val brief: String
    val description : String
    fun apply(world: World): Any?
    val id: Id
}
typealias CardResult = Either<NotMe, Card>

interface CardRecognizer {
    fun recognize(json: JsonElement, world: World): CardResult
}

