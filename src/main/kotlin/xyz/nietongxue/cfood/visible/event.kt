package xyz.nietongxue.cfood.visible

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ArrayNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.springframework.stereotype.Service


@Service
class RichEvent(
    val visibleService: VisibleService,
) {


    data class RichEventMessage(val actor: Visible? = null, val message: String, val obj: List<Visible> = emptyList())

    fun richEvent(event: JsonNode): RichEventMessage {
        return when (event) {
            is ObjectNode -> {
                val actorId = event.get("actor")?.asText()
                val message = event.get("message")?.asText()
                val objIds: List<String> = (event.get("obj") as? ArrayNode ?: emptyList()).map { it.asText() }
                RichEventMessage(
                    actor = actorId?.let { visibleService.getVisible(it) },
                    message = message ?: "",
                    obj = objIds.mapNotNull { visibleService.getVisible(it) }
                )
            }

            else -> {
                RichEventMessage(message = event.asText())
            }
        }
    }
}

