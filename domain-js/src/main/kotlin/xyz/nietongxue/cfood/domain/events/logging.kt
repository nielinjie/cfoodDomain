package xyz.nietongxue.cfood.domain.events

import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.logging.LogLevel

/**
 * 日志记录
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class LogRecord(
    val message: String,
    val level: LogLevel = LogLevel.INFO,
    val timestamp: Double = JsInterop.now()
)

/**
 * Action 日志记录器 - 单例
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
object ActionLogging {
    private val records = mutableListOf<LogRecord>()
    private var listener: ((LogRecord) -> Unit)? = null
    
    /**
     * 获取所有日志记录（返回 JavaScript 数组）
     */
    fun getRecords(): Array<LogRecord> {
        return records.toTypedArray()
    }
    
    /**
     * 设置监听器
     */
    fun setListener(listener: (LogRecord) -> Unit) {
        this.listener = listener
    }
    
    /**
     * 清除所有记录
     */
    fun clear() {
        records.clear()
    }
    
    /**
     * TRACE 级别日志
     */
    fun trace(msg: String) {
        val record = LogRecord(message = msg, level = LogLevel.TRACE)
        records.add(record)
        listener?.invoke(record)
        console.log("[TRACE] $msg")
    }
    
    /**
     * INFO 级别事件
     */
    fun event(message: String) {
        val record = LogRecord(message = message, level = LogLevel.INFO)
        records.add(record)
        listener?.invoke(record)
        console.info("[EVENT] $message")
    }
    
    /**
     * 带上下文的事件日志
     */
    @kotlin.js.JsName("eventWithContext")
    fun event(actor: String, message: String, obj: List<String>) {
        val json = "{ \"actor\": \"$actor\", \"message\": \"$message\", \"obj\": [${obj.joinToString(",") { "\"$it\"" }}] }"
        val record = LogRecord(message = json, level = LogLevel.INFO)
        records.add(record)
        listener?.invoke(record)
        console.info("[EVENT] $json")
    }

    @kotlin.js.JsName("traceWithContext")
    fun trace(actor: String, message: String, obj: List<String>) {
        val json = "{ \"actor\": \"$actor\", \"message\": \"$message\", \"obj\": [${obj.joinToString(",") { "\"$it\"" }}] }"
        val record = LogRecord(message = json, level = LogLevel.TRACE)
        records.add(record)
        listener?.invoke(record)
        console.info("[TRACE] $json")
    }


    
    /**
     * WARN 级别日志
     */
    fun warn(msg: String) {
        val record = LogRecord(message = msg, level = LogLevel.WARN)
        records.add(record)
        listener?.invoke(record)
        console.warn("[WARN] $msg")
    }
    
    /**
     * ERROR 级别日志
     */
    fun error(msg: String) {
        val record = LogRecord(message = msg, level = LogLevel.ERROR)
        records.add(record)
        listener?.invoke(record)
        console.error("[ERROR] $msg")
    }

}
