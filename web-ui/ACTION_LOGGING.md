# ActionLogging 实现说明

## 📋 概述

参考 domain 子项目的 `events/logging.kt`，在 domain-js 中实现了完整的 ActionLogging 功能，用于记录仿真过程中的所有事件和日志。

## 🏗️ 架构设计

### domain 中的实现（参考）

```kotlin
package xyz.nietongxue.cfood.events

object ActionLogging : Logging() {
    override val logger = LoggerFactory.getLogger(this::class.java)!!
}

abstract class Logging {
    val records = mutableListOf<Record<JsonNode>>()
    abstract val logger: Logger
    var listener: ((JsonNode) -> Unit)? = null
    
    fun trace(msg: String) { ... }
    fun event(message: String) { ... }
    fun event(actor: String, message: String, obj: List<String>) { ... }
}
```

### domain-js 中的实现

```kotlin
package xyz.nietongxue.cfood.domain.events

@JsExport
object ActionLogging {
    private val records = mutableListOf<LogRecord>()
    private var listener: ((LogRecord) -> Unit)? = null
    
    fun getRecords(): Array<LogRecord>
    fun setListener(listener: (LogRecord) -> Unit)
    fun clear()
    fun trace(msg: String)
    fun event(message: String)
    fun event(actor: String, message: String, obj: List<String>)
    fun warn(msg: String)
    fun error(msg: String)
}
```

## 🔑 关键差异

| 特性 | domain (JVM) | domain-js (JS) |
|------|-------------|----------------|
| 日志框架 | SLF4J + Logback | console.log |
| 记录类型 | Record<JsonNode> | LogRecord data class |
| JSON 处理 | Jackson JsonNode | String |
| 导出到 JS | ❌ 不需要 | ✅ @JsExport |
| 函数重载 | 支持 | 需要 @JsName |

## 📦 文件结构

```
domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/
├── events/
│   └── logging.kt          # ActionLogging 实现
├── logging/
│   └── logging.kt          # LogLevel, LogRecord, Logger
└── action/
    └── action.kt           # Ability 使用 ActionLogging
```

## 🔧 使用方法

### 1. 在 Ability 中使用

```kotlin
class MyAbility : Ability() {
    override fun act(action: Action, map: GameMap): ActionResult? {
        logging.event("执行动作: $action")
        logging.trace("当前地图状态: ...")
        
        if (somethingWrong) {
            logging.error("发生错误")
        }
        
        return finish()
    }
}
```

### 2. 在 JavaScript 中访问

```javascript
// 获取 World 实例
const world = window.debugWorld;

// 获取 ActionLogging 实例
const actionLogging = world.actionLogging;

// 获取所有日志记录
const records = actionLogging.getRecords();

// 遍历日志
records.forEach(record => {
  console.log(`[${record.level}] ${record.message}`);
});

// 设置监听器（实时接收新日志）
actionLogging.setListener((record) => {
  console.log('新日志:', record);
});

// 清除所有日志
actionLogging.clear();
```

### 3. 在 Web UI 中显示

```javascript
// 每 10 次 tick 显示日志数量
if (tickCount % 10 === 0) {
  const actionLogging = world.actionLogging;
  const logRecords = actionLogging ? actionLogging.getRecords() : [];
  
  addOutputLine(outputDiv, 
    `⏱️ Tick #${tickCount} - ... , 日志: ${logRecords.length}`);
}
```

## ⚠️ 注意事项

### 1. 函数重载冲突

Kotlin/JS 中同名函数会产生冲突，需要使用 `@JsName`：

```kotlin
fun event(message: String) { ... }

@kotlin.js.JsName("eventWithContext")
fun event(actor: String, message: String, obj: List<String>) { ... }
```

### 2. @JsExport 必需

为了让 JavaScript 访问，必须添加 `@JsExport` 注解：

```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
object ActionLogging { ... }

@OptIn(ExperimentalJsExport::class)
@JsExport
data class LogRecord(...)
```

### 3. 返回 JavaScript 数组

暴露集合时，转换为 JS 数组：

```kotlin
fun getRecords(): Array<LogRecord> {
    return records.toTypedArray()
}
```

## 🎯 日志级别

| 级别 | 用途 | 控制台颜色 |
|------|------|-----------|
| TRACE/DEBUG | 调试信息 | 默认 |
| INFO | 一般事件 | 蓝色 |
| WARN | 警告信息 | 黄色 |
| ERROR | 错误信息 | 红色 |

## 📊 日志记录示例

```
[TRACE] Actor-1 开始检查任务
[EVENT] {"actor": "Barry", "message": "搬运物品", "obj": ["item-1"]}
[INFO] Order-1 已接受
[WARN] 库存不足
[ERROR] 路径规划失败
```

## 🔄 与 simulation.ts 的对比

| 特性 | simulation.ts | domain-js |
|------|--------------|-----------|
| 日志存储 | actionLogging.records | ActionLogging.getRecords() |
| 日志过滤 | ✅ 支持级别过滤 | ❌ 需手动过滤 |
| 日志显示 | ✅ 最近100条 | ❌ 简化版 |
| 实时监听 | ✅ listener | ✅ setListener() |
| JSON 结构化 | ✅ JsonNode | ⚠️ String |

## 🚀 未来改进

1. **日志级别过滤** - 在 JavaScript 端实现级别过滤
2. **结构化日志** - 使用真正的 JSON 对象而非字符串
3. **日志持久化** - 保存日志到文件或 IndexedDB
4. **日志搜索** - 实现关键词搜索功能
5. **性能优化** - 限制日志记录数量，避免内存溢出

## 📚 相关文档

- [Kotlin/JS 互操作性指南](./KOTLIN_JS_INTEROP_GUIDE.md)
- [仿真逻辑更新说明](./SIMULATION_UPDATE.md)
- [Web UI 快速开始](../web-ui/QUICKSTART.md)
