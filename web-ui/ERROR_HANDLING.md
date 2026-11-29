# World 容错性改进说明

## 概述

为了提高 World 类的健壮性和用户体验，我们大幅改进了错误处理和验证机制。现在系统会在数据加载和解析过程中进行全面的验证，并在出现问题时提供清晰、详细的错误消息。

## 主要改进

### 1. **setupMap 方法的增强**

#### ✅ 验证内容

- **JSON 结构验证**
  - 检查根对象是否存在
  - 验证必需字段：`map`, `stations`, `staffs`
  - 验证字段类型正确（数组、对象等）

- **地图数据验证**
  - `map.width` 和 `map.height` 必须是正整数
  - 提供清晰的维度错误提示

- **工作站（Stations）验证**
  - ✓ 必需字段：`name`, `type`, `location`, `size`, `ports`
  - ✓ `type` 必须是有效值：`Stove`, `Counter`, `Storage`
  - ✓ `location.x/y` 必须是整数
  - ✓ `size.width/height` 必须是正整数
  - ✓ `ports` 必须是数组
  - ✓ 端口必须有 `name` 字段
  - ✓ 工作站名称必须唯一

- **员工（Staffs）验证**
  - ✓ 必需字段：`name`, `type`, `location`
  - ✓ `type` 必须是有效值：`Carrier`, `Waiter`
  - ✓ `location.x/y` 必须是整数
  - ✓ 员工名称必须唯一

#### 📝 错误消息示例

```
❌ 初始化失败!
━━━━━━━━━━━━━━━━━━━━━━━
🔴 错误类型: IllegalArgumentException
📝 错误消息: Station[1] (counter): invalid type 'InvalidType', must be one of [Stove, Counter, Storage]
━━━━━━━━━━━━━━━━━━━━━━━

💡 提示: 请检查 JSON 文件格式是否正确
```

```
❌ 初始化失败!
━━━━━━━━━━━━━━━━━━━━━━━
🔴 错误类型: IllegalArgumentException
📝 错误消息: Duplicate station names found: main, counter
━━━━━━━━━━━━━━━━━━━━━━━
```

### 2. **setupProducts 方法的增强**

#### ✅ 验证内容

- **JSON 结构验证**
  - 检查根对象是否存在
  - 验证必需字段：`products`, `routings`, `boms`
  - 验证字段类型为数组

- **数据类型验证**
  - 每个元素都能正确转换为目标类型
  - 提供索引位置便于定位问题

#### 📝 错误消息示例

```
❌ 初始化失败!
━━━━━━━━━━━━━━━━━━━━━━━
🔴 错误类型: IllegalArgumentException
📝 错误消息: Invalid products.json: missing 'products' field
━━━━━━━━━━━━━━━━━━━━━━━
```

```
❌ 初始化失败!
━━━━━━━━━━━━━━━━━━━━━━━
🔴 错误类型: IllegalArgumentException
📝 错误消息: Product[3]: failed to cast to Product type
━━━━━━━━━━━━━━━━━━━━━━━
```

### 3. **Web UI 错误显示优化**

#### ✨ 新增功能

- **详细错误信息展示**
  - 错误类型（Error Name）
  - 错误消息（Error Message）
  - 调用堆栈（前 3 行）
  
- **HTTP 请求验证**
  - 检查文件加载状态
  - 显示 HTTP 状态码
  
- **文件大小显示**
  - 确认配置文件正确加载
  
- **设施和员工列表**
  - 成功加载后显示详细信息
  - 便于验证配置是否正确

#### 📊 成功加载示例

```
✅ 配置文件加载成功
   - map.json: 1024 bytes
   - products.json: 2048 bytes
✅ World 创建成功
📍 地图大小: 20 x 20
🏪 设施数量: 2
👥 员工数量: 2

📋 设施列表:
   - main (Stove) @ (5, 5)
   - counter (Counter) @ (0, 0)

👤 员工列表:
   - Barry (Carrier) @ (0, 0)
   - Alice (Waiter) @ (0, 0)

💡 点击"启动仿真"开始运行
```

## 错误分类

### 1. 配置错误（Configuration Errors）

**原因**: JSON 格式不正确或缺少必需字段

**示例**:
```javascript
// 缺少必需字段
{
  "stations": [],
  // 缺少 "map" 和 "staffs"
}
```

