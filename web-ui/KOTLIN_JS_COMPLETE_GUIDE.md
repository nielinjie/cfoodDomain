# Kotlin/JS 互操作性完整指南

## 📋 问题汇总

在将 Kotlin 代码导出给 JavaScript 使用时，遇到了一系列系统性问题。本文档记录所有问题和解决方案。

---

## 🔑 核心原则

### 1. @JsExport 是必须的

**任何需要在 JavaScript 中访问的类、接口、枚举都必须添加 `@JsExport`**

```kotlin
// ❌ 不工作 - JavaScript 无法访问
class ProductService {
    val products = mutableListOf<Product>()
}

// ✅ 工作 - JavaScript 可以访问
@OptIn(ExperimentalJsExport::class)
@JsExport
class ProductService {
    val products = mutableListOf<Product>()
}
```

### 2. 整个继承链都需要 @JsExport

**如果父类/接口没有 @JsExport，子类属性仍会被混淆**

```kotlin
// 基础接口
@JsExport interface HasId { val id: String }
@JsExport interface HasName { val name: String }

// 领域接口
@JsExport interface Facility : HasId, HasName

// 具体实现
@JsExport class Stove(...) : Facility
```

### 3. Kotlin 集合 ≠ JavaScript 数组

**Kotlin ArrayList 需要特殊处理才能在 JS 中使用**

```javascript
// ❌ 不工作 - Kotlin ArrayList 没有 JS 数组方法
const products = world.productService.products
products.find(p => p.type === 'FINISHED')  // Error!

// ✅ 工作 - 通过 array_1 访问内部数组
const productsRaw = world.productService.products
const products = productsRaw.array_1 ? Array.from(productsRaw.array_1) : []
products.find(p => p.type === 'FINISHED')  // OK!
```

---

## 🎯 常见问题模式

### 问题 1: 属性名被混淆

**症状**: `world.localMap` → `undefined`, 实际是 `world.g7_1`

**原因**: 没有添加 `@JsExport`，生产模式会混淆属性名

**解决**: 
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
class World(val localMap: GameMap?)
```

### 问题 2: 构造函数名冲突

**症状**: `Maximum call stack size exceeded` (无限递归)

**原因**: 方法名与导入的全局函数同名

```kotlin
// ❌ 错误 - 递归调用自己
fun createOrderLine(...) = createOrderLine(...)

// ✅ 正确 - 使用完全限定名
fun createOrderLine(...) = xyz.nietongxue.cfood.domain.order.createOrderLine(...)
```

### 问题 3: Kotlin 枚举在 JS 中是对象

**症状**: `product.type === 'FINISHED'` 返回 false

**原因**: Kotlin 枚举在 JS 中是对象 `{name_1: 'FINISHED', ordinal_1: 0}`

**解决**:
```javascript
// ❌ 不工作
if (product.type === 'FINISHED')

// ✅ 工作
const typeName = product.type.name_1
if (typeName === 'FINISHED')
```

### 问题 4: JavaScript Number 没有 .toInt()

**症状**: `TypeError: d.getFullYear(...).toInt is not a function`

**原因**: Kotlin/JS 中 JavaScript Number 自动转换为 Int，不需要 `.toInt()`

**解决**:
```kotlin
// ❌ 错误
year = d.getFullYear().toInt()

// ✅ 正确
year = d.getFullYear()
```

### 问题 5: companion object 方法不能 @JsExport

**症状**: `'@JsExport' is only allowed on top-level declarations`

**原因**: `@JsExport` 只能用在顶层声明

**解决**: 使用全局函数而非 companion object 方法
```kotlin
// ❌ 不工作
class Order {
    companion object {
        @JsExport
        fun create(...): Order { ... }
    }
}

// ✅ 工作
class Order(...)
@JsExport
fun createOrder(...): Order { ... }
```

### 问题 6: LocalDateTime 构造函数参数

**症状**: `No value passed for parameter 'month'`

**原因**: 所有参数都有默认值，但 Kotlin 要求命名参数

**解决**: 使用工厂方法
```kotlin
// ❌ 复杂
LocalDateTime(year = 2026, month = 11, day = 26)

