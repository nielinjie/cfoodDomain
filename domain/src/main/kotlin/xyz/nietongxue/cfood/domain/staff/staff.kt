package xyz.nietongxue.cfood.domain.staff

import xyz.nietongxue.cfood.domain.action.Actor
import xyz.nietongxue.cfood.domain.action.HasJobs
import xyz.nietongxue.cfood.domain.action.Job
import xyz.nietongxue.cfood.domain.base.*
import xyz.nietongxue.cfood.domain.carry.Carriable
import xyz.nietongxue.cfood.domain.location.Location
import xyz.nietongxue.cfood.domain.location.LocationService
import xyz.nietongxue.cfood.domain.location.XY
import xyz.nietongxue.cfood.domain.logistic.LogisticService
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.obj.ObjectService
import xyz.nietongxue.cfood.domain.world.World

class Staff(
    override val name: Name,
    val jobNames: List<String>,
    val objectService: ObjectService,
    val logisticService: LogisticService,
    val locationService: LocationService,
    id: Id = v7(),
    world: World,

) : Actor(id, world), Carriable, HasJobs, Movable, HasId, HasName {


    override var location: Location = XY(0, 0)
    override var maxSpeed: Int = 20
    override var carrying: String? = null
    override var speed: Speed = Speed.zero


    override val jobs: List<Job> = Jobs.fromNames(jobNames, this, world)

    init {
        initQueue()
    }
}

object Jobs {
    fun fromNames(names: List<String>, actor: Actor, world: World): List<Job> {
        return names.flatMap {
            when (it.lowercase()) {
                "carrier" -> listOf(
                    Carrier(
                        world.objectService,
                        world.logisticService,
                        world.locationService,
                        world = world,
                        actor = actor
                    )
                )

                "waiter" -> listOf(
                    Deliverer(
                        world.objectService,
                        world.deliverService,
                        world.locationService,
                        actor = actor, world
                    ), OrderingJob(
                        objectService = world.objectService,
                        orderingService = world.orderingService,
                        locationService = world.locationService,
                        orderService = world.orderService,
                        orchestrateService = world.orchestrateService,
                        customerService = world.customerService,
                        actor = actor,
                        world = world
                    )
                )

                else -> error("Unknown job type $it")
            }
        }
    }
}
