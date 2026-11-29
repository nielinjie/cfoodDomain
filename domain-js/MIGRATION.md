# Domain-JS 项目说明

## 概述

Domain-JS 是将原 `domain` 子项目（Kotlin/JVM）迁移到 Kotlin/JS 环境的实现。由于 JVM 和 JS 环境的差异，部分依赖需要寻找或自建替代方案。

## 主要变化

### 1. 基础类型系统 (`xyz.nietongxue.cfood.domain.js.base`)

**原依赖**: `xyz.nietongxue.common.base` (JVM)  
**新实现**: 自建基础类型

- `Id` - 字符串类型别名
- `HasId` - 具有 ID 的接口
- `HasName` - 具有名称的接口
- `v7()` - UUID v7 风格 ID 生成器（基于时间戳+随机数）
- `Stuff` - 标签映射类型
- `Version` - 版本类

### 2. JSON 工具 (`xyz.nietongxue.cfood.domain.js.json`)

**原依赖**: Jackson (`com.fasterxml.jackson`) + `xyz.nietongxue.common.json`  
**新实现**: 基于 Kotlin/JS 原生 JSON API

- `JsonUtils` - JSON 序列化和反序列化工具
- 使用 `JSON.stringify()` 和 `JSON.parse()`
- 提供扩展函数 `toJson()`, `fromJson()`, `fromJsonArray()`

**注意**: 当前实现是简化版，复杂对象序列化可能需要手动处理。

### 3. 日志系统 (`xyz.nietongxue.cfood.domain.js.logging`)

**原依赖**: SLF4J (`org.slf4j`)  
**新实现**: 基于浏览器控制台

- `Logger` - 简单的控制台日志封装
- `LogLevel` - DEBUG, INFO, WARN, ERROR
- `LogRecord` - 日志记录数据类
- 使用 `console.log()`, `console.info()`, `console.warn()`, `console.error()`

### 4. 核心业务模块

#### 产品管理 (`xyz.nietongxue.cfood.domain.js.product`)
- `Product` - 产品数据类
- `ProductService` - 产品服务
- `ProductType` - FINISHED, INTERMEDIATE, RAW

#### 工艺路线 (`xyz.nietongxue.cfood.domain.js.routing`)
- `Routing` - 工艺路线
- `RoutingLine` - 路线行
- `RoutingOperation` - 工艺步骤
- `Duration` - 持续时间（使用毫秒数）
- `RoutingService` - 路线服务

#### 物料清单 (`xyz.nietongxue.cfood.domain.js.materials`)
- `BOM` - 物料清单
- `BOMLine` - BOM 行
- `BOMService` - BOM 服务

#### 对象管理 (`xyz.nietongxue.cfood.domain.js.object`)
- `Object` - 游戏对象/物品
- `ObjectState` - Free / Locked(owner)
- `ObjectService` - 对象管理服务
- 支持锁定、释放、转移等操作

#### 订单管理 (`xyz.nietongxue.cfood.domain.js.order`)
- `Order` - 订单
- `OrderLine` - 订单行
- `OrderState` - Waiting / Processing / Finished
- `OrderService` - 订单服务
- `OrderListener` - 订单监听器
- `LocalDateTime` - 本地日期时间（基于 JS Date）

#### 编排服务 (`xyz.nietongxue.cfood.domain.js.orchestrate`)
- `OrchestrateService` - 负责订单到任务的转换和调度
- `OperationTask` - 操作任务
- 实现 `TaskManager` 和 `OrderListener` 接口

#### 操作定义 (`xyz.nietongxue.cfood.domain.js.operation`)
- `Operation` - 执行步骤/操作
- `Consume` - 消耗项
- `OperationState` - 操作状态
- **Either 类型** - 替代 Arrow 库的 Either，用于错误处理

### 5. 位置和地图

#### 位置系统 (`xyz.nietongxue.cfood.domain.js.location`)
- `Position` - 位置坐标
- `Size` - 尺寸
- `Location` - 位置接口
  - `Location.XY` - XY 坐标实现

#### 地图系统 (`xyz.nietongxue.cfood.domain.js.map`)
- `GameMap` - 地图接口
- `SimpleMap` - 简单地图实现

### 6. 路径查找 (`xyz.nietongxue.cfood.domain.js.path`)

- `PathFinder` - A* 路径查找算法
- `Config` - 寻路配置
- `Heuristic` - MANHATTAN / EUCLIDEAN
- `PathNode` - 路径节点
- `Point` - 点坐标

