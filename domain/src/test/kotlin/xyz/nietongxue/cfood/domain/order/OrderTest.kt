package xyz.nietongxue.cfood.domain.order

import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.LocalDateTime
import xyz.nietongxue.cfood.domain.base.v7
import xyz.nietongxue.cfood.domain.materials.BOMService
import xyz.nietongxue.cfood.domain.obj.Object
import xyz.nietongxue.cfood.domain.product.Product
import xyz.nietongxue.cfood.domain.product.ProductService
import xyz.nietongxue.cfood.domain.product.ProductType
import xyz.nietongxue.cfood.domain.routing.RoutingService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * 订单状态机测试类
 *
 * accept 的返回值为 Triple：
 * 1. 新状态（Processing / Finished）
 * 2. 本次分配的对象 [ObjectAssigned] 列表
 * 3. 未被使用的对象列表
 */
class OrderTest {

    /**
     * 创建测试用的 ProductService
     */
    private fun createProductService(): ProductService {
        val productService = ProductService()

        // 创建产品A和B - ID和code都设置为相同的值以便测试
        val productA = Product(
            id = "A",
            name = "Product A",
            code = "A",
            type = ProductType.FINISHED,
            unit = "个"
        )
        val productB = Product(
            id = "B",
            name = "Product B",
            code = "B",
            type = ProductType.FINISHED,
            unit = "个"
        )

        productService.save(productA)
        productService.save(productB)

        return productService
    }

    /**
     * 创建测试对象
     */
    private fun createObject(productId: Id): Object {
        return Object(id = v7(), productId = productId)
    }

    /**
     * 获取订单的初始状态（createOrder 初始化的 PrePlan 状态，对象列表为空；
     * 这里转换为等价的 Processing 以便直接调用 accept）
     */
    private fun initialState(order: Order): OrderState.Processing {
        return OrderState.Processing(order.state!!.objectsByLines, order)
    }

    /**
     * 测试1：接受属于订单行的对象 - 应该被分配并返回 ObjectAssigned
     */
    @Test
    fun testAcceptObjectBelongingToOrderLine() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建订单行：需要3个产品A
        val orderLine = OrderLine(productCode = "A", quantity = 3)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        // 初始状态为Processing，已有1个产品A
        val existingObjects = mapOf(orderLine.id to listOf(createObject("A")))
        val processingState = OrderState.Processing(existingObjects, order)

        // 接受一个新的产品A对象
        val newObject = createObject("A")
        val (newState, assigned, remain) = processingState.accept(listOf(newObject), productService)

        println("测试1 - 接受属于订单行的对象:")
        println("  订单行ID: ${orderLine.id}")
        println("  已存在对象数: ${existingObjects[orderLine.id]?.size}")
        println("  新接受对象: A")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertTrue(remain.isEmpty(), "不应该有剩余对象")
        assertEquals(1, assigned.size, "应该产生1条分配记录")
        assertEquals(ObjectAssigned(newObject.id, order.id, orderLine.id), assigned[0], "分配记录内容应正确")
        assertTrue(newState is OrderState.Processing, "状态应该仍然是Processing")

