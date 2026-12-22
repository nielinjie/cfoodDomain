package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Duration
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.customer.CustomerCard
import xyz.nietongxue.cfood.domain.customer.Liking
import xyz.nietongxue.cfood.domain.customer.LikingDimensions
import xyz.nietongxue.cfood.domain.customer.LikingValue
import xyz.nietongxue.cfood.domain.customer.LikingWish
import xyz.nietongxue.cfood.domain.customer.ProductWish
import xyz.nietongxue.cfood.domain.materials.MaterialCard
import xyz.nietongxue.cfood.domain.materials.MaterialEntry
import xyz.nietongxue.cfood.domain.recipe.RecipeCard
import xyz.nietongxue.cfood.domain.recipe.recipeExample
import xyz.nietongxue.cfood.domain.staff.StaffCard

object Sheet {


    /**
     * 按时间排期的卡片流，惰性生成，适合长时间范围内的大量卡片。
     */
    fun schedule(timeEnd: Long = Duration(Balance.Time.YearTicks).times(5).tick): List<Scheduled> {
        return listOf(
            every(Duration.HOUR, timeEnd).map {
                Scheduled(
                    it.tick,
                    CustomerCard(getNames().single(), ProductWish("TOMATO_EGG"))
                )
            },
            every(Duration.HOUR, timeEnd).map {
                Scheduled(
                    it.tick, CustomerCard(
                        "SWEET",
                        LikingWish(Liking(LikingValue.of(LikingDimensions.SWEET, 0.9f)))
                    )
                )
            },

            every(Duration.DAY, timeEnd).map {
                Scheduled(
                    it.tick, MaterialCard(
                        listOf(
                            MaterialEntry("TOMATO", 10),
                            MaterialEntry("EGG", 10),
                        )
                    )
                )
            },
            listOf(Scheduled(0L, RecipeCard(recipeExample))),
            listOf(Scheduled(0L, StaffCard(getStaffName().single())))
        ).flatten()
    }
}

fun every(duration: Duration, timeEnd: Long): List<Time> {
    return (0L..timeEnd).step(duration.tick).toList().map { Time(it) }
}
