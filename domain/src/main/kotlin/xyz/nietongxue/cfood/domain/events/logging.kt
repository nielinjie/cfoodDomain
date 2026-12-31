package xyz.nietongxue.cfood.domain.events

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import xyz.nietongxue.cfood.domain.base.JsInterop
import xyz.nietongxue.cfood.domain.base.ReadableStream
import xyz.nietongxue.cfood.domain.base.ReadableStreamDefaultController
import xyz.nietongxue.cfood.domain.world.world


@JsExport
enum class LogLevel {
    MUTTER,
    TRACE,
    EVENTS,
    SHOP,
    STORY,
}

/**
 * 日志记录
 */
@JsExport
data class LogRecord(
    val message: String,
    val level: LogLevel = LogLevel.EVENTS,
    val timestamp: Double = JsInterop.now().toDouble(),
    val time: Double
)

@Serializable
data class LogMessage(
    val actorId: String,
    val message: String,
    val objIds: List<String>,
    val data: Map<String, JsonElement> = emptyMap()
)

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
        log(LogLevel.TRACE, msg)
    }

    @JsName("traceWithContext")
    fun trace(actor: String, message: String, obj: List<String>) {
        log(LogLevel.TRACE, LogMessage(actor, message, obj))
    }

    @JsExport.Ignore
    fun trace(msg: LogMessage) {
        log(LogLevel.TRACE, msg)
    }

    /**
     * INFO 级别事件
     */
    fun event(message: String) {
        log(LogLevel.EVENTS, message)
    }

    @JsName("eventWithContext")
    fun event(actor: String, message: String, obj: List<String>) {
        log(LogLevel.EVENTS, LogMessage(actor, message, obj))
    }

    @JsExport.Ignore
    fun event(msg: LogMessage) {
        log(LogLevel.EVENTS, msg)
    }

    fun mutter(msg: String) {
        log(LogLevel.MUTTER, msg)
    }

    @JsName("mutterWithContext")
    fun mutter(actor: String, message: String, obj: List<String>) {
        log(LogLevel.MUTTER, LogMessage(actor, message, obj))
    }

    @JsExport.Ignore
    fun mutter(msg: LogMessage) {
        log(LogLevel.MUTTER, msg)
    }

    fun shop(message: String) {
        log(LogLevel.SHOP, message)
    }

    @JsName("shopWithContext")
    fun shop(actor: String, message: String, obj: List<String>) {
        log(LogLevel.SHOP, LogMessage(actor, message, obj))
    }

    @JsExport.Ignore
    fun shop(msg: LogMessage) {
        log(LogLevel.SHOP, msg)
    }

    fun story(message: String) {
        log(LogLevel.STORY, message)
    }

    @JsName("storyWithContext")
    fun story(actorId: String, message: String, objIds: List<String>) {
        log(LogLevel.STORY, LogMessage(actorId, message, objIds))
    }

    @JsExport.Ignore
    fun story(msg: LogMessage) {
        log(LogLevel.STORY, msg)
    }

    private fun log(level: LogLevel, msg: LogMessage) {
        log(level, Json.encodeToString(msg))
    }

    private fun log(level: LogLevel, msg: String) {
        val record = LogRecord(message = msg, level = level, time = world!!.time.tick.toDouble())
        records.add(record)
        notify(record)
        console.log("[${level.name}] $msg")
    }
}
