package xyz.nietongxue.cfood.domain.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Period.of / Period.ofHours 按时间单位切分时间段的测试
 * 注意：HourTicks 为 100、DayTicks 为 800（见 Balance.Time）
 */
class PeriodTest {

    private fun np(name: Int, unit: PeriodUnit, startTick: Long, endTick: Long) =
        NamedPeriod(name, unit, Period(Time(startTick), Time(endTick)))

    @Test
    fun testSameHourReturnsSinglePeriod() {
        val result = Period.ofHours(Time(0), Time(50))
        assertEquals(1, result.size)
        assertEquals(np(0, PeriodUnit.HOUR, 0, 100), result[0])
    }

    @Test
    fun testStartInMiddleOfHour() {
        val result = Period.ofHours(Time(130), Time(180))
        assertEquals(
            listOf(np(1, PeriodUnit.HOUR, 100, 200)),
            result
        )
    }

    @Test
    fun testStartOnHourBoundary() {
        val result = Period.ofHours(Time(100), Time(150))
        assertEquals(
            listOf(np(1, PeriodUnit.HOUR, 100, 200)),
            result
        )
    }

    @Test
    fun testSpansMultipleHours() {
        val result = Period.ofHours(Time(30), Time(220))
        assertEquals(
            listOf(
                np(0, PeriodUnit.HOUR, 0, 100),
                np(1, PeriodUnit.HOUR, 100, 200),
                np(2, PeriodUnit.HOUR, 200, 300),
            ),
            result
        )
    }

    @Test
    fun testPeriodsAreContiguousAndCoverWholeHours() {
        val result = Period.ofHours(Time(0), Time(450))
        assertEquals(5, result.size)
        result.forEachIndexed { index, named ->
            assertEquals(index, named.name)
            assertEquals(PeriodUnit.HOUR, named.unit)
            assertEquals(Time(index * 100L), named.period.start)
            assertEquals(Time((index + 1) * 100L), named.period.end)
            if (index > 0) {
                assertEquals(result[index - 1].period.end, named.period.start)
            }
        }
    }

    /**
     * 当前实现 startIndex..endIndex 为闭区间：end 恰好落在小时边界时，
     * 会多包含一个以 end 开头的小时
     */
    @Test
    fun testEndOnHourBoundaryIncludesExtraHour() {
        val result = Period.ofHours(Time(0), Time(100))
        assertEquals(
            listOf(
                np(0, PeriodUnit.HOUR, 0, 100),
                np(1, PeriodUnit.HOUR, 100, 200),
            ),
            result
        )
    }

    @Test
    fun testLargeTickValues() {
        val result = Period.ofHours(Time(12345), Time(12500))
        assertEquals(
            listOf(
                np(123, PeriodUnit.HOUR, 12300, 12400),
                np(124, PeriodUnit.HOUR, 12400, 12500),
                np(125, PeriodUnit.HOUR, 12500, 12600),
            ),
            result
        )
    }

    @Test
    fun testPeriodContainsRespectsHalfOpenRange() {
        val result = Period.ofHours(Time(50), Time(120))
        val period = result[1].period // [100, 200)
        assertTrue(period.contains(Time(100)))
        assertTrue(period.contains(Time(199)))
        assertFalse(period.contains(Time(200)))
        assertFalse(period.contains(Time(99)))
    }

    @Test
    fun testPeriodContainsTickOverload() {
        val period = Period(Time(100), Time(200))
        assertTrue(period.contains(100L))
        assertTrue(period.contains(199L))
        assertFalse(period.contains(99L))
        assertFalse(period.contains(200L))
    }

    @Test
    fun testStartAfterEndReturnsEmpty() {
        assertTrue(Period.ofHours(Time(300), Time(50)).isEmpty())
    }

    @Test
    fun testOfDayUnit() {
        val result = Period.of(Time(0), Time(800), PeriodUnit.DAY)
        assertEquals(
            listOf(
                np(0, PeriodUnit.DAY, 0, 800),
                np(1, PeriodUnit.DAY, 800, 1600),
            ),
            result
        )
    }

    @Test
    fun testOfDayUnitMiddleOfDay() {
        val result = Period.of(Time(900), Time(1500), PeriodUnit.DAY)
        assertEquals(
            listOf(np(1, PeriodUnit.DAY, 800, 1600)),
            result
        )
    }

    @Test
    fun testOfSeasonUnit() {
        // SeasonTicks = 8000
        val result = Period.of(Time(0), Time(8000), PeriodUnit.SEASON)
        assertEquals(
            listOf(
                np(0, PeriodUnit.SEASON, 0, 8000),
                np(1, PeriodUnit.SEASON, 8000, 16000),
            ),
            result
        )
    }

    @Test
    fun testOfYearUnit() {
        // YearTicks = 32000
        val result = Period.of(Time(100), Time(40000), PeriodUnit.YEAR)
        assertEquals(
            listOf(
                np(0, PeriodUnit.YEAR, 0, 32000),
                np(1, PeriodUnit.YEAR, 32000, 64000),
            ),
            result
        )
    }
}
