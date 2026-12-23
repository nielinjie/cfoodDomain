package xyz.nietongxue.cfood.domain.base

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




