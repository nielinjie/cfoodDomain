# Web-UI 仿真演示

## 功能说明

Web-UI 提供了一个可视化的界面来演示 Domain-JS 的仿真功能：

1. **初始化 World** - 加载 map.json 和 products.json 配置
2. **启动仿真** - 开始执行 tick 循环（每 100ms 一次）
3. **实时监控** - 显示运行状态和 tick 计数
4. **日志输出** - 实时显示仿真日志

## 启动步骤

### 1. 确保 domain-js 已编译

```bash
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:compileKotlinJs
```

### 2. 更新 domain-js.js 文件

```bash
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:jsBrowserProductionWebpack -x kotlinStoreYarnLock
cp domain-js/build/kotlin-webpack/js/productionExecutable/domain-js.js web-ui/public/domain-js.js
```

**注意**: 必须使用 webpack 打包版本，它包含了所有依赖（包括 kotlin-stdlib）。

### 3. 启动开发服务器

```bash
cd web-ui
npm run dev
```

### 4. 访问页面

打开浏览器访问：`http://localhost:5173`

## 使用流程

1. **点击"初始化 World"**
   - 系统会加载 `src/map.json` 和 `src/products.json`
   - 创建 World 实例并配置地图、产品、工艺路线等
   - 显示设施数量和员工数量

2. **点击"启动仿真"**
   - 开始执行 tick 循环
   - 每 100ms 调用一次 `world.tick()`
   - 实时更新 tick 计数
   - 每 10 个 tick 输出一次摘要日志

3. **点击"停止仿真"**
   - 暂停 tick 循环
   - 显示总共执行的 tick 数量
   - 可以再次启动继续仿真

## 配置文件

### map.json

定义了世界的初始布局：
- 工作站（Stove, Counter, Storage）
- 员工（Carrier, Waiter）
- 地图尺寸

### products.json

定义了产品和生产流程：
- 产品列表（原料、成品）
- 工艺路线（Routing）
- 物料清单（BOM）

## 技术栈

- **前端**: Vanilla JavaScript + Vite
- **后端逻辑**: Kotlin/JS (domain-js)
- **通信**: UMD 模块导出到全局对象

## 注意事项

1. 必须先初始化 World 才能启动仿真
2. 仿真运行时不能重复点击启动按钮
3. 可以在控制台查看详细日志
4. Tick 频率为 100ms，可根据需要调整

## 扩展建议

未来可以添加：
- 可视化地图显示
- 实时显示员工位置
- 订单状态监控
- 性能统计图表
- 暂停/继续功能
