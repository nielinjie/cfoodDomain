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
}

/**
 * 扩展函数：获取当前时间戳
 */
fun currentTimeMillis(): Long = JsInterop.now().toLong()

/**
 * 扩展函数：生成随机数
 */
fun randomDouble(): Double = JsInterop.random()
