package xyz.nietongxue.cfood.domain.base

/**
 * JavaScript 互操作工具类
 * 封装所有 js() 调用，提供类型安全的 API
 */
object JsInterop {
    
    /**
     * 获取当前时间戳（毫秒）
     */
    fun now(): Double {
        return js("Date.now()") as Double
    }
    
    /**
     * 创建 Date 对象
     */
    fun createDate(): dynamic {
        return js("new Date()")
    }
    
    /**
     * 生成随机数 (0-1)
     */
    fun random(): Double {
        return js("Math.random()") as Double
    }
    
    /**
     * 解析 JSON 字符串
     */
    fun parseJson(json: String): dynamic {
        return js("JSON.parse")(json)
    }
    
    /**
     * 序列化为 JSON 字符串
     */
    fun stringify(value: dynamic): String {
        return js("JSON.stringify")(value) as String
    }
    
    /**
     * 创建空对象
     */
    fun createObject(): dynamic {
        return js("({})")
    }
    
    /**
     * 获取对象的键列表
     */
    fun getObjectKeys(obj: dynamic): Array<String> {
        return js("Object.keys")(obj).unsafeCast<Array<String>>()
    }

    /**
     * 判断值是否为 null 或 undefined（JavaScript 运行时语义）
     * 注意：Kotlin 非空类型在 JS 运行时仍可能承载 undefined，
     * 因此不能用 `x == null`（会被编译期判定为恒假）
     */
    fun isNullOrUndefined(value: Any?): Boolean {
        return js("{ return value == null; }") as Boolean
    }
}

/**
 * Web Streams API 的 ReadableStream
 * 浏览器与 Node 18+ 均作为全局对象提供，无需额外依赖
 */
external class ReadableStream<T>(source: dynamic) {
    fun cancel(reason: dynamic = definedExternally): dynamic
}

/**
 * Web Streams API 的流控制器，用于向流中写入数据
 */
external interface ReadableStreamDefaultController<T> {
    fun enqueue(chunk: T)

    fun close()

    fun error(e: dynamic)
}

/**
 * 扩展函数：获取当前时间戳
 */
fun currentTimeMillis(): Long = JsInterop.now().toLong()

/**
 * 扩展函数：生成随机数
 */
fun randomDouble(): Double = JsInterop.random()
