package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.world.World


data class Scheduled(val time: Long, val card: Card)
data class HistoryItem(val time: Long, val card: Card, val result: Any?)

class Coming(
    val world: World
) {
    val cards: MutableList<Scheduled> = mutableListOf()
    fun atTime(time: Time): List<Card> {
        return world.time.let { time ->
            cards.filter {
                it.time == time.tick
            }.map { it.card }
        }
    }

    fun push(scheduled: Scheduled) {
        cards.add(scheduled)
        ActionLogging.story(scheduled.card.id, "卡片出现 - ${scheduled.card.brief}", listOf())
    }
}

/**
 * slot中的 card 会被强制使用。
 */
class Slot(
) {
    val cards: MutableList<Card> = mutableListOf()
    operator fun contains(card: Card): Boolean {
        return cards.map { it.id }.contains(card.id)
    }
}

/**
 * package中的 card 会被保留。
 * 由用户可控地使用。
 */
class Package(
) {
    var capacity: Int = 0
    val cards: MutableList<Card> = mutableListOf()
    operator fun contains(card: Card): Boolean {
        return cards.map { it.id }.contains(card.id)
    }
}


class CardsService(val world: World) {
    val history: MutableList<HistoryItem> = mutableListOf()
    val coming: Coming = Coming(world)
    val slot: Slot = Slot()
    val pck: Package = Package()

    fun schedule() {
        Sheet.schedule().forEach {
            coming.push(it)
        }
    }

    fun push(card: Card, relativeTime: Long) {
        coming.push(Scheduled(time = world.time.tick + relativeTime, card = card))
    }

    private fun use(card: Card) {
        require(slot.contains(card))
        card.apply(world).also { result ->
            history.add(HistoryItem(world.time.tick, card, result))
            slot.cards.remove(card)
            ActionLogging.story(card.id, "卡片使用 - ${card.brief}", listOf())
        }
    }

    fun tick() {
        val list = coming.cards.filter {
            it.time <= world.time.tick
        }
        list.forEach {
            coming.cards.remove(it)
            pck.cards.add(it.card)
            if (pck.cards.size > pck.capacity) {
                slot.cards.add(pck.cards.removeAt(pck.cards.size - 1))
            }
        }
    }

    fun useInSlot() {
        inSlot().forEach {
            use(it)
        }
    }


    fun inSlot(): List<Card> {
        return slot.cards
    }

    fun inPackage(): List<Card> {
        return pck.cards
    }

}