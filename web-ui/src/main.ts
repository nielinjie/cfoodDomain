// DomainJSModule 已经通过 index.html 中的 <script> 标签加载到全局对象
// UMD 模块导出到 window["domain-js"].xyz

import {onActionLog, setMinLogLevel, subscribeActionLogging, type LogLevelName} from './actionLogging'
import {initCardsHolding, refreshCardsHolding} from './cardsHolding'
import {initRunControl} from './runControl'
import {initCardsTimeline, refreshCardsTimeline} from './timeline'
import {handleLogRecord, initVisibleArea, resetVisibleList} from './visibles'
import {initWorldCanvas, setWorldSize} from './worldCanvas'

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

// 把每条 Action 日志交给 Visible 列表面板：TRACE 及以上级别解析 actorId 后查询 visible
onActionLog((record) => handleLogRecord(record, story))

// Cards Line 与左下方卡片包/卡片槽使用相同的刷新时机
function refreshCards(story: any): void {
    refreshCardsTimeline(story)
    refreshCardsHolding(story)
}

// 初始化页面
document.addEventListener('DOMContentLoaded', () => {
    initDemoPage()
})

function initDemoPage(): void {
    // 初始化调试区（日志 + 状态）的展开/收起，默认收起
    initDebugArea()
    // 初始化对象区列表点击选中交互
    initVisibleArea()
    // 初始化图形画布（刷新时机跟随 Visible 列表）
    initWorldCanvas()
    // 初始化 Cards 时间轴面板
    initCardsTimeline()
    // 初始化左下方卡片包/卡片槽展示区（拖拽操作后通过 refreshCards 统一刷新）
    initCardsHolding(refreshCards)

    // 获取页面元素
    const outputDiv = document.getElementById('output')
    const actionLogPanel = document.getElementById('actionLogPanel')
    const inputCustomerBtn = document.getElementById('inputCustomerBtn') as HTMLButtonElement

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

    // 初始化运行档位控制（运行/停止 + 正常/更快/最快档位 + 全局快捷键）
    initRunControl({
        prepare: async () => {
            if (story) return true

            // 如果 world 未初始化，先初始化
            addOutputLine(outputDiv, '🔄 World 未初始化，正在自动初始化...')
            try {
                await initializeWorld(outputDiv, actionLogPanel)
                addOutputLine(outputDiv, '✅ World 初始化完成')
                return true
            } catch (error: any) {
                addOutputLine(outputDiv, `❌ 初始化失败: ${error.message}`)
                console.error('初始化错误:', error)
                return false
            }
        },
        onTick: () => {
            story.run()
            tickCount++
            refreshCards(story)

            // 更新显示
            const tickCountDisplay = document.getElementById('tickCount')
            if (tickCountDisplay) {
                tickCountDisplay.textContent = String(tickCount)
            }
            // Action Logging 面板由 story.actionLoggingStream() 实时驱动，无需逐 tick 刷新
        },
        onLog: (message) => addOutputLine(outputDiv, message),
    })

    // 绑定输入顾客按钮
    if (inputCustomerBtn) {
        inputCustomerBtn.addEventListener('click', () => {
            if (!story) return

            try {
                story.inputCustomer()
                refreshCards(story)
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

// 初始化调试区：点击标题栏切换展开/收起（默认收起状态由 HTML 中的 collapsed 类决定）
function initDebugArea(): void {
    const debugAreaHeader = document.getElementById('debugAreaHeader')
    if (!debugAreaHeader) return

    debugAreaHeader.addEventListener('click', () => {
        const debugArea = document.getElementById('debugArea')
        const toggleIcon = document.getElementById('debugAreaToggleIcon')
        if (!debugArea || !toggleIcon) return

        const collapsed = debugArea.classList.toggle('collapsed')
        toggleIcon.textContent = collapsed ? '▶️' : '▼️'
    })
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

    // 同步地图尺寸到世界画布，维护地图世界坐标与界面像素的对应关系
    try {
        const mapDeclare = JSON.parse(mapJson) as { map?: { width?: unknown; height?: unknown } }
        const width = Number(mapDeclare.map?.width)
        const height = Number(mapDeclare.map?.height)
        if (width > 0 && height > 0) {
            setWorldSize(width, height)
        }
    } catch (e) {
        console.debug('解析地图尺寸失败，保持画布默认地图尺寸:', e)
    }

    // 重建世界，旧的 Visible id 全部失效
    resetVisibleList()
    refreshCards(null)

    story = new storyF()
    story.start(mapJson, productsJson)


    // 订阅日志流：订阅时先补发历史记录，之后实时推送新记录
    void subscribeActionLogging(story)
    refreshCards(story)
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
