package xyz.nietongxue.cfood.domain.world

import kotlinx.serialization.Serializable

/**
 * 具有尺寸
 */
@JsExport
interface HasSize {
    val size: Size
}


/**
 * 尺寸数据类
 */
@JsExport
@Serializable
data class Size(
    val width: Int,
    val height: Int
) {
    companion object {
        val zero: Size = Size(0, 0)
    }
}


