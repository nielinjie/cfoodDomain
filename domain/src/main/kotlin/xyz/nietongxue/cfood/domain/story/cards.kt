package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Either
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.NotMe
import xyz.nietongxue.cfood.domain.world.World


enum class Faction {
    Positive,
    Negative,
    Neutral
}

interface Card {
    val brief: String
    val description: String
    fun apply(world: World): Any?
    val id: Id
    val faction: Faction //positive, negative, neutral
    val level: String
}

abstract class CardBase(
    override val id: Id,
) : Card {
    override val faction: Faction = Faction.Neutral
    override val level: String = "1"
}


typealias CardResult = Either<NotMe, Card>



