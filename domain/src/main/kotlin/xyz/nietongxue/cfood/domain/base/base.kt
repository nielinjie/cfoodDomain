package xyz.nietongxue.cfood.domain.base

/**
 * 基础接口 - 具有 ID 的实体
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasId {
    val id: Id
}

/**
 * 基础接口 - 具有名称的实体
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasName {
    val name: String
}

/**
 * ID 类型别名 - 使用字符串作为 ID
 */
typealias Id = String

/**
 * 名称类型别名 - 使用字符串作为名称
 */
typealias Name = String

/**
 * 生成 UUID v7 风格的 ID
 * 在 JS 环境中使用时间戳 + 随机数的简化实现
 */
fun v7(): Id {
    val timestamp = JsInterop.now()
    val random = JsInterop.random().toString().substring(2, 10)
    return "${timestamp.toLong().toString(16)}-${random}"
}

/**
 * 简单的 Stuff 类型 - 用于标签/属性映射
 */
typealias Stuff = Map<String, Any>

/**
 * 创建空的 Stuff
 */
fun stuff(): Stuff = emptyMap()

/**
 * 版本类
 */
data class Version(val version: Int)
data object NotMe


/**
 * Either 类型 - 替代 Arrow 的 Either
 */
sealed class Either<L, R> {
    data class Left<L,R>(val value: L) : Either<L, R>()
    data class Right<L,R>(val value: R) : Either<L, R>()


    fun isLeft(): Boolean = this is Left
    fun isRight(): Boolean = this is Right

    fun getLeft(): L? = if (this is Left) value else null
    fun getRight(): R? = if (this is Right) value else null
}