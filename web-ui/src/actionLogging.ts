// Action Logging 面板：订阅域层日志流（story.actionLoggingStream）并增量渲染到页面
// 使用方式：世界初始化完成后调用 subscribeActionLogging(story)

// 日志级别，与 domain 侧 events.LogLevel 保持一致（按详细程度从低到高排列）
export type LogLevelName = 'MUTTER' | 'TRACE' | 'EVENTS' | 'SHOP' | 'STORY'

const LOG_LEVEL_ORDER: LogLevelName[] = ['MUTTER', 'TRACE', 'EVENTS', 'SHOP', 'STORY']

export interface LogRecord {
    message: string
    level: string | object
    timestamp: number
}

interface ParsedLogMessage {
    actorId: string
    message: string
    objIds: string[]
}

// 当前 Story，用于把日志中的 id 翻译成 UI 文本
let currentStory: any = null

// 已接收的日志（用于计数与重新渲染）
let records: LogRecord[] = []

// 日志观察者：每条新记录都会回调（不受面板级别筛选影响），供其它面板增量消费
export type ActionLogObserver = (record: LogRecord) => void
const observers: ActionLogObserver[] = []

// 注册日志观察者（重复注册会被忽略）
export function onActionLog(observer: ActionLogObserver): void {
    if (!observers.includes(observer)) {
        observers.push(observer)
    }
}

// 当前日志流订阅
let reader: ReadableStreamDefaultReader<LogRecord> | null = null

// 最低显示级别：低于该级别的日志不渲染
let minLevel: LogLevelName = 'EVENTS'

function getUIText(id: string): string {
    return currentStory?.visible(id)?.text || "(non-visible)"
}

// 从日志消息中解析 actorId（非 JSON 日志返回 null）
function actorIdOf(record: LogRecord): string | null {
    try {
        const parsed = JSON.parse(record.message) as Partial<ParsedLogMessage>
        if (parsed && typeof parsed.actorId === 'string' && parsed.actorId.length > 0) {
            return parsed.actorId
        }
    } catch (e) {
        // 非 JSON 日志，不包含 actorId
    }
    return null
}

// 获取指定 actorId 的全部日志（按时间从旧到新）
export function getActorLogs(actorId: string): LogRecord[] {
    if (!actorId) return []
    return records.filter(record => actorIdOf(record) === actorId)
}

// 把 Kotlin 枚举形式的 LogLevel（对象或字符串）规整为级别名
function levelNameOf(record: LogRecord): LogLevelName {
    const raw = String(record.level).toUpperCase()
    return LOG_LEVEL_ORDER.includes(raw as LogLevelName) ? raw as LogLevelName : 'EVENTS'
}

// 判断一条日志在当前筛选条件下是否可见
function isLevelVisible(record: LogRecord): boolean {
    return LOG_LEVEL_ORDER.indexOf(levelNameOf(record)) >= LOG_LEVEL_ORDER.indexOf(minLevel)
}

// 创建单条日志对应的 DOM 节点（对象详情面板也复用该节点）
export function createLogEntry(record: LogRecord): HTMLElement {
    const level = levelNameOf(record)
    const rawMessage = record.message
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

    // 尝试解析 JSON 格式的日志消息
    let displayMessage = rawMessage
    try {
        const parsed = JSON.parse(rawMessage) as ParsedLogMessage
        if (parsed.actorId && parsed.objIds !== undefined) {
            // 使用 getUIText 替换 actorId
            const actorText = getUIText(parsed.actorId)

            // 使用 getUIText 替换 objIds 数组中的每个 ID
            const objTexts = parsed.objIds.map(id => getUIText(id))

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

    return logEntry
}

// 追加一条日志到面板（不重建已有内容）
function appendLogRecord(record: LogRecord): void {
    records.push(record)

    // 先通知观察者，再走面板自身的级别筛选
    observers.forEach(observer => {
        try {
            observer(record)
        } catch (e) {
            console.debug('日志观察者回调失败:', e)
        }
    })

    // 更新状态栏中的日志计数
    const logCountDisplay = document.getElementById('logCount')
    if (logCountDisplay) {
        logCountDisplay.textContent = String(records.length)
    }

    if (!isLevelVisible(record)) return

    const actionLogPanel = document.getElementById('actionLogPanel')
    if (!actionLogPanel) return

    // 面板按从新到旧展示：最新的日志插到最上面
    const wasAtTop = actionLogPanel.scrollTop <= 50
    const prevScrollHeight = actionLogPanel.scrollHeight
    actionLogPanel.insertBefore(createLogEntry(record), actionLogPanel.firstChild)

    // 用户停留在顶部时保持展示最新日志；正在翻阅旧日志时补偿插入高度，避免内容跳动
    if (wasAtTop) {
        actionLogPanel.scrollTop = 0
    } else {
        actionLogPanel.scrollTop += actionLogPanel.scrollHeight - prevScrollHeight
    }
}

// 根据已接收的日志重新渲染整个面板（如切换 Trace 过滤时）
export function refreshActionLogPanel(): void {
    const actionLogPanel = document.getElementById('actionLogPanel')
    const logCountDisplay = document.getElementById('logCount')

    // 更新状态栏中的日志计数
    if (logCountDisplay) {
        logCountDisplay.textContent = String(records.length)
    }

    if (!actionLogPanel) return

    actionLogPanel.innerHTML = ''
    // 从新到旧渲染：最新的日志在最上面
    records
        .filter(isLevelVisible)
        .reverse()
        .forEach(record => {
            actionLogPanel.appendChild(createLogEntry(record))
        })

    // 重绘后展示最新的日志
    actionLogPanel.scrollTop = 0
}

// 设置最低显示级别，并立即按新条件重绘面板
export function setMinLogLevel(level: LogLevelName): void {
    minLevel = level
    refreshActionLogPanel()
}

// 订阅日志流：订阅时先补发历史记录，之后实时推送新记录
export async function subscribeActionLogging(story: any): Promise<void> {
    if (!story) return

    // 取消上一次订阅（story 重建时）
    if (reader) {
        try {
            await reader.cancel()
        } catch (e) {
            console.debug('取消旧日志流订阅失败:', e)
        }
        reader = null
    }

    currentStory = story
    records = []
    refreshActionLogPanel()

    let newReader: ReadableStreamDefaultReader<LogRecord>
    try {
        const stream: ReadableStream<LogRecord> = story.actionLoggingStream()
        newReader = stream.getReader()
    } catch (e: any) {
        console.error('订阅日志流失败:', e)
        return
    }
    reader = newReader

    try {
        while (true) {
            const {value, done} = await newReader.read()
            if (done) break
            if (value) appendLogRecord(value)
        }
    } catch (e: any) {
        console.error('读取日志流错误:', e)
    }
}
