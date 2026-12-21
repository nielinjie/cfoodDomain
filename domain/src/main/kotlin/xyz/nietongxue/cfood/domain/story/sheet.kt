package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Duration
import xyz.nietongxue.cfood.domain.customer.CustomerCard
import xyz.nietongxue.cfood.domain.customer.ProductWish

class Sheet {
    fun cards(start: Long, end: Long): List<AtTime> {
        return listOf(
            CustomerCard("mouth", ProductWish("TOMATO_EGG")).every(Duration.HOUR, start, end)

        ).flatten()
    }
}

fun CustomerCard.every(duration: Duration, start: Long, end: Long): List<AtTime> {
    val ticks: LongProgression = (start..end).step(duration.tick)
    return ticks.map { AtTime(time = it, card = this.copy(name = getNames().single())) }
}
