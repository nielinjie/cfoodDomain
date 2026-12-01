# Domain-JS 使用指南

## 概述

Domain-JS 模块已导出供 JavaScript/TypeScript 使用，提供了完整的领域逻辑和仿真功能。

## 安装和使用

### 1. 构建项目

```bash
cd /Users/nielinjie/Projects/cf-domain
./gradlew :domain-js:jsBrowserProductionWebpack
```

生成的文件位于：
- `domain-js/build/dist/js/productionExecutable/`

### 2. 在浏览器中使用

```html
<!DOCTYPE html>
<html>
<head>
    <title>Domain JS Demo</title>
</head>
<body>
    <h1>Domain JS Demo</h1>
    <script src="path/to/domain-js.js"></script>
    <script>
        // 等待模块加载完成
        window.addEventListener('load', () => {
            // 获取导出的模块
            const domain = window['domain-js'];
            
            // 创建 World 实例
            const world = domain.createWorld();
            
            console.log('World created:', world);
            
            // 加载地图配置
            const mapJson = JSON.stringify({
                width: 10,
                height: 10
            });
            
            const productsJson = JSON.stringify({
                products: [],
                routings: [],
                boms: []
            });
            
            domain.loadWorldFromJson(mapJson, productsJson);
            
            console.log('World initialized');
        });
    </script>
</body>
</html>
```

### 3. 在 Node.js 中使用

```javascript
// 导入模块
const domain = require('./build/dist/js/productionExecutable/domain-js.js');

// 创建 World
const world = domain.createWorld();
console.log('World created:', world);

// 或者使用模块类
const module = new domain.DomainJSModule();
module.initialize();

const world2 = module.createWorld();
console.log('World from module:', world2);
```

## API 参考

### 便捷函数

#### `createWorld()`

创建一个新的 World 实例。

**返回**: `dynamic` - World 对象

**示例**:
```javascript
const world = domain.createWorld();
```

#### `loadWorldFromJson(mapJson, productsJson)`

从 JSON 配置加载 World。

**参数**:
- `mapJson` (string) - 地图配置的 JSON 字符串
- `productsJson` (string) - 产品、工艺路线和 BOM 的 JSON 字符串

**返回**: `dynamic` - 配置好的 World 对象

**示例**:
```javascript
const mapJson = JSON.stringify({
    width: 20,
    height: 20
});

const productsJson = JSON.stringify({
    products: [
        {
            id: "product-1",
            name: "Burger",
            code: "BURGER",
            type: "FINISHED"
        }
    ],
    routings: [...],
    boms: [...]
});

const world = domain.loadWorldFromJson(mapJson, productsJson);
```

### DomainJSModule 类

#### `new DomainJSModule()`

创建模块实例。

**属性**:
- `version` (string) - 模块版本号

**方法**:

##### `initialize()`

初始化模块。

**示例**:
```javascript
const module = new domain.DomainJSModule();
module.initialize();
console.log('Version:', module.version);
```

##### `createWorld()`

创建 World 实例。

**返回**: `dynamic` - World 对象

##### `loadWorldFromJson(mapJson, productsJson)`

从 JSON 加载 World。

**参数**:
- `mapJson` (string)
- `productsJson` (string)

**返回**: `dynamic`

##### `createCarrier(world, name)`

在 World 中创建搬运工。

**参数**:
- `world` (dynamic) - World 对象
- `name` (string) - 搬运工名称

**返回**: `dynamic` - Carrier 对象

**示例**:
```javascript
const world = module.createWorld();
const carrier = module.createCarrier(world, "Carrier-1");
console.log('Carrier created:', carrier);
```

## World 对象方法

### `setupMap(json)`

设置地图配置。

**参数**:
- `json` (string) - 地图 JSON

**示例**:
```javascript
world.setupMap(JSON.stringify({
    width: 15,
    height: 15
}));
```

### `setupProducts(json)`

