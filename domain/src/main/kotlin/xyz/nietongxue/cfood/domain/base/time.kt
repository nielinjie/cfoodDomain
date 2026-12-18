package xyz.nietongxue.cfood.domain.base


data class Time(val tick: Long) {
    fun plusHours(hours: Int): Time {
        return this.plus(hours(hours))
    }

    fun plusDays(days: Int): Time {
        return this.plus(days(days))
    }

    fun next(): Time {
        return Time(tick + 1)
    }

    fun plus(duration: Duration): Time {
        return Time(tick + duration.tick)
    }
}

data class Duration(val tick: Long) {
    operator fun plus(duration: Duration): Duration {
        return Duration(tick + duration.tick)
    }

    operator fun times(other: Int): Duration {
        return Duration(tick * other)
    }
}

/**
 * 注意领域时间，100滴为一辰，8辰为一旦，10日为一季，4季为一年
 * TODO，调整，建议顺序：一辰，一旦。
 */

val DAN = Duration(8 * 100)
val CHENG = Duration(100)
fun days(days: Int): Duration {
    return DAN * days
}

fun hours(hours: Int): Duration {
    return CHENG * hours
}
