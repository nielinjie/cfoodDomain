# Web UI - Domain-JS 演示项目

这是一个基于 Vite + Vanilla JavaScript 的现代化 Web 演示项目，展示了如何通过 npm 包的方式使用 `domain-js` 模块。

## 📋 功能特性

- ✅ 使用原生 JavaScript (ES6+)
- ✅ Vite 构建工具，极速开发体验
- ✅ 通过 npm 依赖方式集成 Kotlin/JS 导出的模块
- ✅ 现代化的 UI 界面
- ✅ 完整的互操作性示例

## 🚀 运行项目

### 前置条件

确保已经构建了 `domain-js` 模块：

```bash
./gradlew :domain-js:build
```

### 安装依赖

```bash
cd web-ui
npm install
```

### 开发模式（带热重载）

```bash
npm run dev
```

这将在 `http://localhost:8080` 启动开发服务器，并自动打开浏览器。

### 生产构建

```bash
npm run build
```

构建产物将位于 `web-ui/dist/` 目录。

### 预览生产构建

```bash
npm run preview
```

## 📁 项目结构

```
web-ui/
├── package.json              # Node.js 包配置
├── vite.config.js            # Vite 配置
├── index.html                # HTML 入口
├── .gitignore                # Git 忽略配置
└── src/
    └── main.js               # JavaScript 主程序
```

## 🔗 与 domain-js 的集成

在 [package.json](package.json) 中添加了本地文件依赖：

```json
{
  "dependencies": {
    "cf-domain-domain-js": "file:../domain-js/build/dist/js/productionExecutable"
  }
}
```

在 JavaScript 代码中导入和使用：

```javascript
import { DomainJSModule } from 'cf-domain-domain-js'

const module = new DomainJSModule()
console.log(module.version)
module.initialize()
```

## 🎨 界面说明

演示页面包含：

1. **项目信息卡片** - 显示 domain-js 的版本信息
2. **初始化按钮** - 点击后调用 Kotlin 导出的方法
3. **输出区域** - 显示操作结果和日志
4. **代码示例** - 展示如何在 JavaScript 中调用 Kotlin 代码

## 🛠️ 技术栈

- **Vite** - 下一代前端构建工具
- **Vanilla JavaScript (ES6+)** - 原生 JavaScript，无需框架
- **CSS3** - 现代样式和动画

## 📝 注意事项

1. Kotlin 类需要使用 `@JsExport` 注解才能被 JavaScript 调用
2. 实验性 API 需要添加 `@OptIn(ExperimentalJsExport::class)`
3. 确保先构建 `domain-js` 模块：`./gradlew :domain-js:build`
4. 每次修改 `domain-js` 后需要重新构建并执行 `npm install`

## 🔧 常用命令

```bash
# 安装依赖
npm install

# 运行开发服务器
npm run dev

# 生产构建
npm run build

# 预览生产版本
npm run preview

# 清理
rm -rf node_modules dist
```

## 🔄 更新 domain-js

当 `domain-js` 模块更新后：

```bash
# 1. 重新构建 domain-js
./gradlew :domain-js:build

# 2. 重新安装依赖
cd web-ui
npm install

# 3. 重启开发服务器
npm run dev
```

## 📖 相关文档

- [Vite 官方文档](https://vitejs.dev/)
- [Kotlin/JS 官方文档](https://kotlinlang.org/docs/js-overview.html)
- [Kotlin/JS 与 JavaScript 互操作](https://kotlinlang.org/docs/js-to-kotlin-interop.html)
- [Domain-JS 模块](../domain-js/)
