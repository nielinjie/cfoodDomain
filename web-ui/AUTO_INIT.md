# 自动初始化功能说明

## 变更概述

将 World 的初始化过程合并到“启动仿真”按钮中，简化用户操作流程。

**重要修复**: 
1. 移除了“启动仿真”按钮的 `disabled` 属性，现在页面加载后可以直接点击
2. 移除了“初始化 World”按钮，进一步简化界面

## 主要改动

### 1. 启动仿真按钮逻辑优化

**之前**: 
- 必须先点击"初始化 World"按钮
- 然后点击"启动仿真"按钮

**现在**:
- 直接点击"启动仿真"按钮即可
- 如果 World 未初始化，会自动先初始化
- 如果已经初始化，则正常启动/暂停仿真

### 2. 代码结构改进

#### 新增辅助函数 `initializeWorld()`

```javascript
async function initializeWorld(outputDiv, actionLogPanel) {
    // 加载配置文件
    const [mapResponse, productsResponse] = await Promise.all([
        fetch('/src/map.json'),
        fetch('/src/products.json')
    ])
    
    // ... 解析 JSON
    
    story = new storyF()
    story.start(mapJson, productsJson)
    story.inputMaterial()
    story.inputOrder()
}
```

#### 启动仿真按钮逻辑

```javascript
startButton.addEventListener('click', async (e) => {
    // 如果正在运行，则暂停
    if (simulationInterval) {
        // ... 暂停逻辑
        return
    }
    
    // ✨ 如果 world 未初始化，先初始化
    if (!story) {
        addOutputLine(outputDiv, '🔄 World 未初始化，正在自动初始化...')
        try {
            await initializeWorld(outputDiv, actionLogPanel)
            addOutputLine(outputDiv, '✅ World 初始化完成')
        } catch (error) {
            addOutputLine(outputDiv, `❌ 初始化失败: ${error.message}`)
            console.error('初始化错误:', error)
            return
        }
    }
    
    // 启动仿真
    isRunning = true
    // ... 启动 tick 循环
})
```

### 3. UI 文案更新

**控制面板提示**:
- 之前: “按顺序操作：初始化 World → 启动仿真 → 观察运行状态”
- 现在: “点击'启动仿真'即可开始（会自动初始化 World）”

**按钮布局**:
- 之前: [初始化 World] [启动仿真] [停止仿真]
- 现在: [启动仿真] [停止仿真]

**启动按钮状态**:
- 之前: `<button id="startBtn" disabled>` （禁用状态）
- 现在: `<button id="startBtn">` （启用状态）

**使用说明**:
- 强调“启动仿真”会自动初始化
- 移除了“初始化 World”相关说明

### 4. 移除手动初始化功能

由于启动仿真会自动初始化，已移除“初始化 World”按钮：
- 简化了用户界面
- 减少了用户的认知负担
- 一键即可完成所有操作

## 用户体验改进

### 优势

1. **简化操作流程**: 从两步变为一步
2. **减少困惑**: 新用户不需要理解初始化的概念
3. **保持灵活性**: 高级用户仍可以手动控制
4. **清晰的反馈**: 自动初始化时会显示进度提示

### 使用场景

| 场景 | 操作 | 结果 |
|------|------|------|
| 新用户快速开始 | 直接点击“启动仿真” | 自动初始化并启动 |
| 暂停后重新启动 | 点击“启动仿真” | 继续运行，不会重新初始化 |

## 技术细节

### 状态检查

通过检查 `story` 变量来判断是否已初始化：
```javascript
if (!story) {
    // 未初始化，执行初始化
}
```

### 错误处理

如果初始化失败：
1. 显示错误信息
2. 记录到控制台
3. 阻止仿真启动
4. 用户可以查看错误并重试

### 异步处理

初始化是异步操作，使用 `async/await` 确保：
1. 配置文件加载完成
2. World 完全初始化
3. 然后才启动仿真循环

## 测试建议

### 手动测试步骤

1. **场景1: 直接启动**
   - 刷新页面
   - 直接点击“启动仿真”
   - 预期: 显示“🔄 World 未初始化，正在自动初始化...” → “✅ World 初始化完成” → 开始运行

2. **场景2: 暂停后重新启动**
   - 启动仿真
   - 点击“暂停仿真”
   - 再次点击“启动仿真”
   - 预期: 继续运行，不会重新初始化

3. **场景3: 初始化失败**
   - 删除或损坏 map.json
   - 点击“启动仿真”
   - 预期: 显示错误信息，仿真不启动

## 相关文件

- [main.js](../web-ui/src/main.js) - 主要逻辑实现
- [index.html](../web-ui/index.html) - UI 文案更新

## 注意事项

1. **向后兼容**: 原有的手动初始化功能仍然可用
2. **状态管理**: 通过 `story` 变量判断初始化状态
3. **错误提示**: 初始化失败时有明确的错误信息
4. **日志输出**: 自动初始化过程有清晰的日志反馈