// ✅ 简单
LocalDateTime.now()
```

---

## 📦 完整的 @JsExport 清单

### 已添加 @JsExport 的类和接口

#### 基础层
- [x] `HasId` interface
- [x] `HasName` interface
- [x] `HasLocation` interface
- [x] `HasSize` interface
- [x] `HasPorts` interface

#### 位置相关
- [x] `Position` data class
- [x] `Size` data class
- [x] `XY` data class
- [x] `Port` data class

#### 设施相关
- [x] `Facility` interface
- [x] `Station` interface
- [x] `Stove` class
- [x] `Counter` class
- [x] `HouseService` class

#### 员工相关
- [x] `Staff` interface
- [x] `Carrier` class
- [x] `StaffService` class

#### 产品相关
- [x] `ProductType` enum
- [x] `Product` data class
- [x] `ProductService` class

#### 订单相关
- [x] `OrderState` sealed class
- [x] `OrderLine` class
- [x] `Order` class
- [x] `OrderService` class
- [x] `createOrderLine()` function
- [x] `createOrder()` function

#### 日志相关
- [x] `LogLevel` enum
- [x] `LogRecord` data class
- [x] `ActionLogging` object

#### 世界相关
- [x] `World` class
- [x] `GameMap` interface
- [x] `SimpleMap` class
- [x] `WorldDeclare` data class
- [x] `GameMapDeclare` data class
- [x] `StationDeclare` data class
- [x] `StaffDeclare` data class
- [x] `LocationDeclare` data class
- [x] `PortDeclare` data class

---

## 🔧 JavaScript 访问模式

### 访问普通属性
```javascript
// 直接访问（已添加 @JsExport）
const width = world.localMap.width
const height = world.localMap.height
```

### 访问 Kotlin List/ArrayList
```javascript
// 通过 array_1 访问内部数组
const productsRaw = world.productService.products
const products = productsRaw.array_1 ? Array.from(productsRaw.array_1) : []
```

### 访问枚举值
```javascript
// 通过 name_1 获取枚举名称
const typeValue = product.type
const typeName = typeValue.name_1  // "FINISHED"
```

### 调用方法
```javascript
// 直接调用（已添加 @JsExport）
world.orderService.accept(order)

// 工厂函数（通过 DomainJSModule）
const orderLine = domainModule.createOrderLine(code, 1)
const order = domainModule.createOrder(id, [orderLine], new Date())
```

---

## 🚀 开发流程

### 1. 添加新类时
```kotlin
// 模板
package xyz.nietongxue.cfood.domain.xxx

import kotlin.js.ExperimentalJsExport
import kotlin.js.JsExport

@OptIn(ExperimentalJsExport::class)
@JsExport
class MyClass {
    // 你的代码
}
```

### 2. 需要工厂函数时
```kotlin
// 在类的文件中添加
@JsExport
fun createMyClass(...): MyClass {
    return MyClass(...)
}

// 在 Main.kt 的 DomainJSModule 中添加包装
@Suppress("UNUSED")
fun createMyClass(...): dynamic {
    return xyz.nietongxue.cfood.domain.xxx.createMyClass(...).unsafeCast<dynamic>()
}
```

### 3. 编译和测试
```bash
# 开发模式（不混淆，便于调试）
./gradlew :domain-js:jsBrowserDevelopmentWebpack

# 生产模式（压缩，文件小）
./gradlew :domain-js:jsBrowserProductionWebpack
```

---

## ⚠️ 常见陷阱速查表

| 问题 | 症状 | 解决方案 |
|------|------|----------|
| 忘记 @JsExport | 属性名被混淆 | 添加 @JsExport |
| 继承链不完整 | 父类属性被混淆 | 给所有父类/接口添加 |
| Kotlin 集合 | 没有 find/map/filter | 通过 array_1 转换 |
| 枚举比较 | 总是返回 false | 使用 name_1 属性 |
| .toInt() 调用 | TypeError | 删除 .toInt() |
| 同名函数 | 无限递归 | 使用完全限定名 |
| companion object | 编译错误 | 改用顶层函数 |

---

## 📚 参考资源

- [Kotlin/JS 官方文档](https://kotlinlang.org/docs/js-export.html)
- [Kotlin/JS 互操作性](https://kotlinlang.org/docs/type-mapping-for-js.html)
- [项目实战经验](./KOTLIN_JS_INTEROP_GUIDE.md)

---

## 🎓 学习要点

1. **始终添加 @JsExport** - 这是第一原则
2. **检查继承链** - 确保所有父类都添加了
3. **集合要转换** - Kotlin ArrayList → JS Array
4. **枚举是对象** - 访问 name_1 属性
5. **避免 .toInt()** - JS Number 自动转换
6. **注意命名冲突** - 使用完全限定名
7. **使用开发模式调试** - 属性名不被混淆

---

*最后更新: 2026-11-26*
*作者: AI Assistant*
