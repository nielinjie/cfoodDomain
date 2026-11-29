# Web-UI 迁移说明

## 概述

Web-UI 项目已从 Kotlin/JS + Gradle 迁移到 **Vanilla JavaScript + Vite**，通过 npm 包依赖的方式使用 domain-js 模块。

## 主要变化

### ❌ 移除的内容
- Kotlin/JS 编译配置
- Gradle 构建脚本 (`build.gradle.kts`)
- Kotlin 源文件 (`src/main/kotlin/Main.kt`)

### ✅ 新增的内容
- `package.json` - Node.js 包管理
- `vite.config.js` - Vite 构建配置
- `src/main.js` - JavaScript 主程序
- `index.html` - HTML 入口页面
- `.gitignore` - Git 忽略配置
- `update-domain-js.sh` - 自动化更新脚本

## 技术栈对比

| 项目 | 之前 | 现在 |
|------|------|------|
| 语言 | Kotlin/JS | Vanilla JavaScript (ES6+) |
| 构建工具 | Gradle + Webpack | Vite |
| 依赖管理 | Gradle project dependency | npm file: dependency |
| 开发服务器 | webpack-dev-server (via Gradle) | Vite Dev Server |
| 热重载 | 支持 | 支持（更快） |

## 工作流程

### 首次设置

```bash
# 1. 构建 domain-js 模块
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:build

# 2. 复制 package.json 并修复
cp domain-js/build/tmp/jsPublicPackageJson/package.json \
   domain-js/build/dist/js/productionExecutable/package.json
sed -i '' 's/"main": "cf-domain-domain-js.js"/"main": "domain-js.js"/' \
    domain-js/build/dist/js/productionExecutable/package.json

# 3. 安装 web-ui 依赖
cd web-ui
npm install

# 4. 启动开发服务器
npm run dev
```

### 日常开发

```bash
# 启动开发服务器（支持热重载）
npm run dev

# 访问 http://localhost:8080/
```

### 更新 domain-js

当修改了 domain-js 模块后：

```bash
# 方式一：使用自动化脚本
npm run update-domain

# 方式二：手动执行
./gradlew :domain-js:build
cp domain-js/build/tmp/jsPublicPackageJson/package.json \
   domain-js/build/dist/js/productionExecutable/package.json
sed -i '' 's/"main": "cf-domain-domain-js.js"/"main": "domain-js.js"/' \
    domain-js/build/dist/js/productionExecutable/package.json
cd web-ui && npm install
```

### 生产构建

```bash
# 构建生产版本
npm run build

# 预览生产构建
npm run preview
```

构建产物位于 `web-ui/dist/` 目录。

## 依赖集成方式

### package.json 配置

```json
{
  "dependencies": {
    "cf-domain-domain-js": "file:../domain-js/build/dist/js/productionExecutable"
  }
}
```

这使用了 npm 的本地文件依赖功能，直接引用 domain-js 的构建输出目录。

### JavaScript 导入

```javascript
import { DomainJSModule } from 'cf-domain-domain-js'

const module = new DomainJSModule()
console.log(module.version)
module.initialize()
```

## 优势

1. **更快的开发体验** - Vite 的冷启动和热更新速度远超 Webpack
2. **更简单的配置** - 无需复杂的 Gradle 配置
3. **原生 JavaScript** - 直接使用标准 ES6+ 语法
4. **更好的调试体验** - 原生 source map 支持
5. **现代化生态** - 可以使用丰富的 npm 生态系统
6. **解耦构建** - domain-js 和 web-ui 可以独立开发和测试

## 注意事项

1. **必须先构建 domain-js** - 在运行 web-ui 之前，确保 domain-js 已构建
2. **更新后需重新安装** - 修改 domain-js 后需要重新运行 `npm install`
3. **端口占用** - Vite 会自动寻找可用端口（8080, 8081, 8082...）
4. **Sourcemap 警告** - domain-js.js.map 可能指向缺失的源文件，不影响功能

## 文件结构

```
web-ui/
├── package.json              # Node.js 包配置
├── vite.config.js            # Vite 配置
├── index.html                # HTML 入口
├── .gitignore                # Git 忽略配置
├── update-domain-js.sh       # 自动化更新脚本
├── MIGRATION.md              # 迁移说明（本文件）
└── src/
    └── main.js               # JavaScript 主程序
```

## 故障排除

### 问题：无法解析 cf-domain-domain-js

**解决方案：**
```bash
# 确保 domain-js 已构建
./gradlew :domain-js:build

# 确保 package.json 存在且正确
ls domain-js/build/dist/js/productionExecutable/package.json

# 重新安装依赖
cd web-ui && rm -rf node_modules package-lock.json && npm install
```

### 问题：端口被占用

**解决方案：**
Vite 会自动尝试下一个可用端口，或者修改 `vite.config.js`：
```javascript
export default defineConfig({
  server: {
    port: 3000,  // 指定其他端口
  }
})
```

### 问题：模块导出格式不正确

**解决方案：**
确保 domain-js 的 Main.kt 使用了正确的注解：
```kotlin
@OptIn(ExperimentalJsExport::class)
@JsExport
class DomainJSModule {
    val version: String = "0.1.0-SNAPSHOT"
    
    fun initialize() {
        println("Initializing Domain JS Module v$version")
    }
}
```

## 相关资源

- [Vite 官方文档](https://vitejs.dev/)
- [Kotlin/JS 互操作](https://kotlinlang.org/docs/js-to-kotlin-interop.html)
- [npm 本地依赖](https://docs.npmjs.com/cli/v9/configuring-npm/package-json#local-paths)
