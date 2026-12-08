package xyz.nietongxue.cfood.domain.orchestrate

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.operation.Consume
import xyz.nietongxue.cfood.domain.operation.Operation
import xyz.nietongxue.cfood.domain.operation.OperationTask
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.plan.Plan
import xyz.nietongxue.cfood.domain.plan.PlanExecution
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState


/**
 * 处理中的操作状态
 */

data class ProcessingOperation(val acceptId: Id)

/**
 * 编排服务 - 负责订单到任务的转换和调度
 */

class OrchestrateService(
    val productService: ProductService,
    val routingService: RoutingService,
    val bomService: BOMService,
    val orderService: OrderService
) : TaskManager<OperationTask> {

    private val logger = getLogger<OrchestrateService>()


    var plan: Plan? = null
    var execution: PlanExecution? = null
    val tasks = mutableListOf<OperationTask>()
    val states = mutableMapOf<Id, TaskState>()

    fun getTaskById(id: Id): OperationTask? = tasks.find { it.id == id }

    /**
     * 为最早的一个未计划订单生成计划。
     */
    fun plan(): Plan {
        //TODO if no waiting. not update
        val order = orderService.getUnPlaned().firstOrNull() ?: error("no unplanned order")
        orderService.planned(order)

        val operations = order.lines.flatMap { orderLine ->
            val product = productService.getByCode(orderLine.productCode)
                ?: error("Product not found: ${orderLine.productCode}")
            val routing = routingService.getByProductId(product.id)
                ?: error("Routing not found for product: ${product.id}")
            val consume = bomService.getComponents(product.id)
                .map { Consume(it.componentId, it.quantity) }

            routing.lines.map { routingLine ->
                val operation = routingLine.operation
                Operation(
                    code = operation.code,
                    name = operation.name,
                    time = operation.time,
                    product = product,
                    consume = consume,
                    orderId = order.id
                )
            }
        }

        logger.info("order ${order.id} planned, operations: ${operations.size}")
        return Plan(operations)
    }

    fun tasksFromExecution(): List<OperationTask> {
        val current = execution ?: error("no execution, call updatePlan first")
        return current.operations.map { OperationTask(id = v7(), operation = it) }
    }

    override fun dispatch(acceptId: String): OperationTask? {
        // 不改变状态，让 Stove 自己管理任务状态
        val task = tasks.firstOrNull { states[it.id] == TaskState.Waiting }
        logger.info("dispatch to $acceptId - task: ${task?.id ?: "none"}, total tasks: ${tasks.size}")
        return task
    }

    override fun finish(task: OperationTask) {
        states[task.id] = TaskState.Finished
    }

    /**
     * 重新生成计划、执行与任务。
     */
    fun updatePlan() {
        val newPlan = plan()
        plan = newPlan
        execution = PlanExecution(newPlan)

        val newTasks = tasksFromExecution()
        tasks += newTasks
        states += newTasks.associate { it.id to TaskState.Waiting }

        logger.info("plan updated - new tasks: ${newTasks.size}, total tasks: ${tasks.size}")
    }
}
