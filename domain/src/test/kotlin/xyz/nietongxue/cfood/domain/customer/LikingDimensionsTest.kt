package xyz.nietongxue.cfood.domain.customer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * 偏好维度常量与取值范围测试
 */
class LikingDimensionsTest {

    /**
     * 维度名与文档一致，且每个维度只有一个常量
     */
    @Test
    fun testDimensionNames() {
        val names = LikingDimensions.entries.map { it.dimension }

        assertEquals(listOf("甜", "咸", "辣", "酸", "荤素", "丰俭", "精致"), names)
        assertEquals(names.size, names.toSet().size, "维度名不应重复")
    }

    /**
     * 取值范围：单极维度 0-1，双极维度 -1-1
     */
    @Test
    fun testRanges() {
        listOf(LikingDimensions.SWEET, LikingDimensions.SALTY, LikingDimensions.SPICY,
            LikingDimensions.SOUR, LikingDimensions.REFINED).forEach {
            assertEquals(0f, it.min, "${it.dimension} 下界")
            assertEquals(1f, it.max, "${it.dimension} 上界")
        }
        listOf(LikingDimensions.MEAT_VEG, LikingDimensions.FANCY).forEach {
            assertEquals(-1f, it.min, "${it.dimension} 下界")
            assertEquals(1f, it.max, "${it.dimension} 上界")
        }
    }

    /**
     * accepts 判断分值是否在范围内
     */
    @Test
    fun testAccepts() {
        assertTrue(LikingDimensions.SWEET.accepts(0f))
        assertTrue(LikingDimensions.SWEET.accepts(1f))
        assertFalse(LikingDimensions.SWEET.accepts(-0.1f))
        assertFalse(LikingDimensions.SWEET.accepts(1.1f))

        // 荤素可以取负值
        assertTrue(LikingDimensions.MEAT_VEG.accepts(-1f))
        assertTrue(LikingDimensions.MEAT_VEG.accepts(-0.5f))
        assertFalse(LikingDimensions.MEAT_VEG.accepts(-1.5f))
    }

    /**
     * clamp 把越界分值收束到边界，范围内原样返回
     */
    @Test
    fun testClamp() {
        assertEquals(1f, LikingDimensions.SWEET.clamp(3f))
        assertEquals(0f, LikingDimensions.SWEET.clamp(-2f))
        assertEquals(0.6f, LikingDimensions.SWEET.clamp(0.6f))

        assertEquals(-1f, LikingDimensions.MEAT_VEG.clamp(-9f))
        assertEquals(1f, LikingDimensions.MEAT_VEG.clamp(9f))
    }

    /**
     * 按维度名查找，未知名返回 null
     */
    @Test
    fun testByDimension() {
        assertSame(LikingDimensions.SPICY, LikingDimensions.byDimension("辣"))
        assertSame(LikingDimensions.MEAT_VEG, LikingDimensions.byDimension("荤素"))
        assertNull(LikingDimensions.byDimension("苦"))
        assertNull(LikingDimensions.byDimension(""))
    }

    /**
     * LikingValue 与维度常量互认：of 构造时收束分值，knownDimension 反查维度
     */
    @Test
    fun testLikingValueWithDimension() {
        val value = LikingValue.of(LikingDimensions.SWEET, 1.5f)

        assertEquals(LikingValue("甜", 1f), value)
        assertSame(LikingDimensions.SWEET, value.knownDimension)

        val unknown = LikingValue("苦", 0.5f)
        assertNull(unknown.knownDimension)
    }

    /**
     * 用维度常量构造的偏好仍可参与余弦相似度计算
     */
    @Test
    fun testSimilarWithDimensionConstants() {
        val customer = Liking(
            listOf(
                LikingValue.of(LikingDimensions.SWEET, 0.8f),
                LikingValue.of(LikingDimensions.MEAT_VEG, -1f),
            )
        )
        val dish = Liking(
            listOf(
                LikingValue.of(LikingDimensions.SWEET, 0.4f),
                LikingValue.of(LikingDimensions.MEAT_VEG, -0.5f),
            )
        )

        assertTrue(customer.similar(dish) > 0.99f, "同向偏好相似度应接近 1")
        assertTrue(customer.distance(dish) < 0.01f)
    }
}
