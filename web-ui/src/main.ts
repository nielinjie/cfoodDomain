// DomainJSModule 已经通过 index.html 中的 <script> 标签加载到全局对象
// UMD 模块导出到 window["domain-js"].xyz

import {onActionLog, setMinLogLevel, subscribeActionLogging, type LogLevelName} from './actionLogging'
import {handleLogRecord, resetVisibleList} from './visibles'
import {initWorldCanvas} from './worldCanvas'

interface DomainJsExport {
    xyz?: {
        nietongxue?: {
            cfood?: {
                domain?: {
                    story?: {
                        Story: any
                    }
                }
            }
        }
    }
}

// 全局变量
const domainJsExport = (globalThis as any)['domain'] as DomainJsExport
let storyF: any = domainJsExport.xyz?.nietongxue?.cfood?.domain?.story?.Story
let story: any = null
let tickCount: number = 0
let simulationInterval: ReturnType<typeof setInterval> | null = null
let isRunning: boolean = false

// 把每条 Action 日志交给 Visible 列表面板：TRACE 及以上级别解析 actorId 后查询 visible
onActionLog((record) => handleLogRecord(record, story))

// 初始化页面
document.addEventListener('DOMContentLoaded', () => {
    initDemoPage()
})

function initDemoPage(): void {
    // 初始化图形画布（刷新时机跟随 Visible 列表）
    initWorldCanvas()

    // 获取页面元素
    const outputDiv = document.getElementById('output')
    const actionLogPanel = document.getElementById('actionLogPanel')
    const startButton = document.getElementById('startBtn') as HTMLButtonElement
    const inputCustomerBtn = document.getElementById('inputCustomerBtn') as HTMLButtonElement
    const statusDisplay = document.getElementById('status')
    const tickCountDisplay = document.getElementById('tickCount')

    // Action Logging 工具按钮
    const scrollToBottomBtn = document.getElementById('scrollToBottomBtn')
    const scrollToTopBtn = document.getElementById('scrollToTopBtn')
    const logLevelFilter = document.getElementById('logLevelFilter') as HTMLSelectElement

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

    // 绑定日志级别筛选
    if (logLevelFilter) {
        logLevelFilter.addEventListener('change', () => {
            // 更新最低显示级别并立即重绘面板
            setMinLogLevel(logLevelFilter.value as LogLevelName)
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

            // 仿真启动后允许手动输入顾客
            if (inputCustomerBtn) {
                inputCustomerBtn.disabled = false
            }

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
                    // Action Logging 面板由 story.actionLoggingStream() 实时驱动，无需逐 tick 刷新
                } catch (error: any) {
                    console.error('Tick 错误:', error)
                    addOutputLine(outputDiv, `❌ Tick 错误: ${error.message}`)
                    stopSimulation()
                }
            }, 300)

            startButton.textContent = '⏸️ 暂停'
        })
    }

    // 绑定输入顾客按钮
    if (inputCustomerBtn) {
        inputCustomerBtn.addEventListener('click', () => {
            if (!story) return

            try {
                story.inputCustomer()
                addOutputLine(outputDiv, '👤 已输入一位顾客')
            } catch (error: any) {
                addOutputLine(outputDiv, `❌ 输入顾客失败: ${error.message}`)
                console.error('输入顾客错误:', error)
            }
        })
    }
}

// 切换输出面板的显示/隐藏
;(window as any).toggleOutput = function (): void {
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

    // 重建世界，旧的 Visible id 全部失效
    resetVisibleList()

    story = new storyF()
    story.start(mapJson, productsJson)
    story.inputStaff()


    story.inputMaterial()
    story.inputRecipe()

    // 订阅日志流：订阅时先补发历史记录，之后实时推送新记录
    void subscribeActionLogging(story)
}

function stopSimulation(): void {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }
    isRunning = false

    const startButton = document.getElementById('startBtn') as HTMLButtonElement
    const inputCustomerBtn = document.getElementById('inputCustomerBtn') as HTMLButtonElement

    if (startButton) {
        startButton.disabled = false
        startButton.textContent = '▶️ 启动'
    }

    if (inputCustomerBtn) {
        inputCustomerBtn.disabled = true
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