**错误消息**: `Invalid map.json: missing 'map' field`

### 2. 类型错误（Type Errors）

**原因**: 字段类型不匹配

**示例**:
```json
{
  "map": {
    "width": "twenty",  // 应该是整数，不是字符串
    "height": 20
  }
}
```

**错误消息**: `Invalid map.json: 'map.width' must be an integer`

### 3. 值域错误（Value Range Errors）

**原因**: 数值不在有效范围内

**示例**:
```json
{
  "map": {
    "width": -10,  // 必须是正数
    "height": 20
  }
}
```

**错误消息**: `Invalid map.json: map dimensions must be positive, got -10x20`

### 4. 枚举错误（Enum Errors）

**原因**: 使用了无效的类型值

**示例**:
```json
{
  "stations": [{
    "name": "oven",
    "type": "Oven"  // 无效类型，应该是 Stove
  }]
}
```

**错误消息**: `Station[0] (oven): invalid type 'Oven', must be one of [Stove, Counter, Storage]`

### 5. 唯一性错误（Uniqueness Errors）

**原因**: 存在重复的名称

**示例**:
```json
{
  "stations": [
    {"name": "main", ...},
    {"name": "main", ...}  // 重复名称
  ]
}
```

**错误消息**: `Duplicate station names found: main`

## 最佳实践

### 1. 编写配置文件时

- ✅ 始终包含所有必需字段
- ✅ 使用正确的数据类型（整数、字符串、数组）
- ✅ 确保名称唯一
- ✅ 使用有效的类型值
- ✅ 保持数值在合理范围内

### 2. 调试错误时

- 🔍 仔细阅读错误消息，它指出了具体问题
- 🔍 注意错误中的索引位置（如 `Station[3]`）
- 🔍 查看调用堆栈定位问题源头
- 🔍 使用浏览器开发者工具查看详细日志

### 3. 常见错误排查

| 错误消息 | 可能原因 | 解决方法 |
|---------|---------|---------|
| `missing 'map' field` | JSON 缺少 map 字段 | 添加 `"map": {"width": 20, "height": 20}` |
| `must be an integer` | 类型错误 | 将字符串改为数字，如 `"20"` → `20` |
| `must be positive` | 负数或零 | 使用正数 |
| `invalid type` | 类型值错误 | 使用文档中列出的有效类型 |
| `Duplicate ... names` | 名称重复 | 确保所有设施/员工名称唯一 |
| `must be an array` | 类型错误 | 使用数组 `[]` 而不是对象 `{}` |

## 技术实现

### Kotlin/JS 错误处理模式

```kotlin
try {
    // 解析逻辑
    val data = json["field"] as? Type
        ?: throw IllegalArgumentException("Clear error message")
} catch (e: IllegalArgumentException) {
    throw e  // 重新抛出已知错误
} catch (e: Exception) {
    throw IllegalArgumentException("Failed to parse: ${e.message}", e)
}
```

### JavaScript 错误捕获

```javascript
try {
    world = domainModule.loadWorldFromJson(mapJson, productsJson)
} catch (error) {
    // 显示错误类型
    console.error('错误类型:', error.name)
    // 显示错误消息
    console.error('错误消息:', error.message)
    // 显示调用堆栈
    console.error('调用堆栈:', error.stack)
}
```

## 相关文件

- [world.kt](file:///Users/nielinjie/Projects/cf-domain/domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/world/world.kt) - World 类实现（第 133-310 行）
- [main.js](file:///Users/nielinjie/Projects/cf-domain/web-ui/src/main.js) - Web UI 错误处理（第 60-145 行）
- [FIX_NOTES.md](file:///Users/nielinjie/Projects/cf-domain/web-ui/FIX_NOTES.md) - 历史问题修复记录

## 总结

通过以下改进，World 类现在具有更强的容错能力：

1. ✅ **全面的输入验证** - 在解析前检查所有数据
2. ✅ **清晰的错误消息** - 明确指出问题和位置
3. ✅ **友好的用户界面** - 在 Web UI 中显示详细错误
4. ✅ **结构化错误处理** - 区分不同类型的错误
5. ✅ **调试支持** - 提供调用堆栈和上下文信息

这使得开发和调试变得更加容易，用户可以快速定位和修复配置问题。
