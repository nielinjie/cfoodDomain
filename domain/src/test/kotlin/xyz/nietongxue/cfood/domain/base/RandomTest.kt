package xyz.nietongxue.cfood.domain.base

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * sample 按权重随机采样测试
 */
class RandomTest {

    private fun runSample(wights: Wights, list: List<String>, times: Int): Map<String, Int> {
        val counter = mutableMapOf<String, Int>()
        repeat(times) {
            val picked = sample(wights, list)
            counter[picked] = (counter[picked] ?: 0) + 1
        }
        return counter
    }

    private fun assertRatio(expected: Double, actual: Double, tolerance: Double = 0.03) {
        assertTrue(abs(expected - actual) <= tolerance, "expected ratio $expected but was $actual")
    }

    /**
     * 空列表无法采样
     */
    @Test
    fun testEmptyList() {
        assertFailsWith<IllegalArgumentException> {
            sample(Wights(), emptyList<String>())
        }
    }

    /**
     * 权重总和为 0 时无法采样
     */
    @Test
    fun testZeroTotalWeight() {
        val wights = Wights().apply {
            wight(0, 0)
            wight(1, 0)
        }
        assertFailsWith<IllegalArgumentException> {
            sample(wights, listOf("a", "b"))
        }
    }

    /**
     * 只有一个元素时总是返回它
     */
    @Test
    fun testSingleElement() {
        val wights = Wights().apply { wight(0, 5) }
        repeat(100) {
            assertEquals("only", sample(wights, listOf("only")))
        }
    }

    /**
     * 权重为 0 的元素永远不会被选中
     */
    @Test
    fun testZeroWeightNeverPicked() {
        val wights = Wights().apply {
            wight(0, 0)
            wight(1, 1)
            wight(2, 0)
        }
        val counter = runSample(wights, listOf("a", "b", "c"), 1000)
        assertEquals(0, counter["a"] ?: 0)
        assertEquals(1000, counter["b"] ?: 0)
        assertEquals(0, counter["c"] ?: 0)
    }

    /**
     * 负权重视为 0，未指定权重的下标默认为 1
     */
    @Test
    fun testNegativeWeightAndDefaultWeight() {
        val wights = Wights().apply { wight(0, -3) }
        // index 0 负权重视为 0；index 1 未指定默认 1；index 2 指定 1
        val counter = runSample(wights, listOf("a", "b", "c"), 6000)
        assertEquals(0, counter["a"] ?: 0)
        assertRatio(0.5, (counter["b"] ?: 0) / 6000.0)
        assertRatio(0.5, (counter["c"] ?: 0) / 6000.0)
    }

    /**
     * 权重 [1, 3] 应大致按 1:3 分布（约 25% / 75%）
     */
    @Test
    fun testWeightedDistribution() {
        val wights = Wights().apply {
            wight(0, 1)
            wight(1, 3)
        }
        val times = 20000
        val counter = runSample(wights, listOf("a", "b"), times)
        assertRatio(0.25, (counter["a"] ?: 0) / times.toDouble())
        assertRatio(0.75, (counter["b"] ?: 0) / times.toDouble())
    }

    /**
     * 默认 Wights 各元素等概率
     */
    @Test
    fun testDefaultUniform() {
        val times = 15000
        val counter = runSample(Wights(), listOf("a", "b", "c"), times)
        assertRatio(1.0 / 3, (counter["a"] ?: 0) / times.toDouble())
        assertRatio(1.0 / 3, (counter["b"] ?: 0) / times.toDouble())
        assertRatio(1.0 / 3, (counter["c"] ?: 0) / times.toDouble())
    }
}
