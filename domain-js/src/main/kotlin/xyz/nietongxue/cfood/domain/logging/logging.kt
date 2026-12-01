package xyz.nietongxue.cfood.domain.logging

import xyz.nietongxue.cfood.domain.base.JsInterop

/**
 * 简单的日志级别
 */
@JsExport
enum class LogLevel {
    TRACE, DEBUG, INFO, WARN, ERROR
}

/**
 * 简单的日志记录
 */
data class LogRecord(
    val level: LogLevel,
    val message: String,
    val timestamp: Double = JsInterop.now(),
    val logger: String
)

/**
 * 简单的控制台日志实现
 * 替代 SLF4J
 */
class Logger(private val name: String) {


    fun trace(message: String) {
        log(LogLevel.TRACE, message)
    }
    fun debug(message: String) {
        log(LogLevel.DEBUG, message)
    }
    
    fun info(message: String) {
        log(LogLevel.INFO, message)
    }
    
    fun warn(message: String) {
        log(LogLevel.WARN, message)
    }
    
    fun error(message: String) {
        log(LogLevel.ERROR, message)
    }
    
    fun error(message: String, throwable: Throwable?) {
        log(LogLevel.ERROR, "$message ${throwable?.message}")
    }
    
    private fun log(level: LogLevel, message: String) {
        val record = LogRecord(level = level, message = message, logger = name)
        when (level) {
            LogLevel.TRACE -> console.log("[TRACE] [$name] $message")
            LogLevel.DEBUG -> console.log("[DEBUG] [$name] $message")
            LogLevel.INFO -> console.info("[INFO] [$name] $message")
            LogLevel.WARN -> console.warn("[WARN] [$name] $message")
            LogLevel.ERROR -> console.error("[ERROR] [$name] $message")
        }
    }
}

/**
 * 获取 Logger 实例
 */
fun getLogger(clazz: dynamic): Logger {
    val name = clazz.name ?: "unknown"
    return Logger(name)
}

/**
 * 扩展函数：为 KClass 获取 Logger
 */
inline fun <reified T> getLogger(): Logger {
    return Logger(T::class.simpleName ?: "unknown")
}
