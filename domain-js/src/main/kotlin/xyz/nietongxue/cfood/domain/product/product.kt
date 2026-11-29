package xyz.nietongxue.cfood.domain.product

import xyz.nietongxue.cfood.domain.base.HasId
import xyz.nietongxue.cfood.domain.base.Id
import xyz.nietongxue.cfood.domain.base.Name
import xyz.nietongxue.cfood.domain.base.v7

/**
 * 产品类型枚举
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
enum class ProductType {
    FINISHED,      // 成品
    INTERMEDIATE,  // 半成品
    RAW            // 原料
}

/**
 * 产品数据类
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Product(
    override val id: Id = v7(),
    val name: String,
    val code: String,
    val type: ProductType,
    val unit: String = ""
) : HasId

/**
 * 产品服务 - 管理产品信息
 */
@OptIn(ExperimentalJsExport::class)
@JsExport
class ProductService {
    val products = mutableListOf<Product>()
    
    fun getById(id: Id): Product? {
        return products.find { it.id == id }
    }
    
    fun getByName(name: Name): Product? {
        return products.find { it.name == name }
    }
    
    fun getByCode(code: String): Product? {
        return products.find { it.code == code }
    }
    
    fun save(product: Product) {
        products.add(product)
    }
    
    fun clear() {
        products.clear()
    }
    fun findAFinished(): Product? {
        return products.find { it.type == ProductType.FINISHED }
    }
}
