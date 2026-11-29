# Kotlin/JS 互操作性问题完整指南

## 📋 问题总结

在将 Kotlin 代码导出给 JavaScript 使用时，遇到了属性名混淆和类型访问问题。

### 典型症状
- JavaScript 中访问 `world.localMap` 返回 `undefined`
- 对象属性被混淆为 `name_1`, `location_1`, `facilities_1` 等
- 集合无法正确转换为 JavaScript 数组
- 类的构造函数名称无法获取

## ✅ 最终解决方案

### 1. 使用 `@JsExport` 注解（核心方案）

**必须给整个继承链的所有类和接口添加 `@JsExport`**

#### 基础接口
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasId {
    val id: Id
}

@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasName {
    val name: String
}

@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasLocation {
    val location: Location
    fun position(): Position = location.position()
}

@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasSize {
    val size: Size
}

@OptIn(ExperimentalJsExport::class)
@JsExport
interface HasPorts {
    val ports: List<Port>
}
```

#### 领域接口
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
interface Facility : HasId, HasLocation, HasName, HasSize, HasPorts

@OptIn(ExperimentalJsExport::class)
@JsExport
interface Station : Facility

@OptIn(ExperimentalJsExport::class)
@JsExport
interface Staff : Movable, HasId, HasName
```

#### 具体实现类
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
class World(...)

@OptIn(ExperimentalJsExport::class)
@JsExport
class HouseService {
    val facilities: MutableList<Facility> = mutableListOf()
}

@OptIn(ExperimentalJsExport::class)
@JsExport
class StaffService {
    val staff = mutableListOf<Staff>()
}

@OptIn(ExperimentalJsExport::class)
@JsExport
class Stove(...) : Station

@OptIn(ExperimentalJsExport::class)
@JsExport
class Carrier(...) : Staff
```

#### 数据类
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
data class Position(val x: Int, val y: Int)

@OptIn(ExperimentalJsExport::class)
@JsExport
data class Size(val width: Int, val height: Int)

@OptIn(ExperimentalJsExport::class)
@JsExport
data class XY(val x: Int, val y: Int) : Location {
    @kotlin.js.JsName("fromPosition")
    constructor(position: Position) : this(position.x, position.y)
}

@OptIn(ExperimentalJsExport::class)
@JsExport
data class Port(...)
```

### 2. 提供辅助方法返回 JavaScript 数组

**不要直接暴露 Kotlin 集合**

```kotlin
// ❌ 错误的方式
val facilities: MutableList<Facility> = mutableListOf()

// ✅ 正确的方式
fun getFacilities(): Array<dynamic> {
    return facilities.toTypedArray().unsafeCast<Array<dynamic>>()
}

fun getStaffList(): Array<dynamic> {
    return staffService.staff.toTypedArray().unsafeCast<Array<dynamic>>()
}
```

### 3. Secondary Constructor 需要 `@JsName`

```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
data class XY(val x: Int, val y: Int) : Location {
    @kotlin.js.JsName("fromPosition")
    constructor(position: Position) : this(position.x, position.y)
}
```

### 4. 构建配置

在 `build.gradle.kts` 中添加：

```kotlin
kotlin {
    js(IR) {
        browser {
            binaries.executable()
            generateTypeScriptDefinitions()
        }
        
        // 配置编译器选项
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    freeCompilerArgs.addAll(
                        "-Xcontext-parameters",
                        "-opt-in=kotlin.js.ExperimentalJsExport"
                    )
                }
            }
        }
    }
}
```

### 5. 开发模式 vs 生产模式

**开发模式**（推荐用于调试）：
```bash
./gradlew :domain-js:jsBrowserDevelopmentWebpack
```
- ✅ 不会混淆类名和属性名
- ✅ 便于调试和问题排查
- ❌ 文件体积较大

**生产模式**（用于最终发布）：
```bash
./gradlew :domain-js:jsBrowserProductionWebpack
```
- ✅ 代码压缩，文件体积小
- ❌ 即使使用 `@JsExport`，类名仍可能被混淆
- ⚠️ 需要通过辅助方法访问，不能直接依赖 `constructor.name`

**建议**：
- 开发阶段使用**开发模式**
- 生产环境如果需要调试信息，也使用开发模式
- 纯生产环境可以接受混淆，但需要提供完善的辅助方法

## 🔍 调试技巧（已清理）

### 曾经使用的调试方法

1. **检查对象结构**
```javascript
console.log('world 对象:', world)
console.log('world 的键:', Object.keys(world))
```

2. **暴露到全局作用域**
```javascript
window.debugWorld = world
```

3. **尝试多种属性名**
```javascript
const mapObj = world.localMap || world.a6_1 || world['localMap']
```

### 现在的正确做法

直接使用原始属性名（因为 `@JsExport` 保证了属性名不被混淆）：

```javascript
const width = world.localMap.width
const height = world.localMap.height
const facilities = world.getFacilities()
const staffList = world.getStaffList()
```

## 📝 最佳实践清单

- [ ] 所有需要导出的类都添加了 `@JsExport`
- [ ] 整个继承链（接口 → 抽象类 → 实现类）都添加了 `@JsExport`
- [ ] 基础接口（HasId, HasName 等）都添加了 `@JsExport`
- [ ] Secondary constructor 使用了 `@JsName`
- [ ] 提供了辅助方法返回 JavaScript 数组
- [ ] 构建配置中启用了 `ExperimentalJsExport`
- [ ] 使用生产模式 webpack 打包（包含所有依赖）

## ⚠️ 常见陷阱

1. **只给子类添加，忘记父接口** → 属性仍会被混淆
2. **直接暴露 Kotlin 集合** → JavaScript 无法访问
3. **Secondary constructor 没有 `@JsName`** → 编译错误
4. **使用普通编译而非 webpack** → 缺少 kotlin-stdlib 依赖

## 🎯 验证方法

在浏览器控制台运行：

```javascript
const world = window.debugWorld; // 如果启用了调试
console.log('localMap:', world.localMap);
console.log('width:', world.localMap.width);
console.log('facilities:', world.getFacilities());
console.log('staff:', world.getStaffList());
```

应该看到：
- ✅ 属性名保持原名（不是 `a6_1`, `g7_1` 等）
- ✅ 可以正常访问嵌套对象
- ✅ 数组可以正常使用 `.length` 和遍历

## 📚 相关文档

- [Kotlin/JS 官方文档](https://kotlinlang.org/docs/js-export.html)
- [Webpack 打包配置](../domain-js/build.gradle.kts)
- [Web UI 示例](../web-ui/)
