# JsInterop 工具类使用指南

## 概述

`JsInterop` 是一个封装所有 JavaScript 互操作调用的工具类，位于 `xyz.nietongxue.cfood.domain.base` 包中。

## 设计目标

1. **集中管理**：所有 `js()` 调用都集中在一个地方，便于维护
2. **类型安全**：提供类型安全的 API，避免在业务代码中直接使用 `as` 转换
3. **易于测试**：可以方便地 mock 或替换实现
4. **清晰语义**：方法名比原始的 `js("...")` 更具可读性

## API 列表

### 时间相关

```kotlin
// 获取当前时间戳（毫秒）
val timestamp = JsInterop.now()

// 创建 Date 对象
val date = JsInterop.createDate()
val year = date.getFullYear().toInt()
```

### 随机数

```kotlin
// 生成 0-1 之间的随机数
val random = JsInterop.random()
```

### JSON 处理

```kotlin
// 解析 JSON 字符串
val json = JsInterop.parseJson("{\"name\": \"test\"}")

// 序列化为 JSON 字符串
val jsonString = JsInterop.stringify(jsObject)
```

### 对象操作

```kotlin
// 创建空对象
val obj = JsInterop.createObject()
obj["key"] = "value"

// 获取对象的键列表
val keys = JsInterop.getObjectKeys(obj)
```

## 便捷扩展函数

```kotlin
import xyz.nietongxue.cfood.domain.base.currentTimeMillis
import xyz.nietongxue.cfood.domain.base.randomDouble

// 获取时间戳（Long 类型）
val time = currentTimeMillis()

// 生成随机数
val rand = randomDouble()
```

## 使用示例

### 生成 ID

```kotlin
fun v7(): Id {
    val timestamp = JsInterop.now()
    val random = JsInterop.random().toString().substring(2, 10)
    return "${timestamp.toLong().toString(16)}-${random}"
}
```

### 创建日期时间

```kotlin
fun now(): LocalDateTime {
    val d = JsInterop.createDate()
    return LocalDateTime(
        year = d.getFullYear().toInt(),
        month = (d.getMonth() + 1).toInt(),
        day = d.getDate().toInt(),
        hour = d.getHours().toInt(),
        minute = d.getMinutes().toInt(),
        second = d.getSeconds().toInt()
    )
}
```

### JSON 序列化

```kotlin
fun toJson(value: Any?): String {
    return JsInterop.stringify(jsify(value))
}
```

## 最佳实践

1. **不要在业务代码中直接使用 `js()`**：始终使用 `JsInterop` 提供的方法
2. **添加新方法**：如果需要使用新的 JS API，先在 `JsInterop` 中添加封装
3. **类型转换**：在 `JsInterop` 内部处理类型转换，外部代码使用更安全的 API

## 未来扩展

可以根据需要添加更多 JS API 的封装，例如：

- `setTimeout` / `setInterval`
- `localStorage` / `sessionStorage`
- `fetch` API
- DOM 操作
- 事件监听
