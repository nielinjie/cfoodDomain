package xyz.nietongxue.cfood.domain.base

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * 权重
 */
class Wights {
    val wights: MutableMap<Int, Int> = mutableMapOf()
    fun wight(index: Int, wight: Int) {
        require(wight >= 0) { "权重不能为负" }
        wights[index] = wight
    }

    fun seq(): Sequence<Int> = sequence {
        var index = 0
        while (true) {
            yield(wights[index] ?: 1)
            index++
        }
    }
}

/**
 * 根据给定的权重从列表中采样
 */
fun <T> sample(wights: Wights = Wights(), list: List<T>): T {
    require(list.isNotEmpty()) { "无法从空列表中采样" }
    val weightIterator = wights.seq().iterator()
    val weights = list.indices.map { weightIterator.next().coerceAtLeast(0) }
    val total = weights.sum()
    require(total > 0) { "权重总和必须大于 0" }
    var hit = Random.nextInt(total)
    for (i in list.indices) {
        hit -= weights[i]
        if (hit < 0) return list[i]
    }
    return list.last()
}

/**
 * 从给定的区间中生成一个符合正态分布的随机数
 */
fun LongRange.normal(): Long {
    require(!isEmpty()) { "区间不能为空" }
    if (start == endInclusive) return start
    val width = endInclusive.toDouble() - start.toDouble()
    val mean = start.toDouble() + width / 2.0
    // 以区间半宽作为 3σ，使区间外概率极小
    val sigma = width / 6.0
    // Box-Muller 变换生成标准正态随机数
    val u1 = Random.nextDouble().coerceAtLeast(Double.MIN_VALUE)
    val u2 = Random.nextDouble()
    val z = sqrt(-2.0 * ln(u1)) * cos(2.0 * PI * u2)
    return (mean + z * sigma).roundToLong().coerceIn(start, endInclusive)
}

/**
 * 以给定的中心和宽度生成一个符合正态分布的随机数
 */

fun random(center: Long, width: Int): Long {
    return (center - width..center + width).normal()
}