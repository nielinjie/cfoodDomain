package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.world.World


data class Scheduled(val time: Long, val card: Card)
data class HistoryItem(val time: Long, val card: Card, val result: Any?)

class Coming(
    val world: World
) {
    val cards: MutableList<Scheduled> = mutableListOf()


    fun push(scheduled: Scheduled) {
        cards.add(scheduled)
//        ActionLogging.story(scheduled.card.id, "卡片出现 - ${scheduled.card.brief}", listOf())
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
    var capacity: Int = Balance.Cards.Package.Capacity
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

    /**
     * TODO 分次加载 card。
     */
    fun schedule() {
        Sheet.schedule(0L..Balance.Time.Year.times(1).tick).forEach {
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

    fun useInPackage(cardId: Id) {
        val card = this.pck.cards.find { it.id == cardId }
        card?.also {
            slot.cards.add(it)
            this.pck.cards.remove(it)
            ActionLogging.story(card.id, "卡片入槽 - ${card.brief}", listOf())
        }
    }

    fun tick() {
        val list = coming.cards.filter {
            it.time <= world.time.tick
        }
        list.forEach {
            coming.cards.remove(it)
            // 负面卡片不能进入 package，直接到 slot
            if (it.card.faction == Faction.Negative) {
                slot.cards.add(it.card)
            } else {
                pck.cards.add(it.card)
                if (pck.cards.size > pck.capacity) {
                    slot.cards.add(pck.cards.removeAt(pck.cards.size - 1))
                }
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

    fun reorderInPackage(ids: List<Id>) {
        val newOrderedCards = ids.map { id -> pck.cards.find { it.id == id }!! }
        pck.cards.clear()
        pck.cards.addAll(newOrderedCards)
    }
}

