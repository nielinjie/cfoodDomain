package xyz.nietongxue.cfood.visible

import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Time
import xyz.nietongxue.cfood.domain.customer.Customer
import xyz.nietongxue.cfood.domain.deliver.DeliverTask
import xyz.nietongxue.cfood.domain.facility.Facility
import xyz.nietongxue.cfood.domain.logistic.LogisticTask
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.operation.Operation
import xyz.nietongxue.cfood.domain.operation.OperationTask
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.staff.Staff
import xyz.nietongxue.cfood.domain.station.Station
import xyz.nietongxue.cfood.domain.story.Card
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskHandle
import xyz.nietongxue.cfood.domain.world.World


@JsExport
data class Geometry(val model: String, val pose: String, val size: Int)


@JsExport
data class Biology(val red: Int, val blue: Int)

@JsExport
data class Progress(val values: Map<String, Int>)


@JsExport
data class Physics(val x: Int, val y: Int, val z: Int, val speed: Int)

@JsExport
data class Visible(
    val id: String,
    val text: String,
    val existed: Boolean = true,
    val geometry: Geometry? = null,
    val physics: Physics? = null,
    val biology: Biology? = null,
    val progress: Progress? = null
)

class VisibleService(val world: World) {


    fun getOperationById(id: String): Operation? {
        return world.orchestrateService.tasks.map { it.operation }
            .firstOrNull { it.id == id }
    }

    fun getTaskById(id: String): Task? {
        return world.orchestrateService.getTaskById(id) ?: world.logisticService.getTaskById(id)
        ?: world.deliverService.getTaskById(id)
    }

    fun text(stuff: Any?): String {
        return stuff.let {
            when (it) {
                is Object -> world.productService.getById(it.productId)?.name ?: "(unknow object)"
                is Staff -> it.name
                is Customer -> it.name
                is Facility -> it.name
                is Product -> it.name
                is Order -> it.code
                is Task -> when (it) {
                    is LogisticTask -> "Logistic Task"
                    is OperationTask -> "Operation Task"
                    is DeliverTask -> "Deliver Task"
                    else -> "Task: ${it.id}"
                }

                is Operation -> "Operation: ${it.name}"

                else -> "unknow stuff"
            }
        }
    }

    fun geometry(stuff: Any?): Geometry? {
        return when (stuff) {
            is Staff -> Geometry("circle", "_", 2)
            is Customer -> Geometry("circle", "_", 3)
            is Facility -> Geometry("rectangle", "_", 5)
            is Object -> Geometry("circle", "_", 1)
            else -> null
        }

    }

    fun physics(stuff: Any?, world: World): Physics? {
        return when (stuff) {
            is Staff, is Customer, is Facility -> stuff.location.let {
                val p = world.locationService.position(it)
                Physics(p.x, p.y, 0, 0)
            }

            is Object -> world.objectService.locations.get(stuff.id)?.let {
                val p = world.locationService.position(it)
                Physics(p.x, p.y, 0, 0)
            }

            else -> null
        }
    }

    fun biology(stuff: Any?): Biology? {
        return when (stuff) {
            is Staff -> Biology(100, 100)
            is Customer -> Biology(100, stuff.satisfy.score)
            is Facility -> Biology(100, 100)
            else -> null
        }
    }

    fun existed(stuff: Any?): Boolean {
        return when (stuff) {
            is Customer -> stuff.state.inShop
            is Staff, is Facility, is Object -> true
            else -> false
        }
    }

    fun progress(stuff: Any?): Progress? {
        return when (stuff) {
            is Station -> {
                val values = stuff.jobs.filterIsInstance<TaskHandle<*>>()
                    .mapNotNull { handle ->
                        handle.progress()?.let { progress ->
                            ((handle as? Job)?.name ?: "job") to progress
                        }
                    }
                    .toMap()
                Progress(values)
            }

            else -> null
        }
    }

    fun visible(id: String): Visible? {
        return (world.stuffService.getStuffById(id) ?: this.getTaskById(id) ?: this.getOperationById(id))?.let {
            (it as? HasId)?.let {
                Visible(
                    it.id, text(it),
                    existed(it),
                    geometry(it),
                    physics(it, world),
                    biology(it),
                    progress(it)
                )
            }
        }
    }

    fun cardVisible(card: Card): Visible {
        return Visible(
            card.id, card.description
        )
    }

    fun cardsLine(): List<VisibleInLine> {
        return world.cardsService.coming.cards.map {
            VisibleInLine(cardVisible(it.card), (it.time - world.time.tick).toInt())
        }
    }
}

@JsExport
data class VisibleInLine(val visible: Visible, val timePoint: Int)