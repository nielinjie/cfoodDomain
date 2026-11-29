package xyz.nietongxue.cfood.domain.orchestrate

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.logging.getLogger
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.operation.Consume
import xyz.nietongxue.cfood.domain.operation.Operation
import xyz.nietongxue.cfood.domain.operation.OperationTask
import xyz.nietongxue.cfood.domain.order.Order
import xyz.nietongxue.cfood.domain.order.OrderListener
import xyz.nietongxue.cfood.domain.order.OrderService
import xyz.nietongxue.cfood.domain.plan.Plan
import xyz.nietongxue.cfood.domain.plan.PlanExecution
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.routing.RoutingService
import xyz.nietongxue.cfood.domain.task.Task
import xyz.nietongxue.cfood.domain.task.TaskManager
import xyz.nietongxue.cfood.domain.task.TaskState


/**
 * 处理中的操作状态
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class ProcessingOperation(val acceptId: Id)

/**
 * 编排服务 - 负责订单到任务的转换和调度
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class OrchestrateService(
    val productService: ProductService,
    val routingService: RoutingService,
    val bomService: BOMService,
    val orderService: OrderService
) : TaskManager, OrderListener {
    
    private val logger = getLogger<OrchestrateService>()

    init {
        orderService.listener = this
    }

    var plan: Plan? = null
    var execution: PlanExecution? = null
    val tasks = mutableListOf<OperationTask>()
    val states = mutableMapOf<Id, TaskState>()

    @kotlin.js.JsName("createPlan")
    fun plan(): Plan {
        logger.info("plan() called - creating plan")
        val waitingOrders = orderService.getWaiting()
        logger.info("waiting orders count: ${waitingOrders.size}")
        
        val order = waitingOrders.firstOrNull() ?: error("no order")
        logger.info("processing order: ${order.id}, lines count: ${order.lines.size}")
        
        return order.lines.flatMap { line ->
            logger.info("processing order line - productCode: ${line.productCode}, quantity: ${line.quantity}")
            val product = productService.getByCode(line.productCode)
            if (product == null) {
                logger.error("Product not found for code: ${line.productCode}")
                throw Error("Product not found: ${line.productCode}")
            }
            logger.info("product found - id: ${product.id}, name: ${product.name}")
            
            val routing = routingService.getByProductId(product.id)
            if (routing == null) {
                logger.error("Routing not found for product: ${product.id}")
                throw Error("Routing not found for product: ${product.id}")
            }
            logger.info("routing found - lines count: ${routing.lines.size}")
            
            val bom = bomService.getByProductId(product.id)
            val consume = bomService.getComponents(product.id)
            logger.info("bom components count: ${consume.size}")
            
            routing.lines.flatMap { routingLine ->
                logger.info("processing routing line - operation: ${routingLine.operation.name}")
                routingLine.operation.let { routingOperation ->
                    listOf(
                        Operation(
                            code = routingOperation.code,
                            name = routingOperation.name,
                            time = routingOperation.time,
                            product = productService.getById(product.id)!!,
                            consume = consume.map { component ->
                                Consume(component.componentId, component.quantity)
                            },
                            orderId = order.id
                        )
                    )
                }
            }
        }.let { operations ->
            logger.info("total operations created: ${operations.size}")
            Plan(operations)
        }
    }

    fun tasksFromExecution(): List<OperationTask> {
        return execution!!.operations.map { operation ->
            OperationTask(
                id = v7(),
                operation = operation
            )
        }
    }

    override fun dispatch(acceptId: String): Task? {
        logger.info("dispatch called - acceptId: $acceptId, tasks count: ${tasks.size}")
        
        val waitingTasks = tasks.filter { task ->
            states[task.id] == TaskState.Waiting
        }
        
        logger.info("waiting tasks count: ${waitingTasks.size}")
        waitingTasks.forEach { task ->
            logger.info("waiting task - id: ${task.id}, operation: ${(task as? OperationTask)?.operation?.name}")
        }
        
        val task = waitingTasks.firstOrNull()
        
        if (task != null) {
            // 标记为已分配（但不设置为 Finished）
            // 注意：这里不改变状态，让 Stove 自己管理任务状态
            logger.info("dispatching task to $acceptId - task id: ${task.id}")
        } else {
            logger.info("no waiting tasks available")
        }
        
        return task
    }

    override fun finish(task: Task) {
        require(task is OperationTask)
        states[task.id] = TaskState.Finished
    }

    override fun orderChangeEvent(order: Order) {
        logger.info("order changed - order id: ${order.id}, lines: ${order.lines.size}")
        
        // 生成计划
        try {
            plan = plan()
            logger.info("plan created - operations count: ${plan?.operations?.size ?: 0}")
        } catch (e: Exception) {
            logger.error("Failed to create plan: ${e.message}")
            throw e
        }
        
        // 创建执行
        try {
            execution = PlanExecution(plan!!)
            logger.info("execution created")
        } catch (e: Exception) {
            logger.error("Failed to create execution: ${e.message}")
            throw e
        }
        
        // 从执行中生成任务
        try {
            val newTasks = tasksFromExecution()
            logger.info("tasks from execution - count: ${newTasks.size}")
            newTasks.forEach { task ->
                logger.info("task created - id: ${task.id}, operation: ${task.operation.name}")
            }
            
            tasks.addAll(newTasks)
            states.putAll(newTasks.map { it.id to TaskState.Waiting })
            
            logger.info("total tasks in service: ${tasks.size}")
        } catch (e: Exception) {
            logger.error("Failed to create tasks: ${e.message}")
            throw e
        }
    }
}
