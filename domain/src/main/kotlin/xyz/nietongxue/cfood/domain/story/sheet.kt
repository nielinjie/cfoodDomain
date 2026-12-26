package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Duration
import xyz.nietongxue.cfood.domain.base.normal
import xyz.nietongxue.cfood.domain.customer.*
import xyz.nietongxue.cfood.domain.materials.MaterialCard
import xyz.nietongxue.cfood.domain.materials.MaterialEntry
import xyz.nietongxue.cfood.domain.recipe.RecipeCard
import xyz.nietongxue.cfood.domain.recipe.recipeExample
import xyz.nietongxue.cfood.domain.staff.StaffCard


/**
 * 卡片流，一定程度上就是故事情节。
 */
object Sheet {


    /**
     * 按时间排期的卡片流。
     *
     */
    fun schedule(timeRange: LongRange): List<Scheduled> {
        return listOf(
            every(
                Duration.HOUR, timeRange, 30, random(
                    {
                        CustomerCard(getName(), ProductWish("TOMATO_EGG"), Character.Irritability)
                    },
//                    {
//                        CustomerCard(getName(), ProductWish("TOMATO_EGG"), Character.Patience)
//                    },
                )
            ),
            every(Duration.HOUR * 2.5, timeRange) {
                CustomerCard(
                    getName(),
                    LikingWish(Liking(LikingValue.of(LikingDimensions.SWEET, 0.9f)))
                )
            },


            every(Duration.DAY, timeRange) {
                MaterialCard(
                    listOf(
                        MaterialEntry("TOMATO", 10),
                        MaterialEntry("EGG", 10),
                    )
                )
            },
            fix(0) { RecipeCard(recipeExample) },
            fix(0) { StaffCard(getStaffName()) },
            every(Balance.Cards.Slot.Interval, timeRange) {
                SlotRestoreCard()
            }
        ).flatten().filter { it.time in timeRange }.sortedBy { it.time }
    }

    fun random(vararg createCard: () -> Card): () -> Card {
        return { createCard.random()() }
    }

    fun every(duration: Duration, timeRange: LongRange, plusPercent: Int = 0, createCard: () -> Card): List<Scheduled> {
        return (timeRange).step(duration.tick).toList().map {
            val width = duration.tick * plusPercent / 100
            val time = (it - width..it + width).normal()
            Scheduled(time.coerceAtLeast(timeRange.first), createCard())
        }
    }

    fun once(duration: Duration, timeRange: LongRange, createCard: () -> Card): List<Scheduled> {
        return listOf(Scheduled(((timeRange.first) + duration.tick), createCard()))
    }

    fun fix(time: Long, createCard: () -> Card): List<Scheduled> {
        return listOf(Scheduled(time, createCard()))
    }

}


