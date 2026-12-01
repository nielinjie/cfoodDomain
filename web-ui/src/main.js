// DomainJSModule 已经通过 index.html 中的 <script> 标签加载到全局对象
// UMD 模块导出到 window["domain-js"].xyz
const domainJsExport = globalThis['domain-js']



let storyF = domainJsExport.xyz?.nietongxue?.cfood?.domain?.world?.Story
let story = null
// 全局变量
let world = null
let tickCount = 0
let simulationInterval = null
let isRunning = false

// 初始化页面
document.addEventListener('DOMContentLoaded', () => {
    initDemoPage()
})

function initDemoPage() {


    // 获取页面元素
    const outputDiv = document.getElementById('output')
    const actionLogPanel = document.getElementById('actionLogPanel')
    const startButton = document.getElementById('startBtn')
    const statusDisplay = document.getElementById('status')
    const tickCountDisplay = document.getElementById('tickCount')
    const logCountDisplay = document.getElementById('logCount')



    // 绑定启动按钮
    if (startButton) {
        startButton.addEventListener('click', async (e) => {
            e.preventDefault()

            if (simulationInterval) {
                // 暂停仿真
                clearInterval(simulationInterval)
                simulationInterval = null
                isRunning = false
                addOutputLine(outputDiv, '⏸️  仿真已暂停')
                updateStatus('已暂停')
                startButton.textContent = '▶️ 启动'
                return
            }

            // 如果 world 未初始化，先初始化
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

            addOutputLine(outputDiv, '🚀 启动仿真...')
            updateStatus('运行中')

            // 每 500ms 执行一次 tick（参考 simulation.ts）
            simulationInterval = setInterval(() => {
                try {
                    story.run()
                    tickCount++

                    // 更新显示
                    if (tickCountDisplay) {
                        tickCountDisplay.textContent = tickCount
                    }

                    // 每个 tick 都更新 ActionLogging
                    try {
                        // 获取 ActionLogging 记录
                        const actionLogging = story.actionLogging()

                        // 更新状态栏中的日志计数
                        if (logCountDisplay) {
                            logCountDisplay.textContent = actionLogging.length
                        }

                        // 在 actionLogPanel 中实时更新详细日志
                        if (actionLogPanel && actionLogging.length > 0) {
                            // 检查用户是否正在查看历史日志（不在底部）
                            const isScrolledToBottom = actionLogPanel.scrollHeight - actionLogPanel.scrollTop <= actionLogPanel.clientHeight + 50
                            
                            // 清空之前的日志
                            actionLogPanel.innerHTML = ''

                            // 显示每条日志
                            actionLogging.forEach((record, index) => {
                                const level = record.level
                                const message = record.message
                                const timestamp = new Date(record.timestamp).toLocaleTimeString()

                                const logEntry = document.createElement('div')
                                logEntry.className = `log-entry ${level}`

                                const timestampSpan = document.createElement('span')
                                timestampSpan.className = 'log-timestamp'
                                timestampSpan.textContent = timestamp

                                const levelSpan = document.createElement('span')
                                levelSpan.className = `log-level ${level}`
                                levelSpan.textContent = level

                                const messageSpan = document.createElement('span')
                                messageSpan.style.marginLeft = '8px'
                                messageSpan.textContent = message

                                logEntry.appendChild(timestampSpan)
                                logEntry.appendChild(levelSpan)
                                logEntry.appendChild(messageSpan)

                                actionLogPanel.appendChild(logEntry)
                            })

                            // 只有当用户之前在底部时，才自动滚动到新底部
                            if (isScrolledToBottom) {
                                actionLogPanel.scrollTop = actionLogPanel.scrollHeight
                            }
                        }
                    } catch (e) {
                        console.error('Tick 统计错误:', e)
                    }

                } catch (error) {
                    console.error('Tick 错误:', error)
                    addOutputLine(outputDiv, `❌ Tick 错误: ${error.message}`)
                    stopSimulation()
                }
            }, 500)

            startButton.textContent = '⏸️ 暂停'
        })
    }

    console.log('Domain-JS Web UI initialized successfully!')
}

// 切换输出面板的显示/隐藏
window.toggleOutput = function() {
    const outputPanel = document.getElementById('output')
    const toggleIcon = document.getElementById('outputToggleIcon')
    
    if (!outputPanel || !toggleIcon) return
    
    if (outputPanel.classList.contains('collapsed')) {
        // 展开
        outputPanel.classList.remove('collapsed')
        toggleIcon.textContent = '▼️'
    } else {
        // 收起
        outputPanel.classList.add('collapsed')
        toggleIcon.textContent = '▶️'
    }
}

// 初始化 World 的辅助函数
async function initializeWorld(outputDiv, actionLogPanel) {
    // 加载配置文件
    const [mapResponse, productsResponse] = await Promise.all([
        fetch('/src/map.json'),
        fetch('/src/products.json')
    ])

    if (!mapResponse.ok) {
        throw new Error(`Failed to load map.json: HTTP ${mapResponse.status} ${mapResponse.statusText}`)
    }
    if (!productsResponse.ok) {
        throw new Error(`Failed to load products.json: HTTP ${productsResponse.status} ${productsResponse.statusText}`)
    }

    const mapJson = await mapResponse.text()
    const productsJson = await productsResponse.text()

    story = new storyF()
    story.start(mapJson, productsJson)

    story.inputMaterial()
    story.inputOrder()
}

function stopSimulation() {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }
    isRunning = false

    const startButton = document.getElementById('startBtn')

    if (startButton) {
        startButton.disabled = false
        startButton.textContent = '▶️ 启动'
    }

    updateStatus('已停止')
}

function updateStatus(status) {
    const statusDisplay = document.getElementById('status')
    if (statusDisplay) {
        statusDisplay.textContent = status
    }
}

function addOutputLine(element, text) {
    if (!element) return

    const p = document.createElement('p')
    p.textContent = text
    p.style.margin = '5px 0'
    p.style.lineHeight = '1.6'
    element.appendChild(p)

    // 自动滚动到底部
    element.scrollTop = element.scrollHeight
}
