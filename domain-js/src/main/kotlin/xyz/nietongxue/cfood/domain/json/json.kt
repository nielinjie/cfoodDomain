package xyz.nietongxue.cfood.domain.json

import xyz.nietongxue.cfood.domain.base.JsInterop

import kotlin.js.Json

/**
 * JSON 工具类 - 使用 Kotlin/JS 原生 JSON API
 */
object JsonUtils {
    
    /**
     * 将对象序列化为 JSON 字符串
     */
    fun toJson(value: Any?): String {
        return JsInterop.stringify(jsify(value))
    }
    
    /**
     * 将 JSON 字符串反序列化为动态对象
     */
    fun parseJson(json: String): dynamic {
        return JsInterop.parseJson(json)
    }
    
    /**
     * 从 JSON 字符串读取数据（返回 dynamic）
     */
    fun fromJson(json: String): dynamic {
        return JsInterop.parseJson(json)
    }
    
    /**
     * 从 JSON 数组读取列表
     */
    @Suppress("UNCHECKED_CAST")
    fun <T> fromJsonArray(json: String): List<T> {
        val parsed: Array<dynamic> = JSON.parse(json)
        return parsed.map { it as T }
    }
    
    /**
     * 将 Kotlin 对象转换为 JS 对象
     */
    private fun jsify(value: Any?): dynamic {
        return when (value) {
            null -> null
            is String -> value
            is Number -> value
            is Boolean -> value
            is Map<*, *> -> {
                val obj = JsInterop.createObject()
                value.forEach { (key, v) ->
                    obj[key.toString()] = jsify(v)
                }
                obj
            }
            is List<*> -> {
                value.map { jsify(it) }.toTypedArray()
            }
            else -> {
                // 对于 data class，尝试转换为 Map
                val obj = JsInterop.createObject()
                val keys = getKeys(value)
                keys.forEach { key ->
                    obj[key] = jsify(getProperty(value, key))
                }
                obj
            }
        }
    }
    
    /**
     * 将 JS 对象转换为 Kotlin 类型对象
     */
    @PublishedApi
    internal inline fun <reified T> jsonToTyped(json: dynamic): T {
        // 这是一个简化的实现
        // 实际项目中可能需要使用 kotlinx.serialization 或其他库
        @Suppress("UNCHECKED_CAST")
        return json as T
    }
    
    /**
     * 获取对象的属性名列表
     */
    private fun getKeys(obj: Any?): Array<String> {
        return JsInterop.getObjectKeys(obj)
    }
    
    /**
     * 获取对象的属性值
     */
    private fun getProperty(obj: Any?, key: String): Any? {
        return asDynamic(obj)[key]
    }
    
    /**
     * 转换为动态类型
     */
    private fun asDynamic(obj: Any?): dynamic {
        return obj.unsafeCast<dynamic>()
    }
}

/**
 * 扩展函数：将任意对象转为 JSON 字符串
 */
fun Any?.toJson(): String = JsonUtils.toJson(this)

/**
 * 扩展函数：从 JSON 字符串解析
 */
fun String.fromJson(): dynamic = JsonUtils.fromJson(this)

/**
 * 扩展函数：从 JSON 字符串解析为列表
 */
@Suppress("UNCHECKED_CAST")
fun <T> String.fromJsonArray(): List<T> = JsonUtils.fromJsonArray(this)
