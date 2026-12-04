package xyz.nietongxue.cfood.domain.base

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * LocalDateTime.plusHours 方法测试类
 */
class LocalDateTimeTest {

    /**
     * 测试1：基本的小时加法 - 同一天内
     */
    @Test
    fun testPlusHoursWithinSameDay() {
        val dateTime = LocalDateTime(2026, 12, 4, 10, 30, 0)
        val result = dateTime.plusHours(2)
        
        println("测试1 - 基本小时加法（同一天）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +2")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(12, result.month)
        assertEquals(4, result.day)
        assertEquals(12, result.hour)
        assertEquals(30, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试2：跨天的小时加法
     */
    @Test
    fun testPlusHoursCrossDay() {
        val dateTime = LocalDateTime(2026, 12, 4, 22, 0, 0)
        val result = dateTime.plusHours(5)
        
        println("\n测试2 - 跨天小时加法:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +5")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(12, result.month)
        assertEquals(5, result.day) // 跨到第二天
        assertEquals(3, result.hour) // 22 + 5 = 27, 即第二天3点
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试3：跨月的小时加法
     */
    @Test
    fun testPlusHoursCrossMonth() {
        val dateTime = LocalDateTime(2026, 12, 31, 20, 0, 0)
        val result = dateTime.plusHours(10)
        
        println("\n测试3 - 跨月小时加法:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +10")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2027, result.year) // 跨年
        assertEquals(1, result.month) // 跨到下个月
        assertEquals(1, result.day) // 下个月1号
        assertEquals(6, result.hour) // 20 + 10 = 30, 即第二天6点
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试4：跨年小时加法
     */
    @Test
    fun testPlusHoursCrossYear() {
        val dateTime = LocalDateTime(2026, 12, 31, 23, 30, 45)
        val result = dateTime.plusHours(2)
        
        println("\n测试4 - 跨年小时加法:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +2")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2027, result.year)
        assertEquals(1, result.month)
        assertEquals(1, result.day)
        assertEquals(1, result.hour) // 23 + 2 = 25, 即第二天1点
        assertEquals(30, result.minute)
        assertEquals(45, result.second)
    }

    /**
     * 测试5：加0小时 - 应该返回相同时间
     */
    @Test
    fun testPlusHoursZero() {
        val dateTime = LocalDateTime(2026, 6, 15, 14, 30, 20)
        val result = dateTime.plusHours(0)
        
        println("\n测试5 - 加0小时:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +0")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(dateTime.year, result.year)
        assertEquals(dateTime.month, result.month)
        assertEquals(dateTime.day, result.day)
        assertEquals(dateTime.hour, result.hour)
        assertEquals(dateTime.minute, result.minute)
        assertEquals(dateTime.second, result.second)
    }

    /**
     * 测试6：加大量小时（多天）
     */
    @Test
    fun testPlusHoursLargeAmount() {
        val dateTime = LocalDateTime(2026, 1, 1, 0, 0, 0)
        val result = dateTime.plusHours(72) // 3天
        
        println("\n测试6 - 加大量小时（72小时=3天）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +72")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(1, result.month)
        assertEquals(4, result.day) // 1号 + 3天 = 4号
        assertEquals(0, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试7：保留分钟和秒
     */
    @Test
    fun testPlusHoursPreservesMinutesAndSeconds() {
        val dateTime = LocalDateTime(2026, 8, 20, 15, 45, 30)
        val result = dateTime.plusHours(3)
        
        println("\n测试7 - 保留分钟和秒:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +3")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(18, result.hour)
        assertEquals(45, result.minute) // 分钟应该保持不变
        assertEquals(30, result.second) // 秒应该保持不变
    }

    /**
     * 测试8：午夜时间加法
     */
    @Test
    fun testPlusHoursFromMidnight() {
        val dateTime = LocalDateTime(2026, 3, 15, 0, 0, 0)
        val result = dateTime.plusHours(24)
        
        println("\n测试8 - 从午夜开始加24小时:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +24")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(3, result.month)
        assertEquals(16, result.day) // 第二天
        assertEquals(0, result.hour) // 回到午夜
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试9：负数小时（往回减）
     */
    @Test
    fun testPlusHoursNegative() {
        val dateTime = LocalDateTime(2026, 5, 10, 10, 0, 0)
        val result = dateTime.plusHours(-5)
        
        println("\n测试9 - 负数小时（往回减）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: -5")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(5, result.month)
        assertEquals(10, result.day)
        assertEquals(5, result.hour) // 10 - 5 = 5
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试10：负数小时跨天
     */
    @Test
    fun testPlusHoursNegativeCrossDay() {
        val dateTime = LocalDateTime(2026, 7, 20, 3, 0, 0)
        val result = dateTime.plusHours(-5)
        
        println("\n测试10 - 负数小时跨天:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: -5")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(7, result.month)
        assertEquals(19, result.day) // 前一天
        assertEquals(22, result.hour) // 3 - 5 = -2, 即前一天22点
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试11：闰年2月跨月
     */
    @Test
    fun testPlusHoursLeapYearFebruary() {
        // 2024是闰年，2月有29天
        val dateTime = LocalDateTime(2024, 2, 29, 20, 0, 0)
        val result = dateTime.plusHours(10)
        
        println("\n测试11 - 闰年2月跨月:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +10")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2024, result.year)
        assertEquals(3, result.month) // 跨到3月
        assertEquals(1, result.day) // 3月1日
        assertEquals(6, result.hour) // 20 + 10 = 30, 即第二天6点
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试12：非闰年2月跨月
     */
    @Test
    fun testPlusHoursNonLeapYearFebruary() {
        // 2025不是闰年，2月只有28天
        val dateTime = LocalDateTime(2025, 2, 28, 20, 0, 0)
        val result = dateTime.plusHours(10)
        
        println("\n测试12 - 非闰年2月跨月:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +10")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2025, result.year)
        assertEquals(3, result.month) // 跨到3月
        assertEquals(1, result.day) // 3月1日
        assertEquals(6, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试13：不同月份天数差异（30天的月份）
     */
    @Test
    fun testPlusHoursThirtyDayMonth() {
        val dateTime = LocalDateTime(2026, 4, 30, 20, 0, 0) // 4月有30天
        val result = dateTime.plusHours(10)
        
        println("\n测试13 - 30天月份跨月:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +10")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(5, result.month) // 跨到5月
        assertEquals(1, result.day) // 5月1日
        assertEquals(6, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试14：不同月份天数差异（31天的月份）
     */
    @Test
    fun testPlusHoursThirtyOneDayMonth() {
        val dateTime = LocalDateTime(2026, 5, 31, 20, 0, 0) // 5月有31天
        val result = dateTime.plusHours(10)
        
        println("\n测试14 - 31天月份跨月:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +10")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(6, result.month) // 跨到6月
        assertEquals(1, result.day) // 6月1日
        assertEquals(6, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试15：非常大的小时数（数百小时）
     */
    @Test
    fun testPlusHoursVeryLargeAmount() {
        val dateTime = LocalDateTime(2026, 1, 1, 12, 0, 0)
        val result = dateTime.plusHours(720) // 30天
        
        println("\n测试15 - 非常大的小时数（720小时=30天）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +720")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(1, result.month)
        assertEquals(31, result.day) // 1号 + 30天 = 31号
        assertEquals(12, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试16：不可变性验证 - 原始对象不应被修改
     */
    @Test
    fun testPlusHoursImmutability() {
        val dateTime = LocalDateTime(2026, 9, 15, 10, 30, 45)
        val originalHour = dateTime.hour
        val result = dateTime.plusHours(5)
        
        println("\n测试16 - 不可变性验证:")
        println("  原始时间小时: $originalHour")
        println("  结果时间小时: ${result.hour}")
        println("  原始对象小时后: ${dateTime.hour}")
        
        assertEquals(originalHour, dateTime.hour, "原始对象的小时不应被修改")
        assertEquals(15, result.hour, "新对象的小时应正确计算")
        assertTrue(dateTime !== result, "应返回新的对象实例")
    }

    /**
     * 测试17：连续调用 plusHours
     */
    @Test
    fun testPlusHoursChaining() {
        val dateTime = LocalDateTime(2026, 1, 1, 0, 0, 0)
        val result = dateTime.plusHours(12).plusHours(12).plusHours(12)
        
        println("\n测试17 - 连续调用 plusHours:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  连续增加: +12, +12, +12 (共36小时)")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(1, result.month)
        assertEquals(2, result.day) // 1号 + 1.5天 = 2号中午
        assertEquals(12, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试18：边界值 - 23:59:59 加1小时
     */
    @Test
    fun testPlusHoursBoundaryEndOfDay() {
        val dateTime = LocalDateTime(2026, 6, 15, 23, 59, 59)
        val result = dateTime.plusHours(1)
        
        println("\n测试18 - 边界值（23:59:59 加1小时）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: +1")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(6, result.month)
        assertEquals(16, result.day)
        assertEquals(0, result.hour)
        assertEquals(59, result.minute)
        assertEquals(59, result.second)
    }

    /**
     * 测试19：边界值 - 00:00:00 减1小时
     */
    @Test
    fun testPlusHoursBoundaryStartOfDay() {
        val dateTime = LocalDateTime(2026, 6, 15, 0, 0, 0)
        val result = dateTime.plusHours(-1)
        
        println("\n测试19 - 边界值（00:00:00 减1小时）:")
        println("  原始时间: ${dateTime.year}-${dateTime.month}-${dateTime.day} ${dateTime.hour}:${dateTime.minute}:${dateTime.second}")
        println("  增加小时: -1")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        assertEquals(2026, result.year)
        assertEquals(6, result.month)
        assertEquals(14, result.day) // 前一天
        assertEquals(23, result.hour)
        assertEquals(0, result.minute)
        assertEquals(0, result.second)
    }

    /**
     * 测试20：使用 now() 创建的时间进行加法
     */
    @Test
    fun testPlusHoursWithNow() {
        val now = LocalDateTime.now()
        val result = now.plusHours(24)
        
        println("\n测试20 - 使用 now() 创建的时间:")
        println("  当前时间: ${now.year}-${now.month}-${now.day} ${now.hour}:${now.minute}:${now.second}")
        println("  增加小时: +24")
        println("  结果时间: ${result.year}-${result.month}-${result.day} ${result.hour}:${result.minute}:${result.second}")
        
        // 验证时间增加了约24小时
        assertEquals(now.minute, result.minute, "分钟应该保持不变")
        assertEquals(now.second, result.second, "秒应该保持不变")
        
        // 日期应该增加1天（或小时增加24）
        val expectedDay = if (now.hour < 24) now.day + 1 else now.day
        assertTrue(result.day >= expectedDay || result.month != now.month || result.year != now.year, 
            "日期应该至少增加1天")
    }
}
