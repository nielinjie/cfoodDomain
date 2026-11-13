package xyz.nietongxue.cfood.visible

import org.springframework.stereotype.Service
import xyz.nietongxue.cfood.domain.ObjectService
import xyz.nietongxue.cfood.domain.Position
import xyz.nietongxue.cfood.domain.ProductService
import xyz.nietongxue.cfood.domain.facility.HouseService
import xyz.nietongxue.cfood.domain.facility.Storage
import xyz.nietongxue.cfood.domain.facility.Table
import xyz.nietongxue.cfood.domain.move.Direction
import xyz.nietongxue.cfood.domain.move.Movable
import xyz.nietongxue.cfood.domain.move.Speed
import xyz.nietongxue.cfood.domain.staff.StaffService
import xyz.nietongxue.cfood.domain.station.Counter
import xyz.nietongxue.cfood.domain.station.Stove
import xyz.nietongxue.common.json.JsonWithType

@JsonWithType
interface Model {
    object Person : Model
    object Table : Model
    object Stove : Model
    object Counter : Model
    object Storage : Model
    object Object : Model
}

@JsonWithType
interface Pose {
    object Idle : Pose
    data class Walking(val direction: Direction) : Pose {
        companion object {
            fun fromMovable(move: Movable): Pose {
                return if (move.speed.distance == 0.0) Idle
                else Walking(move.speed.direction)
            }
        }
    }

    object UI : Pose //在 ui 中，不在 stage 中。
}

@JsonWithType
interface Visible {
    val id: String
}

data class GameVisible(
    override val id: String, val position: Position, val speed: Speed, val model: Model, val pose: Pose,
) : Visible

data class StaticVisible(
    override val id: String, val model: Model, val pose: Pose, val label: String?
) : Visible


@Service
class VisibleService(
    val objectService: ObjectService,
    val houseService: HouseService,
    val staffService: StaffService,
    val productService: ProductService
) {
    fun getVisible(id: String): Visible? {
        return objectVisible(id) ?: facilityVisible(id) ?: staffVisible(id)
    }

    fun staffVisible(id: String, dynamic: Boolean = false): Visible? = (staffService.getStaff(id)?.let {
        return if (dynamic) GameVisible(
            id,
            it.location.position(),
            it.speed,
            Model.Person,
            Pose.Walking.fromMovable(it),
        )
        else StaticVisible(id, Model.Person, Pose.UI, it.javaClass.simpleName)
    })

    fun objectVisible(id: String): StaticVisible? = (objectService.get(id)?.let {
        StaticVisible(id, Model.Object, Pose.UI, it.productId.let { productService.getById(it)?.name } ?: "object")
    })

    fun facilityVisible(id: String): StaticVisible? = (houseService.getFacility(id)?.let {
        StaticVisible(
            id, when (it) {
                is Table -> Model.Table
                is Stove -> Model.Stove
                is Counter -> Model.Counter
                is Storage -> Model.Storage
                else -> throw RuntimeException("Unknown facility $it")
            }, Pose.UI, null
        )
    })
}

