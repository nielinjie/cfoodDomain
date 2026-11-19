# Domain 模块架构说明

## 概述

Domain 模块现已完全移除 Spring 依赖,成为一个纯 Kotlin 领域逻辑库。所有的 Service 和组件之间的依赖关系由 `World` 类作为简单的 Bean 容器进行管理。

## World 类 - Bean 容器

`World` 类负责创建和管理所有核心服务实例,并处理它们之间的依赖关系:

```kotlin
class World(
    val productService: ProductService = ProductService(),
    val bomService: BOMService = BOMService(productService),
    val routingService: RoutingService = RoutingService(),
    val orderService: OrderService = OrderService(productService, routingService, bomService),
    val orchestrateService: OrchestrateService = OrchestrateService(productService, routingService, bomService, orderService),
    val objectService: ObjectService = ObjectService(productService),
    val logisticService: LogisticService = LogisticService(),
    val staffService: StaffService = StaffService(),
    val houseService: HouseService = HouseService(),
    var localMap: GameMap? = null,
)
```

### 依赖管理原则

1. **基础服务优先**:不依赖其他服务的 service 先创建(如 `ProductService`, `RoutingService`)
2. **依赖注入顺序**:后创建的服务可以使用前面已创建的服务作为参数
3. **默认参数**:所有构造函数参数都有默认值,方便在不同场景下使用

## Service 列表

以下服务不再使用 Spring 注解,由 World 直接管理:

- `ProductService` - 产品管理
- `BOMService` - 物料清单管理
- `RoutingService` - 工艺路线管理
- `OrderService` - 订单管理
- `OrchestrateService` - 编排服务
- `ObjectService` - 对象管理
- `LogisticService` - 物流服务
- `StaffService` - 员工管理
- `HouseService` - 设施管理

## 与 App 模块集成

App 模块仍然使用 Spring Boot,可以通过以下方式获取 World 实例:

### 方式1:Spring 自动配置
```kotlin
@Service
class Universe(val world: World, ...) {
    // Spring 会自动调用 World() 无参构造函数
}
```

### 方式2:手动创建
```kotlin
@Configuration
class Config {
    @Bean
    fun world(): World = World()
}
```

## 优势

1. **零 Spring 依赖**:Domain 模块可以在任何 Kotlin/Java 环境中使用
2. **易于测试**:可以直接实例化 World 进行单元测试,无需 Spring 容器
3. **清晰的依赖关系**:所有服务依赖在 World 构造函数中一目了然
4. **灵活性**:可以根据需要自定义某些服务的创建方式

## 迁移指南

如果你之前使用了 Spring 注解:

**之前:**
```kotlin
@Service
class MyService(@Autowired val otherService: OtherService)
```

**现在:**
```kotlin
class MyService(val otherService: OtherService)

// 在 World 中管理
class World(
    val otherService: OtherService = OtherService(),
    val myService: MyService = MyService(otherService)
)
```
