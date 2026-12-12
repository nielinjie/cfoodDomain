package xyz.nietongxue.cfood.domain.world

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import xyz.nietongxue.cfood.domain.customer.LikingValue

/**
 * setupMap / setupProducts 的 JSON 解析测试（kotlinx-serialization 版本）
 */
class SetupTest {

    private val mapJson = """
        {
          "facilities": [
            {"name": "main", "type": "Stove", "location": {"x": 150, "y": 50},
             "size": {"width": 2, "height": 2}, "ports": []},
            {"name": "table", "type": "Table", "location": {"x": 10, "y": 50},
             "size": {"width": 2, "height": 2}, "ports": [{"name": "port1", "refX": 0, "refY": 0}]}
          ],
          "staffs": [
            {"name": "Barry", "type": "Carrier", "location": {"x": 1, "y": 1}},
            {"name": "Alice", "type": "Waiter", "location": {"x": 2, "y": 2}}
          ],
          "map": {"width": 200, "height": 200}
        }
    """.trimIndent()

    private val productsJson = """
        {
          "products": [
            {"id": "p1", "name": "鸡蛋", "code": "EGG", "type": "RAW", "unit": ""},
            {"id": "p2", "name": "番茄鸡蛋", "code": "TOMATO_EGG", "type": "FINISHED", "unit": "",
             "likingTags": [
               {"dimension": "甜", "score": 0.3},
               {"dimension": "荤素", "score": -0.2},
               {"dimension": "丰俭", "score": 2.5}
             ]}
          ],
          "routings": [
            {"id": "r1", "productId": "p2", "lines": [
              {"id": "rl1", "operation": {"id": "op1", "code": "TOMATO_EGG_OP", "name": "番茄鸡蛋",
                "time": 1, "productId": "p2", "actionDescription": ""}, "quantity": 1}
            ]}
          ],
          "boms": [
            {"id": "b1", "productId": "p2", "lines": [
              {"id": "bl1", "componentId": "p1", "quantity": 1}
            ], "version": {"version": 0}}
          ]
        }
    """.trimIndent()

    @Test
    fun parseMap() {
        val world = World()
        world.setupMap(mapJson)
        assertEquals(2, world.houseService.facilities.size)
        assertEquals(2, world.staffService.staff.size)
        assertEquals(200, world.localMap!!.width)
        assertEquals(1, world.houseService.facilities.last().ports.size)
    }

    @Test
    fun parseProducts() {
        val world = World()
        world.setupProducts(productsJson)
        assertEquals(2, world.productService.products.size)
        assertEquals(1, world.routingService.routingList.size)
        assertEquals(1000L, world.routingService.routingList.first().lines.first().operation.time.millis)
        assertEquals(1, world.bomService.boms.size)
        assertEquals("p1", world.bomService.boms.first().lines.first().componentId)
    }

    @Test
    fun parseLikingTags() {
        val world = World()
        world.setupProducts(productsJson)

        val finished = world.productService.getByCode("TOMATO_EGG")!!
        assertEquals(
            listOf(
                LikingValue("甜", 0.3f),
                LikingValue("荤素", -0.2f),
                // 2.5 超出丰俭的取值范围 -1..1，解析时收束到上界
                LikingValue("丰俭", 1f),
            ),
            finished.likingTags
        )
        // 未声明 likingTags 的产品得到空标签
        assertEquals(emptyList(), world.productService.getByCode("EGG")!!.likingTags)
    }

    @Test
    fun unknownLikingDimension() {
        val world = World()
        val bad = productsJson.replace("\"甜\"", "\"苦\"")
        val e = assertFailsWith<IllegalArgumentException> { world.setupProducts(bad) }
        assertTrue(e.message!!.contains("unknown liking dimension"))
    }

    @Test
    fun invalidFacilityType() {
        val world = World()
        val bad = mapJson.replace("\"Stove\"", "\"Oven\"")
        assertFailsWith<IllegalArgumentException> { world.setupMap(bad) }
    }

    @Test
    fun missingField() {
        val world = World()
        val bad = """
            {"facilities": [], "staffs": [], "map": {"width": 10}}
        """.trimIndent()
        assertFailsWith<IllegalArgumentException> { world.setupMap(bad) }
    }

    @Test
    fun duplicateNames() {
        val world = World()
        val bad = """
            {"facilities": [
               {"name": "a", "type": "Table", "location": {"x": 0, "y": 0}, "size": {"width": 1, "height": 1}, "ports": []},
               {"name": "a", "type": "Table", "location": {"x": 0, "y": 0}, "size": {"width": 1, "height": 1}, "ports": []}
             ], "staffs": [], "map": {"width": 10, "height": 10}}
        """.trimIndent()
        val e = assertFailsWith<IllegalArgumentException> { world.setupMap(bad) }
        assertTrue(e.message!!.contains("Duplicate"))
    }

    @Test
    fun invalidProductType() {
        val world = World()
        val bad = productsJson.replace("\"RAW\"", "\"UNKNOWN\"")
        assertFailsWith<IllegalArgumentException> { world.setupProducts(bad) }
    }

    @Test
    fun notJson() {
        val world = World()
        assertFailsWith<IllegalArgumentException> { world.setupMap("not a json") }
    }
}
