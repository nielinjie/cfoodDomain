package xyz.nietongxue.cfood.domain.customer

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.world.HasActors
import xyz.nietongxue.cfood.domain.world.World

class CustomerService(val world: World) : HasActors {
    val customers = mutableMapOf<String, Customer>()
    fun getCustomer(id: String): Customer? = customers[id]
    fun add(customer: Customer) {
        customers[customer.id] = customer
    }

    init {
        world.addTimeListener(this)
    }

    override fun getActors(): List<Actor> {
        return customers.values.filterIsInstance<Actor>().toList()
    }
}
