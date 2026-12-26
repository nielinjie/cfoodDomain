package xyz.nietongxue.cfood.domain.story

import xyz.nietongxue.cfood.domain.base.Duration

/**
 * 需要频繁调节的参数。
 * 影响整体感官的。
 */
object Balance {
    object Custom {
        object Simple { //
            val MaxWait: Int = 200 // 耐心，n 个 tick 消耗到零。
            val EatSpeed: Int = 10 // 吃饭速度，eat 每次吃掉的百分比。
            val AttackPower: Int = 10 // 攻击力，attack 每次攻击的伤害。
            val AttackingSatisfy: Int = 80 // 攻击满足度，到达此值以后停止攻击。
        }
    }

    object Facility {
        val MaxHealth: Int = 100 // 初始生命值
    }

    object Time {
        /**
         * 注意领域时间，100滴为一辰，8辰为一旦，10日为一季，4季为一年
         * TODO，调整，建议顺序：一辰，一旦。
         */
        val HourTicks: Long = 100  // 100 ticks 叫做一个 hour
        val DayTicks: Long = 8 * HourTicks // 8 hours 叫做一个 day。
        val SeasonTicks: Long = 10 * DayTicks // 10 days 叫做一个 Season。
        val YearTicks: Long = 4 * SeasonTicks // 4 days 叫做一个 year。

        val Year: Duration = Duration(YearTicks)
        val Season: Duration = Duration(SeasonTicks)
        val Day: Duration = Duration(DayTicks)
        val Hour: Duration = Duration(HourTicks)
    }

    object Cards {
        object Package {
            val Capacity: Int = 5
        }

        object Slot {
            val Capacity: Int = 3
            val Interval: Duration = Duration.DAY
        }
    }
}