        val newStateProcessing = newState as OrderState.Processing
        assertEquals(2, newStateProcessing.objectsByLines[orderLine.id]?.size, "产品A的对象数量应该是2")
    }

    /**
     * 测试2：接受不属于任何订单行的对象 - 应该返回剩余列表，且不产生分配记录
     */
    @Test
    fun testAcceptObjectNotInOrderLines() {
        val productService = createProductService()
        val orderService = createOrderService(productService)


        // 创建订单行：只需要产品A
        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        val processingState = OrderState.Processing(emptyMap(), order)

        // 接受一个产品B对象（不在订单行中）
        val newObject = createObject("B")
        val (newState, assigned, remain) = processingState.accept(listOf(newObject), productService)

        println("\n测试2 - 接受不属于订单行的对象:")
        println("  订单行产品: A")
        println("  接受对象: B")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertEquals(1, remain.size, "应该有1个剩余对象")
        assertEquals(newObject, remain[0], "剩余对象应该是接受的产品B")
        assertTrue(assigned.isEmpty(), "不匹配订单行时不应产生分配记录")
        assertTrue(newState is OrderState.Processing, "状态应该仍然是Processing")
    }

    /**
     * 测试3：接受满足订单需求的对象 - 当次即返回 Finished
     */
    @Test
    fun testAcceptObjectCompletesOrder() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建订单行：只需要1个产品A
        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        // 接受所需的产品A对象
        val newObject = createObject("A")
        val (newState, assigned, remain) = initialState(order).accept(listOf(newObject), productService)

        println("\n测试3 - 接受对象后完成订单:")
        println("  新状态类型: ${newState::class.simpleName}, 分配: ${assigned.size}, 剩余: ${remain.size}")

        assertEquals(1, assigned.size, "应该产生1条分配记录")
        assertTrue(remain.isEmpty(), "不应该有剩余对象")
        assertTrue(newState is OrderState.Finished, "需求满足后应直接返回Finished")
        assertEquals(1, newState.objectsByLines[orderLine.id]?.size, "产品A的对象数量应该是1")

        // 已完成的订单不再分配对象
        val extraObject = createObject("A")
        val (state2, assigned2, remain2) = newState.accept(listOf(extraObject), productService)

        println("  Finished 后再接受: 分配: ${assigned2.size}, 剩余: ${remain2.size}")

        assertTrue(state2 is OrderState.Finished, "已完成订单应保持Finished")
        assertTrue(assigned2.isEmpty(), "已完成订单不应再分配对象")
        assertEquals(1, remain2.size, "多余的对象应作为剩余返回")
    }

    /**
     * 测试4：超出订单行需求的对象 - 作为剩余返回
     */
    @Test
    fun testAcceptExtraObjectsBeyondQuantity() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        // 一次性接受2个产品A，只有1个能被分配
        val a1 = createObject("A")
        val a2 = createObject("A")
        val (newState, assigned, remain) = initialState(order).accept(listOf(a1, a2), productService)

        println("\n测试4 - 超出订单行需求的对象:")
        println("  新状态类型: ${newState::class.simpleName}")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")

        assertEquals(1, assigned.size, "只有第1个A会被分配")
        assertEquals(a1.id, assigned[0].objectId, "分配记录应指向第1个A")
        assertEquals(1, remain.size, "超出的A应该作为剩余返回")
        assertEquals(a2, remain[0], "剩余对象应该是第2个A")
        assertTrue(newState is OrderState.Finished, "需求满足后应返回Finished")
        assertEquals(1, newState.objectsByLines[orderLine.id]?.size, "订单行只应保留1个产品A")
    }

    /**
     * 测试5：接受多个对象 - 同一订单行的多个对象都应被分配并保留
     */
    @Test
    fun testAcceptMultipleObjectsPartialMatch() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建订单行：需要2个产品A
        val orderLineA = OrderLine(productCode = "A", quantity = 2)
        val order = orderService.createOrder(
            lines = listOf(orderLineA),
            requiredTime = LocalDateTime.now()
        )

        val processingState = initialState(order)

        // 接受3个对象：2个产品A + 1个产品B
        val objects = listOf(
            createObject("A"),
            createObject("A"),
            createObject("B")
        )
        val (newState, assigned, remain) = processingState.accept(objects, productService)

        println("\n测试5 - 接受多个对象部分匹配:")
        println("  订单行需求: 2个产品A")
        println("  接受对象: 2个A, 1个B")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertEquals(2, assigned.size, "两个A对象都应产生分配记录")
        assertTrue(assigned.all { it.orderLineId == orderLineA.id }, "分配记录应指向订单行A")
        assertEquals(1, remain.size, "应该有1个剩余对象（产品B）")
        assertEquals(objects[2], remain[0], "剩余对象应该是产品B")
        assertTrue(newState is OrderState.Finished, "两个A满足需求后应返回Finished")
        assertEquals(2, newState.objectsByLines[orderLineA.id]?.size, "两个产品A都应被保留")
    }

    /**
     * 测试6：接受对象时订单行已满足 - 应该返回剩余
     */
    @Test
    fun testAcceptObjectWhenLineAlreadySatisfied() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建订单行：需要1个产品A
        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        // 初始已经有1个产品A（已满足）
        val existingObjects = mapOf(orderLine.id to listOf(createObject("A")))
        val processingState = OrderState.Processing(existingObjects, order)

        // 再接受一个产品A对象
        val newObject = createObject("A")
        val (newState, assigned, remain) = processingState.accept(listOf(newObject), productService)

        println("\n测试6 - 订单行已满足时接受对象:")
        println("  剩余数量: ${remain.size}, 分配数量: ${assigned.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertTrue(assigned.isEmpty(), "订单行已满足时不应再分配")
        assertEquals(1, remain.size, "应该有1个剩余对象")
        assertEquals(newObject, remain[0], "剩余对象应该是新接受的产品A")
        // 旧状态已满足，故本次直接完成
        assertTrue(newState is OrderState.Finished, "旧状态已满足时返回Finished")
    }

    /**
     * 测试7：接受空列表 - 状态与分配均不变
     */
    @Test
    fun testAcceptEmptyList() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine = OrderLine(productCode = "A", quantity = 2)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        val existingObjects = mapOf(orderLine.id to listOf(createObject("A")))
        val processingState = OrderState.Processing(existingObjects, order)

        val (newState, assigned, remain) = processingState.accept(emptyList(), productService)

        println("\n测试7 - 接受空列表:")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertTrue(assigned.isEmpty(), "不应该产生分配记录")
        assertTrue(remain.isEmpty(), "不应该有剩余对象")
        assertTrue(newState is OrderState.Processing, "状态应该仍然是Processing")

        val newStateProcessing = newState as OrderState.Processing
        assertEquals(1, newStateProcessing.objectsByLines[orderLine.id]?.size, "对象数量应该保持不变")
    }

    /**
     * 测试8：多订单行场景 - 只满足部分订单行
     */
    @Test
    fun testMultipleOrderLinesPartialCompletion() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建两个订单行
        val orderLineA = OrderLine(productCode = "A", quantity = 1)
        val orderLineB = OrderLine(productCode = "B", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLineA, orderLineB),
            requiredTime = LocalDateTime.now()
        )

        val processingState = initialState(order)

        // 只接受产品A
        val newObject = createObject("A")
        val (newState, assigned, remain) = processingState.accept(listOf(newObject), productService)

        println("\n测试8 - 多订单行部分完成:")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertTrue(remain.isEmpty(), "不应该有剩余对象")
        assertEquals(1, assigned.size, "应该产生1条分配记录")
        assertEquals(orderLineA.id, assigned[0].orderLineId, "分配记录应指向订单行A")
        assertTrue(newState is OrderState.Processing, "状态应该仍然是Processing（因为B还未满足）")

        val newStateProcessing = newState as OrderState.Processing
        assertEquals(1, newStateProcessing.objectsByLines[orderLineA.id]?.size, "产品A应该有1个对象")
        assertTrue(newStateProcessing.objectsByLines[orderLineB.id]?.isEmpty() ?: true, "产品B应该没有对象")
    }

    /**
     * 测试9：多订单行在单次 accept 中全部满足 → Finished
     */
    @Test
    fun testMultipleOrderLinesAllCompleted() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建两个订单行
        val orderLineA = OrderLine(productCode = "A", quantity = 1)
        val orderLineB = OrderLine(productCode = "B", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLineA, orderLineB),
            requiredTime = LocalDateTime.now()
        )

        val processingState = initialState(order)

        // 同时接受产品A和产品B
        val objects = listOf(
            createObject("A"),
            createObject("B")
        )
        val (state1, assigned1, remain1) = processingState.accept(objects, productService)

        println("\n测试9 - 多订单行全部完成:")
        println("  第一次 accept 状态: ${state1::class.simpleName}, 分配: ${assigned1.size}, 剩余: ${remain1.size}")

        assertEquals(2, assigned1.size, "应该产生2条分配记录")
        assertTrue(remain1.isEmpty(), "不应该有剩余对象")
        assertTrue(state1 is OrderState.Finished, "两个订单行都满足后应返回Finished")
        assertEquals(1, state1.objectsByLines[orderLineA.id]?.size, "产品A应该有1个对象")
        assertEquals(1, state1.objectsByLines[orderLineB.id]?.size, "产品B应该有1个对象")
    }

    /**
     * 测试10：接受无效产品ID的对象 - 应该返回剩余
     */
    @Test
    fun testAcceptObjectWithInvalidProductId() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        val processingState = OrderState.Processing(emptyMap(), order)

        // 接受一个不存在的产品ID的对象
        val invalidObject = Object(id = v7(), productId = "non-existent-product")
        val (newState, assigned, remain) = processingState.accept(listOf(invalidObject), productService)

        println("\n测试10 - 接受无效产品ID的对象:")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")

        assertTrue(assigned.isEmpty(), "不存在的产品不应产生分配记录")
        assertEquals(1, remain.size, "应该有1个剩余对象")
        assertTrue(newState is OrderState.Processing, "状态应该仍然是Processing")
    }

    /**
     * 测试11：批量接受大量对象 - 性能测试
     */
    @Test
    fun testAcceptLargeBatchOfObjects() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        // 创建需要100个产品A的订单行
        val orderLine = OrderLine(productCode = "A", quantity = 100)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        val processingState = initialState(order)

        // 一次性接受120个对象（100个A + 20个B）
        val objects = mutableListOf<Object>()
        for (i in 1..100) {
            objects.add(createObject("A"))
        }
        for (i in 1..20) {
            objects.add(createObject("B"))
        }

        val (newState, assigned, remain) = processingState.accept(objects, productService)

        println("\n测试11 - 批量接受大量对象:")
        println("  订单行需求: 100个产品A")
        println("  接受对象数: ${objects.size} (100个A + 20个B)")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")
        println("  新状态类型: ${newState::class.simpleName}")

        assertEquals(100, assigned.size, "100个A对象都应产生分配记录")
        assertEquals(20, remain.size, "应该有20个剩余对象（产品B）")
        assertTrue(remain.all { it.productId == "B" }, "剩余对象应全部是产品B")
        assertTrue(newState is OrderState.Finished, "100个A满足需求后应返回Finished")
        assertEquals(100, newState.objectsByLines[orderLine.id]?.size, "100个产品A都应被保留")
    }

    /**
     * 测试12：objectsToLine - 对象ID到订单行ID的映射
     */
    @Test
    fun testObjectsToLine() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLineA = OrderLine(productCode = "A", quantity = 2)
        val orderLineB = OrderLine(productCode = "B", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLineA, orderLineB),
            requiredTime = LocalDateTime.now()
        )

        val objA1 = createObject("A")
        val objA2 = createObject("A")
        val objB = createObject("B")
        val processingState = OrderState.Processing(
            mapOf(
                orderLineA.id to listOf(objA1, objA2),
                orderLineB.id to listOf(objB)
            ),
            order
        )

        val mapping = processingState.objectsToLine()

        println("\n测试12 - objectsToLine 映射:")
        println("  映射结果: $mapping")

        assertEquals(3, mapping.size, "应该有3条映射")
        assertEquals(orderLineA.id, mapping[objA1.id], "对象A1应映射到订单行A")
        assertEquals(orderLineA.id, mapping[objA2.id], "对象A2应映射到订单行A")
        assertEquals(orderLineB.id, mapping[objB.id], "对象B应映射到订单行B")
    }

    // ---------------------------------------------------------------------
    // OrderService.accept
    // ---------------------------------------------------------------------

    private fun createOrderService(productService: ProductService): OrderService {
        return OrderService(
            productService = productService,
            routingService = RoutingService(),
            bomService = BOMService(productService)
        )
    }

    /**
     * 测试13：OrderService 将对象依次分配给未完成订单，并返回全部分配记录
     */
    @Test
    fun testOrderServiceAssignsObjectsToWaitingOrders() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLineA = OrderLine(productCode = "A", quantity = 1)
        val order1 = orderService.createOrder(
            lines = listOf(orderLineA),
            requiredTime = LocalDateTime.now()
        )
        val orderLineB = OrderLine(productCode = "B", quantity = 1)
        val order2 = orderService.createOrder(
            lines = listOf(orderLineB),
            requiredTime = LocalDateTime.now()
        )

        // createOrder 已初始化每个订单行
        orderService.add(order1)
        orderService.add(order2)

        val objA = createObject("A")
        val objB = createObject("B")
        val assigned = orderService.accept(listOf(objA, objB))

        println("\n测试13 - OrderService 分配对象:")
        println("  分配记录数: ${assigned.size}")
        println("  对象映射: ${orderService.objectsUsed()}")

        assertEquals(2, assigned.size, "两个对象都应被分配")
        assertTrue(ObjectAssigned(objA.id, order1.id, orderLineA.id) in assigned, "对象A应分配给订单1")
        assertTrue(ObjectAssigned(objB.id, order2.id, orderLineB.id) in assigned, "对象B应分配给订单2")

        // 订单到订单行的映射
        val mapping = orderService.objectsUsed()
        assertEquals(orderLineA.id, mapping[objA.id], "对象A应映射到订单1的订单行")
        assertEquals(orderLineB.id, mapping[objB.id], "对象B应映射到订单2的订单行")

        // 订单状态已更新（两个订单的需求都被满足）
        val state1 = order1.state as OrderState.Finished
        assertEquals(1, state1.objectsByLines[orderLineA.id]?.size, "订单1应收到对象A")
        val state2 = order2.state as OrderState.Finished
        assertEquals(1, state2.objectsByLines[orderLineB.id]?.size, "订单2应收到对象B")
    }

    /**
     * 测试14：OrderService 拒绝已经分配过的对象
     */
    @Test
    fun testOrderServiceRejectsAlreadyAssignedObjects() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine = OrderLine(productCode = "A", quantity = 2)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )
        orderService.add(order)

        val objA = createObject("A")
        orderService.accept(listOf(objA))

        println("\n测试14 - 重复分配对象:")
        println("  第一次分配后映射: ${orderService.objectsUsed()}")

        assertFailsWith<IllegalArgumentException> {
            orderService.accept(listOf(objA))
        }
    }

    /**
     * 测试15：已完成的订单不再接收对象
     */
    @Test
    fun testOrderServiceSkipsFinishedOrders() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine = OrderLine(productCode = "A", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )
        val objA = createObject("A")
        order.state = OrderState.Finished(mapOf(orderLine.id to listOf(objA)), order)
        orderService.add(order)

        val assigned = orderService.accept(listOf(createObject("A")))

        println("\n测试15 - 已完成订单不再接收对象:")
        println("  等待中的订单数: ${orderService.getUnPlaned().size}")
        println("  分配记录数: ${assigned.size}")

        assertTrue(assigned.isEmpty(), "已完成订单不应产生分配记录")
        assertTrue(orderService.getUnPlaned().isEmpty(), "已完成订单不应出现在等待列表")
    }

    /**
     * 测试16：订单行按产品 id 匹配（产品 id 与 code 不同时也能找到订单行）
     */
    @Test
    fun testFindLineByProductByIdNotCode() {
        val productService = createProductService()
        val orderService = createOrderService(productService)
        val product = Product(
            id = "P-TOMATO-EGG",
            name = "Tomato Egg",
            code = "TOMATO_EGG",
            type = ProductType.FINISHED,
            unit = "份"
        )
        productService.save(product)

        val orderLine = OrderLine(productCode = "TOMATO_EGG", quantity = 1)
        val order = orderService.createOrder(
            lines = listOf(orderLine),
            requiredTime = LocalDateTime.now()
        )

        // 对象的 productId 是产品 id，而订单行上记录的是产品 code
        val obj = Object(id = v7(), productId = "P-TOMATO-EGG")
        val (newState, assigned, remain) = initialState(order).accept(listOf(obj), productService)

        println("\n测试16 - 产品 id 与 code 不同时匹配订单行:")
        println("  分配数量: ${assigned.size}, 剩余数量: ${remain.size}")

        assertEquals(1, assigned.size, "应该产生1条分配记录")
        assertEquals(orderLine.id, assigned[0].orderLineId, "分配记录应指向对应订单行")
        assertTrue(remain.isEmpty(), "不应该有剩余对象")
        assertTrue(newState is OrderState.Finished, "需求满足后应返回Finished")
    }

    /**
     * 测试17：同一个对象不会被分配给多个订单
     */
    @Test
    fun testOrderServiceDoesNotAssignObjectToMultipleOrders() {
        val productService = createProductService()
        val orderService = createOrderService(productService)

        val orderLine1 = OrderLine(productCode = "A", quantity = 1)
        val order1 = orderService.createOrder(
            lines = listOf(orderLine1),
            requiredTime = LocalDateTime.now()
        )
        val orderLine2 = OrderLine(productCode = "A", quantity = 1)
        val order2 = orderService.createOrder(
            lines = listOf(orderLine2),
            requiredTime = LocalDateTime.now()
        )
        orderService.add(order1)
        orderService.add(order2)

        val objA = createObject("A")
        val assigned = orderService.accept(listOf(objA))

        println("\n测试17 - 对象不应重复分配:")
        println("  分配记录: $assigned")

        assertEquals(1, assigned.size, "一个对象只能产生1条分配记录")
        assertEquals(order1.id, assigned[0].orderId, "对象应分配给第一个订单")

        val state1 = order1.state as OrderState.Finished
        assertEquals(1, state1.objectsByLines[orderLine1.id]?.size, "订单1应收到对象A")

        // 订单2 未被 accept 触达，保持 createOrder 时的 PrePlan 状态
        val state2 = order2.state as OrderState.PrePlan
        assertTrue(state2.objectsByLines[orderLine2.id]?.isEmpty() ?: true, "订单2不应收到已被分配的对象")
    }
}
