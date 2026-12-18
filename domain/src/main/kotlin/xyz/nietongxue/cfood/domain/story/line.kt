package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.world.World




data class AtTime(val id: Id = v7(), val time: Long, val card: Card)
data class HistoryItem(val time: Long, val card: Card, val result: Any?)

class TimeLine(
    val world: World
) {
    val cards: MutableList<AtTime> = mutableListOf()
    val history: MutableList<HistoryItem> = mutableListOf()
    fun atTime() {
        world.time.also { time ->
            val use = cards.filter {
                it.time == time.tick
            }
            use.forEach { item ->
                item.card.apply(world).also { result ->
                    history.add(HistoryItem(time.tick, item.card, result))
                }
            }
        }
    }

    fun push(card: Card, time: Time) {
        cards.add(AtTime(time = time.tick, card = card))
    }
}