// DomainJSModule 已经通过 index.html 中的 <script> 标签加载到全局对象
// UMD 模块导出到 window["domain-js"].xyz

interface DomainJsExport {
    xyz?: {
        nietongxue?: {
            cfood?: {
                Story: any
            }
        }
    }
}

interface LogRecord {
    message: string
    level: string | object
    timestamp: number
}

interface ParsedLogMessage {
    actor: string
    message: string
    obj: string[]
}

// 全局变量
const domainJsExport = (globalThis as any)['domain-js'] as DomainJsExport
let storyF: any = domainJsExport.xyz?.nietongxue?.cfood?.Story
let story: any = null
let tickCount: number = 0
let simulationInterval: ReturnType<typeof setInterval> | null = null
let isRunning: boolean = false
let showTraceLogs: boolean = false  // 是否显示 Trace 级别的日志

function getUIText(id: string): string {
    return story.visible(id)?.text || "(non-visible)"
}

// 初始化页面
document.addEventListener('DOMContentLoaded', () => {
    initDemoPage()
})

function initDemoPage(): void {
    // 获取页面元素
    const outputDiv = document.getElementById('output')
    const actionLogPanel = document.getElementById('actionLogPanel')
    const startButton = document.getElementById('startBtn') as HTMLButtonElement
    const statusDisplay = document.getElementById('status')
    const tickCountDisplay = document.getElementById('tickCount')
    const logCountDisplay = document.getElementById('logCount')
    
    // Action Logging 工具按钮
    const scrollToBottomBtn = document.getElementById('scrollToBottomBtn')
    const scrollToTopBtn = document.getElementById('scrollToTopBtn')
    const showTraceCheckbox = document.getElementById('showTraceCheckbox') as HTMLInputElement

    // 绑定滚动到底部按钮
    if (scrollToBottomBtn) {
        scrollToBottomBtn.addEventListener('click', () => {
            if (actionLogPanel) {
                actionLogPanel.scrollTop = actionLogPanel.scrollHeight
            }
        })
    }
    
    // 绑定滚动到顶部按钮
    if (scrollToTopBtn) {
        scrollToTopBtn.addEventListener('click', () => {
            if (actionLogPanel) {
                actionLogPanel.scrollTop = 0
            }
        })
    }
    
    // 绑定显示 Trace checkbox
    if (showTraceCheckbox) {
        showTraceCheckbox.addEventListener('change', (e: Event) => {
            const target = e.target as HTMLInputElement
            showTraceLogs = target.checked
            // 立即刷新显示
            refreshActionLogPanel()
        })
    }

    // 绑定启动按钮
    if (startButton) {
        startButton.addEventListener('click', async (e: Event) => {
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
                } catch (error: any) {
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
                        tickCountDisplay.textContent = String(tickCount)
                    }

                    // 每个 tick 都更新 ActionLogging
                    try {
                        refreshActionLogPanel()
                    } catch (e: any) {
                        console.error('Tick 统计错误:', e)
                    }

                } catch (error: any) {
                    console.error('Tick 错误:', error)
                    addOutputLine(outputDiv, `❌ Tick 错误: ${error.message}`)
                    stopSimulation()
                }
            }, 500)

            startButton.textContent = '⏸️ 暂停'
        })
    }
}

// 切换输出面板的显示/隐藏
;(window as any).toggleOutput = function(): void {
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

// 刷新 Action Logging 面板
function refreshActionLogPanel(): void {
    const actionLogPanel = document.getElementById('actionLogPanel')
    const logCountDisplay = document.getElementById('logCount')
    
    if (!story) return
    
    // 获取 ActionLogging 记录
    const actionLogging: LogRecord[] = story.actionLogging()
    
    // 更新状态栏中的日志计数
    if (logCountDisplay) {
        logCountDisplay.textContent = String(actionLogging.length)
    }
    
    // 在 actionLogPanel 中实时更新详细日志
    if (actionLogPanel && actionLogging.length > 0) {
        // 检查用户是否正在查看历史日志（不在底部）
        const isScrolledToBottom = actionLogPanel.scrollHeight - actionLogPanel.scrollTop <= actionLogPanel.clientHeight + 50
        
        // 清空之前的日志
        actionLogPanel.innerHTML = ''
        
        // 过滤日志（根据是否显示 Trace）
        const filteredLogs = showTraceLogs 
            ? actionLogging 
            : actionLogging.filter(record => {
                const level = record.level
                // LogLevel 在 JS 中可能是对象或字符串
                const levelStr = String(level)
                return levelStr !== 'TRACE' && levelStr !== 'DEBUG'
            })

        // 显示每条日志
        filteredLogs.forEach((record: LogRecord) => {
            const level = record.level
            const rawMessage = record.message
            const timestamp = new Date(record.timestamp).toLocaleTimeString()
            
            const logEntry = document.createElement('div')
            logEntry.className = `log-entry ${level}`
            
            const timestampSpan = document.createElement('span')
            timestampSpan.className = 'log-timestamp'
            timestampSpan.textContent = timestamp
            
            const levelSpan = document.createElement('span')
            levelSpan.className = `log-level ${level}`
            levelSpan.textContent = String(level)
            
            const messageSpan = document.createElement('span')
            messageSpan.style.marginLeft = '8px'
            
            // 尝试解析 JSON 格式的日志消息
            let displayMessage = rawMessage
            try {
                const parsed = JSON.parse(rawMessage) as ParsedLogMessage
                if (parsed.actor && parsed.obj !== undefined) {
                    // 使用 getUIText 替换 actor
                    const actorText = getUIText(parsed.actor)
                    
                    // 使用 getUIText 替换 obj 数组中的每个 ID
                    const objTexts = parsed.obj.map(id => getUIText(id))
                    
                    // 构建显示文本：Actor - Message (Obj1, Obj2, ...)
                    displayMessage = `${actorText} - ${parsed.message}`
                    if (objTexts.length > 0) {
                        displayMessage += ` (${objTexts.join(', ')})`
                    }
                }
            } catch (e) {
                // 如果不是 JSON 格式，直接使用原始消息
                console.debug('Log message is not JSON format:', e)
            }
            
            messageSpan.textContent = displayMessage
            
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
}

// 初始化 World 的辅助函数
async function initializeWorld(
    outputDiv: HTMLElement | null, 
    actionLogPanel: HTMLElement | null
): Promise<void> {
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

function stopSimulation(): void {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }
    isRunning = false

    const startButton = document.getElementById('startBtn') as HTMLButtonElement

    if (startButton) {
        startButton.disabled = false
        startButton.textContent = '▶️ 启动'
    }

    updateStatus('已停止')
}

function updateStatus(status: string): void {
    const statusDisplay = document.getElementById('status')
    if (statusDisplay) {
        statusDisplay.textContent = status
    }
}

function addOutputLine(element: HTMLElement | null, text: string): void {
    if (!element) return

    const p = document.createElement('p')
    p.textContent = text
    p.style.margin = '5px 0'
    p.style.lineHeight = '1.6'
    element.appendChild(p)

    // 自动滚动到底部
    element.scrollTop = element.scrollHeight
}
