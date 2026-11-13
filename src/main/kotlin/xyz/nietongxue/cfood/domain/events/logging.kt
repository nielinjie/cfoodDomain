package xyz.nietongxue.cfood.domain.events

import com.fasterxml.jackson.databind.JsonNode
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import xyz.nietongxue.common.base.LogLevel
import xyz.nietongxue.common.base.Record
import xyz.nietongxue.common.json.asJson
import xyz.nietongxue.common.json.ja
import xyz.nietongxue.common.json.jo

object ActionLogging : Logging() {
    override val logger = LoggerFactory.getLogger(this::class.java)!!
}

abstract class Logging {
    val records = mutableListOf<Record<JsonNode>>()
    abstract val logger: Logger
    var listener: ((JsonNode) -> Unit)? = null
    fun trace(msg: String) {
        records.add(Record(msg.asJson(), level = LogLevel.TRACE))
        logger.trace(msg)
    }

    fun event(message: String) {
        val json = message.asJson()
        records.add(Record(json, level = LogLevel.INFO))
        listener?.invoke(json)
        logger.info(message)
    }

    fun event(actor: String, message: String, obj: List<String>) {
        val json = jo(
            "actor" to actor.asJson(),
            "message" to message.asJson(),
            "obj" to ja(*obj.map { it.asJson() }.toTypedArray())
        )
        records.add(Record(json, level = LogLevel.INFO))
        listener?.invoke(json)
        logger.info(json.toString())
    }
}