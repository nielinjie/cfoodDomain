package xyz.nietongxue.cfood.visible

import xyz.nietongxue.cfood.domain.base.HasId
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
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.world.World

@JsExport
data class Visible(val id: String, val text: String)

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
                is Customer -> "Customer: ${it.id}"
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

    fun visible(id: String): Visible? {
        return (world.stuffService.getStuffById(id) ?: this.getTaskById(id) ?: this.getOperationById(id))?.let {
            (it as? HasId)?.let {
                Visible(
                    it.id, text(it)
                )
            }
        }
    }
}