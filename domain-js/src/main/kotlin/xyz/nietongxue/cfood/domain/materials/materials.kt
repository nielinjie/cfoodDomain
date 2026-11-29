package xyz.nietongxue.cfood.domain.materials

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport
import xyz.nietongxue.cfood.domain.base.*
import xyz.nietongxue.cfood.domain.product.ProductService

/**
 * BOM (Bill of Materials) - 物料清单
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class BOM(
    override val id: Id = v7(),
    val productId: Id,
    val lines: List<BOMLine>,
    val version: Version = Version(0)
) : HasId

/**
 * BOM 行 - 组件及其数量
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class BOMLine(
    override val id: Id = v7(),
    val componentId: Id,
    val quantity: Int
) : HasId

/**
 * BOM 服务
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class BOMService(
    val productService: ProductService
) {
    val boms = mutableListOf<BOM>()
    
    fun getByProductId(productId: Id): BOM? {
        return boms.firstOrNull { it.productId == productId }
    }
    
    fun getComponents(productId: Id): List<BOMLine> {
        return getByProductId(productId)?.lines ?: error("not find")
    }
    
    fun save(bom: BOM) {
        boms.add(bom)
    }
    
    fun clear() {
        boms.clear()
    }
}
