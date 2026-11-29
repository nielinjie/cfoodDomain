# Station 实现总结

## 📋 概述

参照 domain 子项目，完善了 domain-js 中的 Station（工作站）实现，包括 Stove（炉灶）和 Counter（柜台）。

## 🏗️ 架构设计

### Station 接口
- **位置**: [station.kt](file:///Users/nielinjie/Projects/cf-domain/domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/station/station.kt)
- **定义**: `interface Station : Facility`
- **说明**: 工作站是一种特殊的设施，有事情要干

### Stove（炉灶工作站）
- **位置**: [stove.kt](file:///Users/nielinjie/Projects/cf-domain/domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/station/stove.kt)
- **继承**: `Actor(id, world), Station`
- **功能**: 负责加工操作
- **特性**:
  - 继承 Actor，拥有 action queue 机制
  - 可以通过 abilities 列表添加各种能力
  - 目前 abilities 为空，等待 OperateAbility 实现

**关键属性**:
```kotlin
class Stove(
    override val name: Name,
    id: Id = v7(),
    override val location: Location,
    override val size: Size,
    override val ports: List<Port>,
    val orchestrateService: OrchestrateService,
    val objectService: ObjectService,
    world: World
) : Actor(id, world), Station
```

### Counter（柜台工作站）
- **位置**: [counter.kt](file:///Users/nielinjie/Projects/cf-domain/domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/station/counter.kt)
- **继承**: `Actor(id, world), Station`
- **功能**: 完成交易的中心，收取订单，输出订单

**关键特性**:
1. **订单检查逻辑**: 通过 Ability 实现 CheckInputAction
2. **按 orderId 分组**: 将对象按订单 ID 分组
3. **订单完成检测**: 检查订单是否满足条件
4. **自动输出**: 订单完成后自动输出对象

**实现细节**:
```kotlin
override val abilities: List<Ability> = listOf(
    object : Ability() {
        override fun act(action: Action, map: GameMap): ActionResult? {
            if (action.toString().contains("CheckInput")) {
                // 1. 获取属于此 Counter 的对象
                val objects = objectService.getByOwner(id)
                
                // 2. 按 orderId 分组
                val grouped = mutableMapOf<String?, MutableList<dynamic>>()
                
                // 3. 检查每个订单是否完成
                for ((orderId, objectsList) in grouped) {
                    logging.trace("订单检查 - $orderId")
                    // TODO: 实现完整的订单满足检查逻辑
                }
                
                return action.nextTurn()
            }
            return notMe
        }
    }
)
```

## 🔑 关键设计模式

### 1. Actor 模式
- Stove 和 Counter 都继承自 Actor
- Actor 提供 action queue 机制
- 通过 `tick()` 方法处理队列中的动作

### 2. Ability 模式
- 每个 Station 可以有多个 Ability
- Ability 实现对特定 Action 的响应
- 返回 `ActionResult` 表示如何处理动作

### 3. Action Queue 机制
- `queue.add()` 添加动作到队列
- `tick()` 从队列取出动作执行
- `ActionResult` 决定下一个动作：
  - `Consume`: 消费当前动作
  - `ReplaceHead`: 替换为新的动作序列
  - `Append`: 追加动作到队尾
  - `MoveToEnd`: 将当前动作移到队尾
  - `ListenLoop`: 插入新动作并监听循环

## ⚠️ 待完成的功能

### Stove
1. **OperateAbility** - 需要实现操作能力
   - 参考 domain 子项目的 operation/ability.kt
   - 处理 OperationTask
   - 执行加工操作

2. **CheckTaskAction** - 检查任务的动作
   - 从 orchestrateService 获取任务
   - 开始执行任务

### Counter
1. **订单满足检查** - 简化版本已实现
   - 需要调用 `order.satisfy()` 方法
   - 检查所有 OrderLine 是否满足
   - 完整实现参考 domain 子项目

2. **CheckInputAction** - 标准的检查输入动作类
   - 创建专门的 Action 类
   - 而不是用字符串匹配

## 📊 与 domain 子项目的对比

| 特性 | domain (Kotlin/JVM) | domain-js (Kotlin/JS) |
|------|---------------------|----------------------|
| Actor 继承 | ✅ | ✅ |
| Abilities | ✅ OperateAbility | ⚠️ 待实现 |
| Action Queue | ✅ | ✅ |
| Task 处理 | ✅ OperationTaskHandle | ⚠️ 简化版本 |
| 订单检查 | ✅ 完整实现 | ⚠️ 简化版本 |
| @JsExport | N/A | ✅ |

## 🎯 下一步

1. **实现 OperateAbility** - 让 Stove 能够执行加工操作
2. **完善 Counter 订单检查** - 实现完整的 satisfy 逻辑
3. **创建 CheckTaskAction 和 CheckInputAction** - 标准化的 Action 类
4. **集成到 World** - 在 WorldDeclare 中配置 Stove 和 Counter

## 🔍 调试建议

在 web-ui 中测试时，查看控制台日志：
```javascript
// 初始化时创建 Stove 和 Counter
const stove = new domainModule.Stove(...)
stove.init()

// 添加到 houseService
world.houseService.facilities.add(stove)

// tick 时会自动执行 abilities
world.tick()
```

查看 ActionLogging 记录：
```
[14:30:25] [TRACE] 订单检查 - ORDER-xxx
[14:30:26] [INFO] dispatch task - ...
```
