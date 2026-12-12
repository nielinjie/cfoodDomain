package xyz.nietongxue.cfood.domain.customer

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Liking 余弦相似度测试
 */
class LikingTest {

    private fun liking(vararg values: Pair<String, Float>) =
        Liking(values.map { LikingValue(it.first, it.second) })

    private fun assertNear(expected: Float, actual: Float, tolerance: Float = 1e-5f) {
        assertTrue(abs(expected - actual) <= tolerance, "expected $expected but was $actual")
    }

    /**
     * 方向完全一致：相似度 1，距离 0
     */
    @Test
    fun testSameDirection() {
        val a = liking("甜" to 0.8f, "咸" to 0.2f)
        val b = liking("甜" to 0.4f, "咸" to 0.1f)

        assertNear(1f, a.similar(b))
        assertNear(0f, a.distance(b))
    }

    /**
     * 只有一个维度重合、其余维度不同：正交，相似度 0
     */
    @Test
    fun testOrthogonal() {
        val a = liking("甜" to 0.9f)
        val b = liking("辣" to 0.6f)

        assertNear(0f, a.similar(b))
        assertNear(1f, a.distance(b))
    }

    /**
     * 同一维度取值相反（如荤素）：相似度 -1，距离 2
     */
    @Test
    fun testOpposite() {
        val meat = liking("荤素" to 1f)
        val veg = liking("荤素" to -1f)

        assertNear(-1f, meat.similar(veg))
        assertNear(2f, meat.distance(veg))
    }

    /**
     * 缺失的维度按 0 处理：A=(0.5, 0.5)，B=(0.5, 0)
     * 相似度 = 0.25 / (√0.5 × 0.5) ≈ 0.7071
     */
    @Test
    fun testMissingDimensionAsZero() {
        val a = liking("甜" to 0.5f, "咸" to 0.5f)
        val b = liking("甜" to 0.5f)

        assertNear(0.70710678f, a.similar(b))
        assertTrue(a.similar(b) < 1f)
    }

    /**
     * 空向量没有方向，相似度 0
     */
    @Test
    fun testEmptyVector() {
        val empty = Liking(emptyList())
        val sweet = liking("甜" to 1f)

        assertNear(0f, empty.similar(sweet))
        assertNear(0f, sweet.similar(empty))
        assertNear(0f, empty.similar(Liking(emptyList())))
    }

    /**
     * 与菜品口味标签（List<LikingValue>）比较，例如 Product.likingTags
     */
    @Test
    fun testSimilarWithProductTags() {
        val customer = liking("甜" to 0.9f, "辣" to 0.1f)
        val tags = listOf(LikingValue("甜", 0.8f), LikingValue("辣", 0.2f))

        assertNear(customer.similar(tags), customer.similar(Liking(tags)))
        assertTrue(customer.similar(tags) > 0.9f)
        // 顾客偏好甜辣（0.9, 0.1），纯辣菜品（0, 1）：相似度仅 0.1/√0.82 ≈ 0.11
        assertNear(0.11043153f, customer.similar(listOf(LikingValue("辣", 1f))))
        assertTrue(customer.distance(Liking(listOf(LikingValue("辣", 1f)))) > 0.8f)
    }

    /**
     * 相似度对称且与向量长度无关
     */
    @Test
    fun testSymmetryAndScaleInvariance() {
        val a = liking("甜" to 0.6f, "咸" to 0.3f)
        val b = liking("甜" to 0.2f, "咸" to 0.9f)

        assertNear(a.similar(b), b.similar(a))
        assertNear(a.similar(b), Liking(a.values.map { it.copy(score = it.score * 10) }).similar(b))
    }
}
