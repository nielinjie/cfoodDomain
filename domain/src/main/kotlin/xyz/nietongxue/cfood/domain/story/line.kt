package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.events.ActionLogging
import xyz.nietongxue.cfood.domain.world.World
import xyz.nietongxue.cfood.domain.world.TimeListener


data class Scheduled(val time: Long, val card: Card)
data class HistoryItem(val time: Long, val card: Card, val result: Any?)


/**
 * 可见、可用的。
 */
class Coming(
    val sheet: Sheet
) {
    val cards: MutableList<Scheduled> = mutableListOf()
    fun dump(range: LongRange){
        sheet.scheduled.filter { it.time in range }.also {
            cards.addAll(it)
        }
    }
}

/**
 * slot中的 card 会被强制使用。
 */
class Slot(
) {
    val cards: MutableList<Card> = mutableListOf()
    val maxCapacity: Int = Balance.Cards.Slot.Capacity
    var currentCapacity: Int = maxCapacity
    operator fun contains(card: Card): Boolean {
        return cards.map { it.id }.contains(card.id)
    }

    fun add(card: Card): Boolean {
        if (cards.size < currentCapacity) {
            cards.add(card)
            currentCapacity -= 1
            return true
        }
        return false
    }

    fun restore() {
        currentCapacity = maxCapacity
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

    fun add(card: Card): Boolean {
        if (cards.size < capacity) {
            cards.add(card)
            return true
        }
        return false
    }
}


class CardsService(val world: World) : TimeListener {
    val history: MutableList<HistoryItem> = mutableListOf()
    val coming: Coming = Coming(world.sheet)
    val slot: Slot = Slot()
    val pck: Package = Package()
    var autoUseCardsInPackage: Boolean = true

    init {
        world.addTimeListener(this)
    }



    override fun onDayBegin(time: Time) {
        coming.dump(time.tick..<time.tick + Balance.Time.DayTicks)
    }



    private fun use(card: Card) {
        require(slot.contains(card))
        card.apply(world).also { result ->
            history.add(HistoryItem(world.time.tick, card, result))
            slot.cards.remove(card)
            ActionLogging.story(card.id, "卡片使用 - ${card.brief}", listOf())
        }
    }

    private fun autoUse(card: Card) {
        card.apply(world).also { result ->
            history.add(HistoryItem(world.time.tick, card, result))
            ActionLogging.story(card.id, "卡片自动使用 - ${card.brief}", listOf())
        }
    }

    fun setAutoUseInPackage(on: Boolean) {
        this.autoUseCardsInPackage = on
        autoUseInPackageIfOn()
    }

    fun autoUseInPackageIfOn() {
        if (this.autoUseCardsInPackage) {
            val cards = pck.cards
            cards.forEach {
                useInPackage(it.id)
            }
        }
    }

    fun useInPackage(cardId: Id): Boolean {
        val card = this.pck.cards.find { it.id == cardId }
        require(card != null)
        val added = slot.add(card)
        if (!added) return false
        this.pck.cards.remove(card)
        ActionLogging.story(card.id, "卡片入槽 - ${card.brief}", listOf())
        return true
    }

    fun tick(): Boolean {
        val list = coming.cards.filter {
            it.time <= world.time.tick
        }
        //TODO auto 使用和手动使用是个规则。
        val autoUseCards = arrayOf(Faction.Negative, Faction.Neutral)
        list.forEach {
            coming.cards.remove(it)
            if (it.card.faction in autoUseCards) {
                autoUse(it.card)
            } else {
                val added = pck.add(it.card)
                if (!added) {
                    val slotAdded = slot.add(it.card)
                    if (!slotAdded) return false
                }
            }
        }
        autoUseInPackageIfOn()

        return true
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

    override fun onTick(time: Time) {
        val cardTick = this.tick()
        if (cardTick)
            this.useInSlot()
        else
            error("card ticked failed")
    }
}

