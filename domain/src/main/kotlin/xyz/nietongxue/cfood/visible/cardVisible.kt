package xyz.nietongxue.cfood.visible

import xyz.nietongxue.cfood.domain.story.Card
import xyz.nietongxue.cfood.domain.world.World

/**
 * 卡片相关的 Visible 机制，与面向世界物体的统一 VisibleService 分离。
 */
class CardVisibleService(val world: World) {

    fun cardVisible(card: Card): CardVisible {
        return CardVisible(
            id = card.id,
            text = card.description,
            brief = card.brief,
            faction = card.faction.name,
            level = card.level
        )
    }

    fun cardsLine(): List<VisibleInLine> {
        return world.cardsService.coming.cards.map {
            VisibleInLine(cardVisible(it.card), (it.time - world.time.tick).toInt())
        }
    }

    fun slot(): String {
        return world.cardsService.slot.let {
            "${it.currentCapacity}/${it.maxCapacity}"
        }
    }
}

@JsExport
data class CardVisible(
    val id: String,
    val text: String,
    val brief: String,
    val faction: String,
    val level: String
)

@JsExport
data class VisibleInLine(val visible: CardVisible, val timePoint: Int)
