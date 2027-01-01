package xyz.nietongxue.cfood.domain.base

import kotlinx.serialization.Serializable
import xyz.nietongxue.cfood.domain.story.Balance.Time.DayTicks
import xyz.nietongxue.cfood.domain.story.Balance.Time.HourTicks
import xyz.nietongxue.cfood.domain.story.Balance.Time.SeasonTicks
import xyz.nietongxue.cfood.domain.story.Balance.Time.YearTicks

@Serializable
data class Time(val tick: Long) {
    fun plusHours(hours: Int): Time {
        return this.plus(Duration.hours(hours))
    }

    fun plusDays(days: Int): Time {
        return this.plus(Duration.days(days))
    }

    fun next(): Time {
        return Time(tick + 1)
    }

    fun plus(duration: Duration): Time {
        return Time(tick + duration.tick)
    }
    fun isHourBegin(): Boolean {
        return tick % HourTicks == 0L
    }
    fun isDayBegin(): Boolean {
        return tick % DayTicks == 0L
    }
    fun isSeasonBegin(): Boolean {
        return tick % SeasonTicks == 0L
    }
    fun isYearBegin(): Boolean {
        return tick % YearTicks == 0L
    }
}

data class Duration(val tick: Long) {
    operator fun plus(duration: Duration): Duration {
        return Duration(tick + duration.tick)
    }

    operator fun times(other: Int): Duration {
        return Duration(tick * other)
    }

    operator fun times(double: Double): Duration {
        return Duration((tick * double).toLong())
    }

    companion object {
        val DAY = Duration(8 * 100)
        val HOUR = Duration(100)
        fun days(days: Int): Duration {
            return DAY * days
        }

        fun hours(hours: Int): Duration {
            return HOUR * hours
        }
    }
}

enum class PeriodUnit {
    HOUR,
    DAY, SEASON, YEAR
}
@Serializable
data class Period(val start: Time, val end: Time) {
    fun contains(time: Time): Boolean {
        return time.tick >= start.tick && time.tick < end.tick
    }

    fun contains(tick: Long): Boolean {
        return tick >= start.tick && tick < end.tick
    }

    companion object {
        fun of(start: Time, end: Time): Period {
            return Period(start, end)
        }

        fun of(start: Time, end: Time, unit: PeriodUnit): List<NamedPeriod> {
            val eachTicks = when (unit) {
                PeriodUnit.HOUR -> HourTicks
                PeriodUnit.DAY -> DayTicks
                PeriodUnit.SEASON -> SeasonTicks
                PeriodUnit.YEAR -> YearTicks
            }
            return ((start.tick / eachTicks)..(end.tick / eachTicks)).map {
                NamedPeriod(
                    it.toInt(), unit,
                    of(Time(it * eachTicks), Time((it + 1) * eachTicks))
                )
            }
        }

        fun ofHours(start: Time, end: Time): List<NamedPeriod> {
            return of(start, end, PeriodUnit.HOUR)
        }

    }

}
@Serializable
data class NamedPeriod(val name: Int, val unit: PeriodUnit, val period: Period) {
}





