package xyz.nietongxue.cfood.visible

import org.springframework.context.event.EventListener
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Flux
import reactor.core.publisher.Sinks
import xyz.nietongxue.cfood.UniverseConfig
import xyz.nietongxue.cfood.domain.*
import java.time.LocalDateTime

@RestController
class VisibleController(
    val snapshotService: SnapshotService, val world: World,
    val universeConfig: UniverseConfig
) {


    val snapshotSink = Sinks.many().multicast().onBackpressureBuffer<SnapShot>(1024, false)
    val eventsSink = Sinks.many().multicast().onBackpressureBuffer<RichEvent.RichEventMessage>(1024, false)

    init {
        Thread {
            while (true) {
                broadcast()
                runCatching { Thread.sleep(universeConfig.broadcastStep.toLong()) }
            }
        }.start()
    }

    @EventListener
    fun events(event: RichEvent.RichEventMessage) {
        eventsSink.tryEmitNext(event)
    }

    @GetMapping("/world/snapshot")
    fun snapshot(): SnapShot {
        return snapshotService.snapshot(Rectangle(Position.zero, Size(400, 300)))
    }


    @PostMapping("/order")
    fun order() {
        with(world) {
            val order = Order(
                code = "TOMATO_EGG_ORDER", lines = listOf(
                    OrderLine(productCode = "TOMATO_EGG", quantity = 3)
                ), requiredTime = LocalDateTime.now().plusHours(12), state = OrderState.Waiting
            )
            orderService.accept(order)
        }
    }

    @GetMapping("/world/snapshot/stream", produces = ["text/event-stream"])
    fun snapshotStream(): Flux<SnapShot> {
        return snapshotSink.asFlux().onBackpressureLatest()
    }

    @GetMapping("/events/stream", produces = ["text/event-stream"])
    fun eventStreamWithId(): Flux<RichEvent.RichEventMessage> {
        return eventsSink.asFlux().onBackpressureLatest()
    }

    private fun broadcast() {
        val snapshot = snapshotService.snapshot(Rectangle(Position.zero, Size(400, 300)))
        snapshotSink.tryEmitNext(snapshot)
    }
}
