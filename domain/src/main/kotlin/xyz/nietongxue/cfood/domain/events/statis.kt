package xyz.nietongxue.cfood.domain.events

import xyz.nietongxue.cfood.domain.base.NamedPeriod
import xyz.nietongxue.cfood.domain.base.Period
import xyz.nietongxue.cfood.domain.base.PeriodUnit
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.world.world


object Statistics {
    fun satisfyByHour(): List<Pair<NamedPeriod, Int>> {
        TODO()
    }

    fun eventsByHour(): List<Pair<NamedPeriod, Int>> {
        return (splitBy(PeriodUnit.HOUR) { it.level > LogLevel.EVENTS }).map {
            it.first to it.second.count()
        }
    }

    fun splitBy(unit: PeriodUnit, filter: (LogRecord) -> Boolean): List<Pair<NamedPeriod, List<LogRecord>>> {
        val periods = Period.of(Time(0), world!!.time, unit)
        val records = ActionLogging.getRecords().filter { filter(it) }
        return periods.map { np ->
            np to records.filter { np.period.contains(it.time.toLong()) }
        }
    }
}