# JavaScript 安全性改进说明

## 问题描述

在 Web UI 中访问 Kotlin/JS 导出的对象时，遇到了以下错误：

```
🔴 错误类型: TypeError
📝 错误消息: Cannot read properties of undefined (reading 'width')
```

## 根本原因

Kotlin/JS 导出的对象与原生 JavaScript 对象存在互操作性问题：

1. **null vs undefined** - Kotlin 的 `null` 在 JS 中可能变成 `undefined`
2. **属性访问** - 直接访问嵌套属性可能导致 undefined 错误
3. **数组转换** - Kotlin 集合转换为 JS 数组可能失败
4. **方法调用** - 某些 Kotlin 方法在 JS 中可能不可用

## 解决方案

### 1. **使用可选链操作符 (Optional Chaining)**

```javascript
// ❌ 不安全 - 如果 localMap 是 null/undefined 会报错
addOutputLine(outputDiv, `📍 地图大小: ${world.localMap.width} x ${world.localMap.height}`)

// ✅ 安全 - 使用可选链
if (world.localMap) {
  addOutputLine(outputDiv, `📍 地图大小: ${world.localMap.width} x ${world.localMap.height}`)
} else {
  addOutputLine(outputDiv, '⚠️ 警告: localMap 未初始化')
}
```

### 2. **使用空值合并运算符 (Nullish Coalescing)**

```javascript
// ❌ 不安全
const size = world.houseService.facilities.size

// ✅ 安全 - 提供默认值
const size = world.houseService?.facilities?.size ?? 0
```

### 3. **使用 try-catch 包裹不确定操作**

```javascript
// ✅ 防御性编程
try {
  const facilities = Array.from(world.houseService.facilities || [])
  if (facilities.length > 0) {
    // 处理设施列表...
  }
} catch (e) {
  addOutputLine(outputDiv, '⚠️ 无法加载设施列表')
}
```

### 4. **安全访问嵌套属性**

```javascript
// ❌ 不安全
const locX = f.location.x

// ✅ 安全 - 逐层检查
const locX = f.location?.x ?? '?'
```

### 5. **处理构造函数名称**

```javascript
// ❌ 可能失败
const className = f.constructor.name

// ✅ 安全
const className = f.constructor?.name || 'Unknown'
```

## 改进的代码示例

### 初始化 World

```javascript
// 创建 World 并加载配置
world = domainModule.loadWorldFromJson(mapJson, productsJson)

addOutputLine(outputDiv, '✅ World 创建成功')

// 安全检查 localMap
if (world.localMap) {
  addOutputLine(outputDiv, `📍 地图大小: ${world.localMap.width} x ${world.localMap.height}`)
} else {
  addOutputLine(outputDiv, '⚠️ 警告: localMap 未初始化（请检查 map.json 格式）')
}

// 安全访问 facilities 和 staff
try {
  const facilitiesSize = world.houseService?.facilities?.size ?? 0
  const staffSize = world.staffService?.staff?.size ?? 0
  addOutputLine(outputDiv, `🏪 设施数量: ${facilitiesSize}`)
  addOutputLine(outputDiv, `👥 员工数量: ${staffSize}`)
} catch (e) {
  addOutputLine(outputDiv, '⚠️ 警告: 无法访问服务数据')
}

// 列出所有设施
try {
  const facilities = Array.from(world.houseService.facilities || [])
  if (facilities.length > 0) {
    addOutputLine(outputDiv, `\n📋 设施列表:`)
    facilities.forEach(f => {
      const locX = f.location?.x ?? '?'
      const locY = f.location?.y ?? '?'
      addOutputLine(outputDiv, `   - ${f.name} (${f.constructor?.name || 'Unknown'}) @ (${locX}, ${locY})`)
    })
  }
} catch (e) {
  addOutputLine(outputDiv, '⚠️ 无法加载设施列表')
}
```

### Tick 循环中的安全访问

