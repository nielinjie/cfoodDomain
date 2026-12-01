# PathFinder 测试文档

## 概述

本文档说明如何测试 `PathFinder` 类，特别是当它返回空值时的调试方法。

## 测试文件

### 1. Kotlin 单元测试
**位置**: `domain-js/src/test/kotlin/xyz/nietongxue/cfood/domain/path/PathFinderTest.kt`

包含以下测试用例：
- ✅ 基本路径查找 - 验证正常情况下的路径生成
- ✅ 终点不可达 - 验证障碍物阻挡时返回空列表
- ✅ 终点在地图外 - 验证边界检查
- ✅ 起点和终点相同 - 验证特殊情况
- ✅ 相邻位置 - 验证短距离路径
- ✅ 对角线移动 - 验证对角线路径优化
- ✅ 复杂障碍物地图 - 验证绕过障碍物的能力
- ✅ 不同启发式算法 - 验证曼哈顿和欧几里得距离

### 2. Kotlin 调试脚本
**位置**: `domain-js/src/test/kotlin/xyz/nietongxue/cfood/domain/path/PathFinderDebug.kt`

一个简单的 `main` 函数，可以直接运行查看 PathFinder 的行为。

### 3. HTML 可视化测试
**位置**: `web-ui/test-pathfinder.html`

一个浏览器端的可视化测试工具，可以直观地看到路径查找结果。

## 运行测试

### 运行 Kotlin 单元测试

```bash
# 进入项目根目录
cd /Users/nielinjie/Projects/cf-domain

# 运行所有 JS 测试
./gradlew :domain-js:jsNodeTest

# 清理后重新运行
./gradlew :domain-js:clean :domain-js:jsNodeTest
```

### 运行调试脚本

由于是 Kotlin/JS 项目，需要先编译然后在 Node.js 中运行：

```bash
# 编译项目
./gradlew :domain-js:jsBrowserDevelopmentWebpack

# 运行调试脚本（需要配置 main 入口）
```

### 运行 HTML 可视化测试

1. 首先确保已构建 domain-js：
```bash
./gradlew :domain-js:jsBrowserProductionWebpack
```

2. 启动 web-ui 开发服务器：
```bash
cd web-ui
npm run dev
```

3. 在浏览器中打开：
```
http://localhost:5173/test-pathfinder.html
```

4. 点击"运行所有测试"按钮查看测试结果

## 常见问题排查

### 问题1: PathFinder 返回空列表

可能原因：
1. **终点不在地图范围内** - 检查 `isWalkable()` 返回值
2. **终点被障碍物阻挡** - 检查地图的 `isWalkable()` 实现
3. **起点和终点之间没有通路** - 检查是否有完整的墙阻挡
4. **坐标超出地图边界** - 确保 x, y 在 [0, width) 和 [0, height) 范围内

调试步骤：
```kotlin
val map = SimpleMap(10, 10)
val pathFinder = PathFinder(map)

// 检查终点是否可达
println("终点是否可通行: ${map.isWalkable(endX, endY)}")

// 尝试寻找路径
val path = pathFinder.findPath(startX, startY, endX, endY)
println("路径长度: ${path.size}")
println("路径内容: $path")
```

### 问题2: 测试未执行

检查 `build.gradle.kts` 中是否正确配置了测试源集：
```kotlin
val jsTest by getting {
    kotlin.srcDir("src/test/kotlin")
    dependencies {
        implementation(kotlin("test-js"))
    }
}
```

### 问题3: 模块加载失败

确保在 HTML 中正确加载了 domain-js：
```html
<script src="/domain-js.js"></script>
```

并检查浏览器控制台是否有错误信息。

## PathFinder 使用说明

### 基本用法

```kotlin
import xyz.nietongxue.cfood.domain.path.PathFinder
import xyz.nietongxue.cfood.domain.map.SimpleMap
import xyz.nietongxue.cfood.domain.location.Position

// 创建地图
val map = SimpleMap(10, 10)

// 创建寻路器（默认不允许对角线）
val pathFinder = PathFinder(map)

// 查找路径
val start = Position(0, 0)
val end = Position(5, 5)
val path = pathFinder.findPath(start, end)

// 检查结果
if (path.isNotEmpty()) {
    println("找到路径: ${path.joinToString(" -> ") { "(${it.x}, ${it.y})" }}")
} else {
    println("无法找到路径")
}
```

### 启用对角线移动

```kotlin
import xyz.nietongxue.cfood.domain.path.Config

val config = Config().apply {
    allowDiagonal = true
}
val pathFinder = PathFinder(map, config)
```

### 使用不同的启发式算法

```kotlin
import xyz.nietongxue.cfood.domain.path.Heuristic

val config = Config().apply {
    heuristic = Heuristic.EUCLIDEAN  // 或 Heuristic.MANHATTAN
}
val pathFinder = PathFinder(map, config)
```

### 自定义地图

```kotlin
import xyz.nietongxue.cfood.domain.map.GameMap

val customMap = object : GameMap {
    override val width: Int = 20
    override val height: Int = 20
    
    override fun isWalkable(x: Int, y: Int): Boolean {
        // 自定义障碍物逻辑
        return x in 0 until width && y in 0 until height 
            && !(x == 5 && y in 3..7)  // 在 x=5 处设置一道墙
    }
}

val pathFinder = PathFinder(customMap)
```

## 预期行为

| 场景 | 预期结果 |
|------|---------|
| 起点到终点有通路 | 返回非空路径列表 |
| 终点不可达（障碍物） | 返回空列表 `[]` |
| 终点在地图外 | 返回空列表 `[]` |
| 起点等于终点 | 返回包含单个点的路径 |
| 相邻位置 | 返回包含两个点的路径 |

## 相关代码

- [PathFinder 实现](../domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/path/path.kt#L72-L150)
- [GameMap 接口](../domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/map/map.kt#L11-L29)
- [Position 类](../domain-js/src/main/kotlin/xyz/nietongxue/cfood/domain/location/location.kt#L11-L15)