设置产品、工艺路线和 BOM 数据。

**参数**:
- `json` (string) - 产品数据 JSON

**示例**:
```javascript
world.setupProducts(JSON.stringify({
    products: [...],
    routings: [...],
    boms: [...]
}));
```

### `tick()`

执行一个时间步长，更新所有实体状态。

**示例**:
```javascript
// 运行仿真循环
setInterval(() => {
    world.tick();
}, 100); // 每 100ms 执行一次
```

### `getStation(name)`

获取指定名称的工作站。

**参数**:
- `name` (string) - 工作站名称

**返回**: Station 对象或 null

## 完整示例

```javascript
// 1. 创建模块
const domain = require('./domain-js.js');
const module = new domain.DomainJSModule();
module.initialize();

// 2. 创建 World
const world = module.createWorld();

// 3. 配置地图
const mapConfig = {
    width: 20,
    height: 20
};
world.setupMap(JSON.stringify(mapConfig));

// 4. 配置产品
const productConfig = {
    products: [
        {
            id: "prod-1",
            name: "Coffee",
            code: "COFFEE",
            type: "FINISHED"
        }
    ],
    routings: [
        {
            id: "routing-1",
            productId: "prod-1",
            lines: [
                {
                    id: "line-1",
                    operation: {
                        id: "op-1",
                        code: "BREW",
                        name: "Brew Coffee",
                        time: { millis: 5000 },
                        productId: "prod-1",
                        actionDescription: "Brew coffee beans"
                    },
                    quantity: 1
                }
            ]
        }
    ],
    boms: [
        {
            id: "bom-1",
            productId: "prod-1",
            lines: [
                {
                    id: "bom-line-1",
                    componentId: "component-1",
                    quantity: 1
                }
            ]
        }
    ]
};
world.setupProducts(JSON.stringify(productConfig));

// 5. 创建搬运工
const carrier = module.createCarrier(world, "Carrier-1");

// 6. 运行仿真
console.log('Starting simulation...');
let ticks = 0;
const interval = setInterval(() => {
    world.tick();
    ticks++;
    
    if (ticks >= 100) {
        clearInterval(interval);
        console.log('Simulation completed:', ticks, 'ticks');
    }
}, 100);
```

## TypeScript 支持

虽然当前导出使用 `dynamic` 类型，但你可以在 TypeScript 项目中创建类型定义：

```typescript
// domain-js.d.ts
declare module 'domain-js' {
    interface World {
        setupMap(json: string): void;
        setupProducts(json: string): void;
        tick(): void;
        getStation(name: string): any;
        // ... 其他方法
    }
    
    interface DomainJSModule {
        version: string;
        initialize(): void;
        createWorld(): World;
        loadWorldFromJson(mapJson: string, productsJson: string): World;
        createCarrier(world: World, name: string): any;
    }
    
    export function createWorld(): World;
    export function loadWorldFromJson(mapJson: string, productsJson: string): World;
    export class DomainJSModule implements DomainJSModule {}
}
```

## 注意事项

1. **异步加载**: 在浏览器中使用时，确保模块完全加载后再调用 API
2. **JSON 格式**: 确保传入的 JSON 格式正确，否则会抛出异常
3. **性能**: 大量实体时注意 tick() 的执行频率
4. **内存管理**: 长时间运行的仿真注意清理不需要的对象

## 故障排除

### 模块未定义

确保脚本加载顺序正确，或使用事件监听：

```javascript
window.addEventListener('load', () => {
    // 安全地访问模块
});
```

### JSON 解析错误

检查 JSON 格式是否正确：

```javascript
try {
    world.setupMap(jsonString);
} catch (e) {
    console.error('Invalid JSON:', e);
}
```

## 更多信息

- 查看 [MIGRATION.md](MIGRATION.md) 了解迁移详情
- 查看 [JS_INTEROP.md](JS_INTEROP.md) 了解 JavaScript 互操作细节