```javascript
// 每 10 次 tick 输出一次日志
if (tickCount % 10 === 0) {
  try {
    const facilitiesSize = world.houseService?.facilities?.size ?? 0
    const staffSize = world.staffService?.staff?.size ?? 0
    addOutputLine(outputDiv, `⏱️  Tick #${tickCount} - 设施: ${facilitiesSize}, 员工: ${staffSize}`)
  } catch (e) {
    addOutputLine(outputDiv, `⏱️  Tick #${tickCount}`)
  }
}
```

## JavaScript 现代特性

### 1. 可选链操作符 `?.` (ES2020)

```javascript
// 如果任一环节是 null/undefined，表达式短路返回 undefined
obj?.prop           // obj.prop 或 undefined
obj?.[expr]         // obj[expr] 或 undefined
func?.(args)        // func(args) 或 undefined
```

### 2. 空值合并运算符 `??` (ES2020)

```javascript
// 仅在左侧是 null 或 undefined 时使用右侧默认值
null ?? 'default'      // 'default'
undefined ?? 'default' // 'default'
0 ?? 'default'         // 0 (不是 'default')
'' ?? 'default'        // '' (不是 'default')
```

### 3. 与传统 `||` 的区别

```javascript
// ❌ || 会将 0, '', false 视为 falsy
const size = obj.size || 0  // 如果 size 是 0，会得到 0 而非预期的 0

// ✅ ?? 只检查 null/undefined
const size = obj.size ?? 0  // 如果 size 是 0，正确得到 0
```

## Kotlin/JS 互操作注意事项

### 1. 集合转换

```kotlin
// Kotlin
val list = mutableListOf<String>()
```

```javascript
// JavaScript - 可能需要转换
const arr = Array.from(kotlinList || [])
```

### 2. 枚举访问

```kotlin
// Kotlin
enum class Type { A, B, C }
```

```javascript
// JavaScript - 枚举可能以不同形式存在
const type = obj.type  // 可能是字符串或枚举对象
```

### 3. Data Class 属性

```kotlin
// Kotlin
data class Person(val name: String, val age: Int)
```

```javascript
// JavaScript - 属性访问通常正常，但需要防御性检查
const name = person?.name ?? 'Unknown'
const age = person?.age ?? 0
```

## 最佳实践总结

### ✅ 推荐做法

1. **总是检查可能为空的值**
   ```javascript
   if (obj.prop) { /* 使用 obj.prop */ }
   ```

2. **使用可选链访问嵌套属性**
   ```javascript
   obj?.a?.b?.c ?? defaultValue
   ```

3. **提供合理的默认值**
   ```javascript
   value ?? fallback
   ```

4. **用 try-catch 包裹不确定的操作**
   ```javascript
   try {
     // 可能失败的操作
   } catch (e) {
     // 优雅降级
   }
   ```

5. **验证外部数据**
   ```javascript
   if (!data || typeof data !== 'object') {
     throw new Error('Invalid data')
   }
   ```

### ❌ 避免的做法

1. **直接访问可能为空的属性**
   ```javascript
   // ❌ 危险
   world.localMap.width
   ```

2. **假设所有属性都存在**
   ```javascript
   // ❌ 危险
   facility.constructor.name
   ```

3. **忽略错误处理**
   ```javascript
   // ❌ 危险
   Array.from(maybeNotArray)  // 如果 maybeNotArray 不是 iterable 会失败
   ```

## 相关文件

- [main.js](file:///Users/nielinjie/Projects/cf-domain/web-ui/src/main.js) - 已应用所有安全改进
- [FIX_NOTES.md](file:///Users/nielinjie/Projects/cf-domain/web-ui/FIX_NOTES.md) - 历史问题修复记录
- [ERROR_HANDLING.md](file:///Users/nielinjie/Projects/cf-domain/web-ui/ERROR_HANDLING.md) - Kotlin 端错误处理

## 参考资源

- [MDN: Optional chaining (?.)](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Operators/Optional_chaining)
- [MDN: Nullish coalescing operator (??)](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Reference/Operators/Nullish_coalescing)
- [Kotlin/JS Interop](https://kotlinlang.org/docs/js-to-kotlin-interop.html)
