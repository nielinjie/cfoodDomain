# Action Logging Panel 使用说明

## 功能概述

新增了一个专门的 **Action Logging Panel** 用于实时显示系统动作日志,而原来的输出面板(outputDiv)只显示日志条数统计。

## 界面布局

### 1. 控制面板 (outputDiv)
- 位置: "控制面板" Card 中
- 显示内容:
  - ✅ 初始化状态信息
  - 📊 ActionLogging 记录数统计(每 10 个 tick 更新一次)
  - ⚠️ 警告信息
  - ❌ 错误信息

### 2. Action Logging Panel (actionLogPanel)
- 位置: 新增的独立 Card
- 标题: "📝 Action Logging"
- 显示内容:
  - 📋 最近 N 条动作日志的详细列表
  - 每条日志包含:
    - 时间戳 (灰色小字)
    - 日志级别徽章 (INFO/WARN/ERROR,带颜色区分)
    - 日志消息内容

## 样式设计

### Panel 样式
- 背景色: `#fff9e6` (浅黄色)
- 边框: `2px solid #ffc107` (黄色边框)
- 最大高度: 500px (超出可滚动)

### 日志条目样式
- **INFO**: 蓝色左边框 + 蓝色徽章
- **WARN**: 黄色左边框 + 黄色徽章  
- **ERROR**: 红色左边框 + 红色徽章 + 浅红背景

## 工作流程

1. **初始化 World**
   - Action Logging Panel 显示: "等待仿真启动..."

2. **启动仿真**
   - 每 10 个 tick 自动刷新一次日志
   - outputDiv 显示: `📊 ActionLogging 记录数: X`
   - actionLogPanel 显示所有详细日志记录

3. **日志格式示例**
   ```
   [11:17:23] [INFO] Order ORDER-abc123 created
   [11:17:24] [WARN] Task queue is getting full
   [11:17:25] [ERROR] Failed to process task XYZ
   ```

## 技术实现

### HTML 结构
```html
<div class="card">
  <h2>📝 Action Logging</h2>
  <p>实时显示系统动作日志，输出面板仅显示日志条数统计</p>
  <div id="actionLogPanel"></div>
</div>
```

### JavaScript 逻辑
```javascript
// 在 outputDiv 中只显示条数
addOutputLine(outputDiv, `📊 ActionLogging 记录数: ${logRecords.length}`)

// 在 actionLogPanel 中显示详细信息
if (actionLogPanel) {
  actionLogPanel.innerHTML = '' // 清空旧日志
  
  logRecords.forEach(record => {
    const logEntry = document.createElement('div')
    logEntry.className = `log-entry ${level}`
    // ... 添加时间戳、级别、消息
    actionLogPanel.appendChild(logEntry)
  })
}
```

## 优势

✅ **职责分离**: outputDiv 专注控制流程,actionLogPanel 专注日志详情  
✅ **性能优化**: 避免在 outputDiv 中堆积大量日志导致卡顿  
✅ **视觉清晰**: 彩色徽章和边框让不同级别的日志一目了然  
✅ **易于调试**: 可以快速定位 ERROR 和 WARN 级别的日志  

## 注意事项

- 每次刷新时会自动清空旧的日志记录
- 日志按时间顺序从上到下排列
- 如果日志数量过多,panel 会自动出现滚动条
- 自动滚动到最新日志位置
