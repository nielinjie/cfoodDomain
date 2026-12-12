package xyz.nietongxue.cfood.domain.customer

import kotlin.math.sqrt


data class LikingValue(val dimension: String, val score: Float) {

    /** 对应的偏好维度，未知维度（如上游数据里拼错的维度名）返回 null。 */
    val knownDimension: LikingDimensions?
        get() = LikingDimensions.byDimension(dimension)

    companion object {
        /** 按维度构造，超出取值范围的分值会被收束到边界。 */
        fun of(dimension: LikingDimensions, score: Float) =
            LikingValue(dimension.dimension, dimension.clamp(score))
    }
}

/**
 * 口味倾向，一个稀疏向量：只记录出现过的维度，未出现的维度按 0 处理。
 * 顾客的偏好与菜品的口味标签（Product.likingTags）都用它表示，故可直接比较。
 */
data class Liking(val values: List<LikingValue>) {
    constructor(vararg values: LikingValue) : this(listOf(*values))

    /** 维度 -> 分值。同一维度重复出现时以最后一个为准。 */
    private val vector: Map<String, Float> = values.associate { it.dimension to it.score }

    /**
     * 余弦相似度，取值 [-1, 1]，1 表示两个向量方向完全一致。
     * 缺失的维度按 0 参与点积与模长计算。
     * 任一方为空向量或零向量时方向无从谈起，返回 0。
     */
    fun similar(other: Liking): Float {
        if (vector.isEmpty() || other.vector.isEmpty()) return 0f
        var dot = 0f
        var thisSquare = 0f
        var otherSquare = 0f
        for (dimension in vector.keys + other.vector.keys) {
            val a = vector[dimension] ?: 0f
            val b = other.vector[dimension] ?: 0f
            dot += a * b
            thisSquare += a * a
            otherSquare += b * b
        }
        if (thisSquare == 0f || otherSquare == 0f) return 0f
        return dot / (sqrt(thisSquare) * sqrt(otherSquare))
    }

    /**
     * 与一组口味标签的相似度，例如 Product.likingTags。
     */
    fun similar(other: List<LikingValue>): Float = similar(Liking(other))

    /**
     * 余弦距离 = 1 - 余弦相似度，取值 [0, 2]，越小越像。
     */
    fun distance(other: Liking): Float = 1f - similar(other)
}

/**
 * 偏好维度及其取值范围。
 *
 * 维度名（[dimension]）与 [LikingValue.dimension] 一致，也是 JSON / JS 侧使用的字面量；
 * 分值一律应落在 [range] 内，越界时用 [clamp] 收束，避免破坏余弦相似度的可比性。
 */
enum class LikingDimensions(
    val dimension: String,
    val range: ClosedFloatingPointRange<Float>,
) {
    /** 甜度：0 不甜，1 极甜 */
    SWEET("甜", 0f..1f),

    /** 咸度：0 不咸，1 极咸 */
    SALTY("咸", 0f..1f),

    /** 辣度：0 不辣，1 极辣 */
    SPICY("辣", 0f..1f),

    /** 酸度：0 不酸，1 极酸 */
    SOUR("酸", 0f..1f),

    /** 荤素：-1 全素，0 不忌，1 全荤 */
    MEAT_VEG("荤素", -1f..1f),

    /** 丰俭：-1 俭，0 中性，1 丰 */
    FANCY("丰俭", -1f..1f),

    /** 精致：0 粗犷，1 精致 */
    REFINED("精致", 0f..1f);

    val min: Float get() = range.start
    val max: Float get() = range.endInclusive

    /** 把分值收束到本维度的取值范围。 */
    fun clamp(score: Float): Float = score.coerceIn(range)

    /** 分值是否落在本维度的取值范围。 */
    fun accepts(score: Float): Boolean = score in range

    companion object {
        fun byDimension(dimension: String): LikingDimensions? =
            entries.find { it.dimension == dimension }
    }
}
