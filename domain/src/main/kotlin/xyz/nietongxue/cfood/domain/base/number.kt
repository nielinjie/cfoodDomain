package xyz.nietongxue.cfood.domain.base

import kotlin.math.max
import kotlin.math.min

/**
 * 分数
 */
data class Fraction(val numerator: Int, val denominator: Int) {

    fun percent(): Int = numerator * 100 / denominator
    fun toDouble(): Double = numerator / denominator.toDouble()
    operator fun times(other: Int) = Fraction(numerator * other, denominator)


    companion object {
        fun fromNumber(value: Number): Fraction {
            return Fraction((value.toDouble().let {
//                require(it < 1.1) // 只能是小于等于 1，但 float/double精度问题。
                it
            } * 100).toInt(), 100)
        }

        fun fromPercent(percent: Number): Fraction {
            return Fraction.fromNumber(percent.toDouble() / 100)
        }

        fun fromTowNumber(numerator: Number, denominator: Number): Fraction {
            return fromNumber(numerator.toDouble() / denominator.toDouble())
        }
    }
}

/**
 * 计算百分比
 */

fun percent(numerator: Number, denominator: Number = 1, clamp: Boolean = false): Int {
    return Fraction.fromTowNumber(numerator, denominator).percent().let {
        if (clamp) {
            min(max(it, 0), 100)
        } else {
            it
        }
    }
}