### 7. 移动系统 (`xyz.nietongxue.cfood.domain.js.move`)

- `Direction` - 方向枚举（N, S, E, W, NE, NW, SE, SW, NONE）
- `Degree` - 方向度
- `Speed` - 速度
- `PathPlan` - 路径规划
- `HasLocation` - 具有位置的接口
- `Movable` - 可移动接口

### 8. 动作系统 (`xyz.nietongxue.cfood.domain.js.action`)

- `Action` - 动作接口
- `ActionResult` - 动作结果
- `ActionOperation` - 对队列的操作
  - `ReplaceHead` - 替换队首
  - `Consume` - 消费队首
  - `Append` - 追加到队尾
  - `MoveToEnd` - 移动到队尾
  - `ListenLoop` - 循环监听
- `Ability` - 能力抽象类
- `Actor` - 使用 action 实现动作的对象

### 9. 设施系统 (`xyz.nietongxue.cfood.domain.js.facility`)

- `Facility` - 设施接口
- `HasSize` - 具有尺寸
- `HasPorts` - 具有端口
- `Port` - 端口（设施上的分区）
- `HouseService` - 房屋服务，管理设施
- `SeatFindingStrategy` - 找座位策略
- `Storage` - 存储设施
- `Table` - 桌子设施

### 10. 工作站 (`xyz.nietongxue.cfood.domain.js.station`)

- `Station` - 工作站接口（继承自 Facility）
- `Counter` - 柜台
- `Stove` - 炉灶

### 11. 员工系统 (`xyz.nietongxue.cfood.domain.js.staff`)

- `Staff` - 员工接口
- `StaffService` - 员工服务

### 12. 物流系统 (`xyz.nietongxue.cfood.domain.js.logistic`)

- `LogisticService` - 物流服务（简化实现）

### 13. 任务和计划 (`xyz.nietongxue.cfood.domain.js.task` & `.plan`)

- `Task` - 任务接口
- `TaskManager` - 任务管理器接口
- `TaskState` - 任务状态
- `Plan` - 计划
- `PlanExecution` - 计划执行
- `OperationExecutionState` - 操作执行状态

### 14. World 主类 (`xyz.nietongxue.cfood.domain.js.world`)

- `World` - 世界主类，整合所有服务
- `WorldDeclare` - 世界声明
- `GameMapDeclare` - 地图声明
- `StationDeclare` - 工作站声明
- `StaffDeclare` - 员工声明
- `LocationDeclare` - 位置声明
- `PortDeclare` - 端口声明

## 未完全迁移的部分

以下模块由于复杂度或依赖关系，进行了简化或暂未完整实现：

1. **Carrier（搬运工）** - 需要完整的 Actor 和 Action 实现
2. **Waiter（服务员）** - 同上
3. **复杂的 Action 处理逻辑** - 简化了队列操作
4. **Logging events** - 简化为控制台输出
5. **Caffeine 缓存** - 暂未实现，可使用 Map 替代

## 构建和运行

```bash
# 编译为 JS
./gradlew :domain-js:jsBrowserProductionWebpack

# 开发模式
./gradlew :domain-js:jsBrowserRun

# Node.js 环境
./gradlew :domain-js:jsNodeRun
```

## 在 JavaScript 中使用

```javascript
// 导入模块
import { DomainJSModule } from 'domain-js';

// 创建实例
const domain = new DomainJSModule();
domain.initialize();

// 创建 World
const world = domain.createWorld();

// 加载配置
world.setupMap(mapJson);
world.setupProducts(productsJson);

// 运行 tick
world.tick();
```

## 注意事项

1. **ID 生成**: 使用简化的时间戳+随机数方案，如需真正的 UUID v7，可使用第三方库
2. **JSON 序列化**: 复杂对象可能需要手动处理序列化逻辑
3. **时间处理**: `LocalDateTime` 和 `Duration` 使用 JS 原生 API，与 JVM 版本不完全兼容
4. **并发**: JS 是单线程环境，无需考虑 JVM 的并发问题
5. **性能**: A* 路径查找等算法在大数据量时需注意性能优化

## 后续改进建议

1. 引入 `kotlinx.serialization` 以获得更好的 JSON 支持
2. 实现完整的 Carrier 和 Waiter 逻辑
3. 添加单元测试
4. 优化 Action 队列处理机制
5. 添加更多地图类型和寻路优化
