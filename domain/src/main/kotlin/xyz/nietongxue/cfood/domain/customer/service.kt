package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.world.World

class CustomerService(val world: World) {
    val customers = mutableMapOf<String, Customer>()
    fun getCustomer(id: String): Customer? = customers[id]
    fun add(customer: Customer) {
        customers[customer.id] = customer
    }
}
