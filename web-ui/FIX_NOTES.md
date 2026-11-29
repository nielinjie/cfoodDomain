# Domain-JS 模块修复说明

## 问题描述

之前遇到的错误：
```
Uncaught Error: Error loading module 'xyz.nietongxue:domain-js'. 
Its dependency 'kotlin-kotlin-stdlib' was not found.
```

这是因为编译后的 JS 文件需要外部的 `kotlin-stdlib` 依赖，但浏览器中没有加载这个依赖。

## 解决方案

使用 **webpack 打包**将所有依赖（包括 `kotlin-kotlin-stdlib`）打包到单个 `domain-js.js` 文件中。

### 关键改动

1. **构建方式改变**
   - 之前：使用 `compileKotlinJs` 生成的文件（需要外部依赖）
   - 现在：使用 `jsBrowserProductionWebpack` 生成的文件（包含所有依赖）

2. **文件位置**
   - 旧路径：`domain-js/build/compileSync/js/main/productionExecutable/kotlin/cf-domain-domain-js.js`
   - 新路径：`domain-js/build/kotlin-webpack/js/productionExecutable/domain-js.js`

3. **文件大小**
   - webpack 打包后的文件约 **40KB**（包含了 kotlin-stdlib 104KB + 业务代码 27KB，经过压缩后为 39.5KB）

## 相关问题

### 1. Product 枚举类型解析错误

**症状**: 点击"初始化 World"时出现错误：
```
🔴 错误类型: _i
📝 错误消息: Product[0]: failed to cast to Product type
```

**原因**: 
1. Kotlin data class 不能直接从动态对象强制转换
2. 枚举类型 `ProductType` 需要从字符串手动转换

**解决**: 重写 `setupProducts` 方法，手动解析每个字段并转换枚举：

```kotlin
// 旧代码（不工作）
val products = productsArray.map { it as Product }

// 新代码（工作）
val products = productsArray.mapIndexed { index, item ->
    val id = item["id"] as? String ?: ...
    val name = item["name"] as? String ?: ...
    val code = item["code"] as? String ?: ...
    val typeStr = item["type"] as? String ?: ...
    
    // 将字符串转换为枚举
    val type = when (typeStr) {
        "FINISHED" -> ProductType.FINISHED
        "INTERMEDIATE" -> ProductType.INTERMEDIATE
        "RAW" -> ProductType.RAW
        else -> throw IllegalArgumentException(...)
    }
    
    Product(id = id, name = name, code = code, type = type)
}
```

**现在的错误消息示例**:
```
❌ Product[0] (鸡蛋): invalid type 'INVALID', 
   must be one of [FINISHED, INTERMEDIATE, RAW]
```

### 3. Routing 和 BOM 复杂对象解析错误

**症状**: `Failed to parse products.json: undefined`

**原因**: 
- `Routing` 包含嵌套的 `RoutingLine` 和 `RoutingOperation` 对象
- `BOM` 包含嵌套的 `BOMLine` 和 `Version` 对象
- 这些都不能直接从动态对象强制转换

**解决**: 完全重写解析逻辑，手动构建所有嵌套对象：

```kotlin
// Routing 解析（简化）
val routings = routingsArray.mapIndexed { index, item ->
    val id = item["id"] as? String
    val productId = item["productId"] as? String
    
    // 解析嵌套的 lines
    val lines = linesArray.mapIndexed { lineIndex, lineItem ->
        // 解析 operation
        val operation = RoutingOperation(
            id = opRaw["id"],
            code = opRaw["code"],
            name = opRaw["name"],
            time = Duration.ofSeconds(opRaw["time"]),
            productId = opRaw["productId"],
            actionDescription = opRaw["actionDescription"]
        )
        
        RoutingLine(id = ..., operation = operation, quantity = ...)
    }
    
    Routing(id = id, productId = productId, lines = lines)
}

// BOM 解析（简化）
val boms = bomsArray.mapIndexed { index, item ->
    val id = item["id"] as? String
    val productId = item["productId"] as? String
    
    // 解析嵌套的 lines
    val lines = linesArray.mapIndexed { lineIndex, lineItem ->
        BOMLine(
            id = lineItem["id"],
            componentId = lineItem["componentId"],
            quantity = lineItem["quantity"]
        )
    }
    
    // 解析 version
    val version = Version(item["version"]["version"] ?: 0)
    
    BOM(id = id, productId = productId, lines = lines, version = version)
}
```

**关键要点**:
1. ✅ 简单类型（String, Int）可直接用 `as` 转换
2. ✅ data class 必须手动构建每个字段
3. ✅ 枚举类型需要从字符串转换
4. ✅ 嵌套对象需要递归解析
5. ✅ 数组中的对象也需要逐个解析

### 2. setupMap JSON 解析错误

**症状**: 点击"初始化 World"按钮时出现运行时错误

**原因**: `setupMap` 方法尝试直接将动态对象转换为 data class，在 Kotlin/JS 中不起作用

**解决**: 重写 `setupMap` 方法，手动从动态对象中提取数据并构建 `WorldDeclare`

```kotlin
// 旧代码（不工作）
val world = JsonUtils.fromJson(json) as WorldDeclare

// 新代码（工作）
val tree = JsonUtils.parseJson(json)
val mapData = tree["map"]
val width = mapData["width"] as Int
val height = mapData["height"] as Int
// ... 逐个字段解析
```

## 使用方法

### 方式一：手动更新

```bash
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:jsBrowserProductionWebpack -x kotlinStoreYarnLock
cp domain-js/build/kotlin-webpack/js/productionExecutable/domain-js.js web-ui/public/domain-js.js
```

### 方式二：使用脚本（推荐）

```bash
cd /Users/nielinjie/Projects/cf-domain/web-ui
bash update-domain-js.sh
```

## 验证是否成功

启动 web-ui 开发服务器后，打开浏览器控制台，应该看到：

```
✅ DomainJSModule 已加载
✅ World 实例创建成功
```

而不再是之前的 "kotlin-kotlin-stdlib was not found" 错误。

## 技术细节

### Webpack 配置

在 `domain-js/build.gradle.kts` 中：
- 使用 `browser { binaries.executable() }` 启用浏览器打包
- Webpack 自动将所有依赖（kotlin-stdlib + 业务代码）打包到单个 UMD 格式文件
- UMD 格式兼容浏览器全局变量和 CommonJS/AMD 模块系统

### 输出文件结构

打包后的 `domain-js.js` 包含：
1. Webpack 模块加载器
2. Kotlin 标准库 (`kotlin-kotlin-stdlib.js`, 104KB)
3. 业务代码 (`cf-domain-domain-js.js`, 27KB)
4. 模块导出逻辑

所有代码都被压缩并合并到一个文件中，无需额外加载任何依赖。

## 注意事项

1. **必须使用 webpack 版本**：普通编译版本不包含依赖
2. **文件大小**：虽然包含了所有依赖，但经过压缩后只有 ~40KB
3. **性能影响**：首次加载稍慢，但后续可以使用浏览器缓存

## 相关文件

- [update-domain-js.sh](file:///Users/nielinjie/Projects/cf-domain/web-ui/update-domain-js.sh) - 自动化更新脚本
- [SIMULATION.md](file:///Users/nielinjie/Projects/cf-domain/web-ui/SIMULATION.md) - 完整使用说明
- [USAGE.md](file:///Users/nielinjie/Projects/cf-domain/domain-js/USAGE.md) - JavaScript API 文档
