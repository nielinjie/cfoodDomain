# Web-UI 快速启动指南

## 🚀 5分钟快速开始

### 前置条件

确保已安装：
- Node.js (>= 18)
- npm (>= 9)
- Java JDK (用于构建 domain-js)

### 步骤 1: 构建 domain-js

```bash
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:build
```

### 步骤 2: 准备 domain-js 包

```bash
# 复制 package.json
cp domain-js/build/tmp/jsPublicPackageJson/package.json \
   domain-js/build/dist/js/productionExecutable/package.json

# 修复主文件引用
sed -i '' 's/"main": "cf-domain-domain-js.js"/"main": "domain-js.js"/' \
    domain-js/build/dist/js/productionExecutable/package.json
```

### 步骤 3: 安装 web-ui 依赖

```bash
cd web-ui
npm install
```

### 步骤 4: 启动开发服务器

```bash
npm run dev
```

浏览器会自动打开 [http://localhost:8080](http://localhost:8080)（或下一个可用端口）。

## 🎯 常用命令

```bash
# 开发模式（带热重载）
npm run dev

# 生产构建
npm run build

# 预览生产版本
npm run preview

# 更新 domain-js 模块
npm run update-domain
```

## 📝 修改代码

### 修改 web-ui

编辑 `src/main.js`，保存后浏览器会自动刷新。

### 修改 domain-js

1. 修改 `domain-js/src/main/kotlin/Main.kt`
2. 运行 `npm run update-domain`
3. 刷新浏览器

## 🎨 界面预览

页面包含：
- **项目信息卡片** - 显示 domain-js 版本
- **初始化按钮** - 测试 Kotlin/JS 模块调用
- **输出区域** - 显示操作结果
- **代码示例** - JavaScript 调用 Kotlin 的示例

## ⚡ 性能优势

相比之前的 Kotlin/JS + Webpack 方案：

| 指标 | 之前 | 现在 | 提升 |
|------|------|------|------|
| 冷启动时间 | ~10s | <1s | **10x+** |
| 热更新时间 | ~3s | <100ms | **30x+** |
| 配置复杂度 | 高 | 低 | **简单** |
| 依赖管理 | Gradle | npm | **现代** |

## 🔧 故障排除

### 端口被占用

Vite 会自动尝试下一个端口：8080 → 8081 → 8082...

如需指定端口，编辑 `vite.config.js`：
```javascript
server: {
  port: 3000
}
```

### 无法找到 domain-js

```bash
# 重新构建 domain-js
./gradlew :domain-js:build

# 重新安装依赖
cd web-ui && npm install
```

### 模块导入错误

确保 `domain-js/build/dist/js/productionExecutable/package.json` 存在且 `main` 字段指向 `domain-js.js`。

## 📚 更多信息

- [完整迁移文档](MIGRATION.md)
- [Vite 官方文档](https://vitejs.dev/)
- [Kotlin/JS 文档](https://kotlinlang.org/docs/js-overview.html)

## ✨ 下一步

1. 查看 [src/main.js](src/main.js) 了解如何导入和使用 domain-js
2. 查看 [index.html](index.html) 了解页面结构
3. 修改代码体验 Vite 的热重载速度

---

**享受极速开发体验！** 🎉
