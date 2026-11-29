# Source Map 调试指南

## 问题修复总结

已修复 domain-js.js 的 source map 不生效的问题。

## 修复内容

### 1. Kotlin/JS 构建配置 (`domain-js/build.gradle.kts`)

- ✅ 添加 `-Xes-long-as-bigint` 编译器参数（解决 Long 类型导出问题）
- ✅ 启用 webpack source map 生成：
  ```kotlin
  commonWebpackConfig {
      sourceMaps = true
  }
  ```

### 2. 构建脚本 (`build-and-deploy-domain-js.sh`)

- ✅ 同时复制 `.js` 和 `.js.map` 文件到 `web-ui/public/`
- ✅ 显示 source map 文件大小信息
- ✅ 验证文件是否存在

### 3. Vite 配置 (`web-ui/vite.config.js`)

- ✅ 启用 build.sourcemap 选项以支持调试

## 验证步骤

### 1. 重新构建 domain-js

```bash
./build-and-deploy-domain-js.sh
```

你应该看到类似输出：
```
📦 生成的文件: .../domain-js.js (140K)
🗺️  Source Map: .../domain-js.js.map (284K)

✅ JS 文件已成功复制到: .../web-ui/public/domain-js.js
✅ Source Map 文件已成功复制到: .../web-ui/public/domain-js.js.map
```

### 2. 启动 web-ui 开发服务器

```bash
cd web-ui
npm run dev
```

### 3. 在浏览器中验证 Source Map

#### Chrome DevTools:

1. 打开开发者工具（F12 或 Cmd+Option+I）
2. 切换到 **Sources** 标签
3. 按 `Cmd+P`（Mac）或 `Ctrl+P`（Windows/Linux）打开文件搜索
4. 输入 Kotlin 源文件名，例如：
   - `world.kt`
   - `routing.kt`
   - `product.kt`
5. 如果能找到原始的 `.kt` 文件并设置断点，说明 source map 工作正常

#### Firefox DevTools:

1. 打开开发者工具（F12 或 Cmd+Option+I）
2. 切换到 **Debugger** 标签
3. 在左侧文件树中查找 `webpack://` 或原始源文件
4. 应该能看到 Kotlin 源代码

### 4. 检查 Network 请求

在 Network 标签中刷新页面，应该能看到：
- `domain-js.js` - 主文件
- `domain-js.js.map` - source map 文件（状态码 200）

## 文件结构

```
web-ui/public/
├── domain-js.js          # 压缩后的 JavaScript (137K)
└── domain-js.js.map      # Source Map 文件 (282K)
```

## Source Map 引用

`domain-js.js` 文件的最后一行包含：
```javascript
//# sourceMappingURL=domain-js.js.map
```

这告诉浏览器去哪里找 source map 文件。

## 常见问题

### Q: Source Map 仍然不工作？

**A:** 检查以下几点：

1. **确认文件存在**：
   ```bash
   ls -lh web-ui/public/domain-js.*
   ```

2. **确认浏览器启用了 Source Map**：
   - Chrome: DevTools → Settings → Preferences → Sources → Enable JavaScript source maps ✓
   - Firefox: DevTools → Settings → Enable Source Maps ✓

3. **清除浏览器缓存**：
   - 硬刷新：Cmd+Shift+R（Mac）或 Ctrl+Shift+R（Windows）

4. **检查 Vite 配置**：
   ```javascript
   build: {
     sourcemap: true,  // 确保此项已启用
   }
   ```

### Q: 为什么生产环境也要 source map？

**A:** 虽然这是生产构建（production build），但：
- 用于本地开发和调试
- 可以选择性地部署 source map（内部使用）
- 不影响性能，只是文件稍大

## 技术细节

### Kotlin/JS Source Map 生成流程

```
Kotlin 源代码 (.kt)
    ↓ (Kotlin Compiler)
JavaScript (.js) + Source Map (.js.map)
    ↓ (Webpack)
打包后的 .js + .js.map
    ↓ (构建脚本)
web-ui/public/
    ↓ (Vite Dev Server)
浏览器加载并解析 source map
```

### 编译器参数说明

- `-Xes-long-as-bigint`: 将 Kotlin `Long` 类型导出为 JavaScript `bigint`，避免复杂对象结构
- `sourceMaps = true`: 启用 webpack source map 生成
- `-opt-in=kotlin.js.ExperimentalJsExport`: 允许使用 `@JsExport` 注解

## 更新记录

- **2026-11-28**: 修复 source map 不生效问题
  - 添加 `-Xes-long-as-bigint` 编译器参数
  - 启用 webpack source map
  - 更新构建脚本以复制 `.map` 文件
  - 启用 Vite sourcemap 选项
