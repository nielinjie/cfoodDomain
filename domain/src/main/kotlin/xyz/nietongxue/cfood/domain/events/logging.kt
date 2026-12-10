package xyz.nietongxue.cfood.domain.events

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.base.ReadableStreamDefaultController


@JsExport
enum class LogLevel {
    MUTTER,
    TRACE,
    EVENTS,
    WORLD,
    STORY,
}

/**
 * 日志记录
 */
@JsExport
data class LogRecord(
    val message: String,
    val level: LogLevel = LogLevel.EVENTS,
    val timestamp: Double = JsInterop.now()
)

@Serializable
data class LogMessage(val actorId: String, val message: String, val objIds: List<String>)

/**
 * Action 日志记录器 - 单例
 */
@JsExport
object ActionLogging {
    private val records = mutableListOf<LogRecord>()
    private var listener: ((LogRecord) -> Unit)? = null

    /** 所有活跃的日志流控制器，用于把新记录实时推送给 Web Streams 订阅者 */
    private val streamControllers = mutableListOf<ReadableStreamDefaultController<LogRecord>>()

    /**
     * 获取所有日志记录（返回 JavaScript 数组）
     */
    fun getRecords(): Array<LogRecord> {
        return records.toTypedArray()
    }


    /**
     * 返回一个标准Web Streams API的ReadableStream
     * 订阅时先补发已有的历史记录，之后实时推送新产生的记录
     */
    fun getRecordsStream(): ReadableStream<LogRecord> {
        var controller: ReadableStreamDefaultController<LogRecord>? = null
        val source = JsInterop.createObject()
        source.start = { c: ReadableStreamDefaultController<LogRecord> ->
            controller = c
            streamControllers.add(c)
            // 补发历史记录
            records.forEach { c.enqueue(it) }
        }
        source.cancel = {
            controller?.let { streamControllers.remove(it) }
        }
        return ReadableStream(source)
    }

    /**
     * 分发记录：通知监听器，并推送给所有活跃的日志流
     */
    private fun notify(record: LogRecord) {
        listener?.invoke(record)
        streamControllers.toList().forEach { controller ->
            try {
                controller.enqueue(record)
            } catch (e: Throwable) {
                // 流已被取消或关闭，移除失效的控制器
                streamControllers.remove(controller)
            }
        }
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
        notify(record)
        console.log("[TRACE] $msg")
    }

    /**
     * INFO 级别事件
     */
    fun event(message: String) {
        val record = LogRecord(message = message, level = LogLevel.EVENTS)
        records.add(record)
        notify(record)
        console.info("[EVENT] $message")
    }


    fun story(actorId: String, message: String, objIds: List<String>) {
        val json = LogMessage(actorId, message, objIds).let { Json.encodeToString(it) }
        val record = LogRecord(message = json, level = LogLevel.STORY)
        records.add(record)
        notify(record)
        console.info("[STORY] $json")
    }

    fun world(actor: String, message: String, obj: List<String>) {
        val json = LogMessage(actor, message, obj).let { Json.encodeToString(it) }
        val record = LogRecord(message = json, level = LogLevel.WORLD)
        records.add(record)
        notify(record)
        console.info("[WORLD] $json")
    }


    /**
     * 带上下文的事件日志
     */
    @kotlin.js.JsName("eventWithContext")
    fun event(actor: String, message: String, obj: List<String>) {
        val json = LogMessage(actor, message, obj).let { Json.encodeToString(it) }
        val record = LogRecord(message = json, level = LogLevel.EVENTS)
        records.add(record)
        notify(record)
        console.info("[EVENT] $json")
    }

    @kotlin.js.JsName("traceWithContext")
    fun trace(actor: String, message: String, obj: List<String>) {
        val json = LogMessage(actor, message, obj).let { Json.encodeToString(it) }
        val record = LogRecord(message = json, level = LogLevel.TRACE)
        records.add(record)
        notify(record)
        console.info("[TRACE] $json")
    }


    fun mutter(msg: String) {
        val record = LogRecord(message = msg, level = LogLevel.MUTTER)
        records.add(record)
        notify(record)
        console.log("[MUTTER] $msg")
    }

    @JsName("muteWithContext")
    fun mutter(actor: String, message: String, obj: List<String>) {
        val json = LogMessage(actor, message, obj).let { Json.encodeToString(it) }
        val record = LogRecord(message = json, level = LogLevel.MUTTER)
        records.add(record)
        notify(record)
        console.log("[MUTTER] $json")
    }
}
