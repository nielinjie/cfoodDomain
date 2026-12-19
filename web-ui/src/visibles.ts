// Visible 列表面板：消费 Action Logging 流，从日志的 actorId 解析出 Visible 物品并渲染到页面右侧
// 使用方式：世界初始化前调用 resetVisibleList()，订阅日志流后把每条记录交给 handleLogRecord(record, story)

import type {LogRecord} from './actionLogging'

// 级别顺序，与 actionLogging.ts / domain 侧 events.LogLevel 保持一致（按详细程度从低到高）
const LOG_LEVEL_ORDER: string[] = ['MUTTER', 'TRACE', 'EVENTS', 'SHOP', 'STORY']

// 只关心 TRACE 及以上的日志
const MIN_LEVEL = 'TRACE'

interface DomainGeometry {
    model: string
    pose: string
    size: number
}

interface DomainPhysics {
    x: number
    y: number
    z: number
    speed: number
}

interface DomainBiology {
    red: number
    blue: number
}

// Kotlin/JS 的 Map 不是原生 JS Map，保留原始对象交由画布侧转换读取
interface DomainProgress {
    values?: any
}

export interface VisibleItem {
    id: string
    text: string
    existed: boolean
    geometry?: DomainGeometry | null
    physics?: DomainPhysics | null
    biology?: DomainBiology | null
    progress?: DomainProgress | null
}

// 已收集的 Visible：id -> 数据（Map 保留插入顺序，即首次出现的顺序）
const visibleItems = new Map<string, VisibleItem>()

// id -> 对应的 DOM 行，避免每条日志都全量重绘
const visibleRows = new Map<string, HTMLElement>()

// 当前选中的 Visible id（地图点击选中后高亮对应行）
let selectedVisibleId: string | null = null

// 设置当前选中的 Visible（null 表示取消选中），并同步列表高亮
export function setSelectedVisible(id: string | null): void {
    if (selectedVisibleId === id) return
    selectedVisibleId = id
    visibleRows.forEach((row, rowId) => {
        row.classList.toggle('selected', rowId === selectedVisibleId)
    })
    const selectedRow = selectedVisibleId ? visibleRows.get(selectedVisibleId) : null
    if (selectedRow) {
        selectedRow.scrollIntoView({block: 'nearest'})
    }
}

// Visible 变化监听：图形画布等面板按与 Visible 列表相同的时机刷新
export type VisibleChangeListener = (items: VisibleItem[]) => void
const changeListeners: VisibleChangeListener[] = []

export function onVisibleChange(listener: VisibleChangeListener): void {
    if (!changeListeners.includes(listener)) {
        changeListeners.push(listener)
    }
}

// 读取当前全部 Visible 的快照（按首次出现顺序）
export function getVisibleItems(): VisibleItem[] {
    return Array.from(visibleItems.values())
}

function notifyVisibleChange(): void {
    const snapshot = getVisibleItems()
    changeListeners.forEach(listener => {
        try {
            listener(snapshot)
        } catch (e) {
            console.debug('Visible 变化监听回调失败:', e)
        }
    })
}

// 把 Kotlin 枚举形式的 LogLevel（对象或字符串）规整为级别名
function levelNameOf(record: LogRecord): string {
    return String(record.level).toUpperCase()
}

// 判断是否为 TRACE 及以上级别
function isTraceOrAbove(record: LogRecord): boolean {
    const index = LOG_LEVEL_ORDER.indexOf(levelNameOf(record))
    return index >= LOG_LEVEL_ORDER.indexOf(MIN_LEVEL)
}

// 从日志消息里解析 actorId（带上下文的日志是 JSON 格式，纯文本日志没有 actorId）
function parseActorId(rawMessage: string): string | null {
    try {
        const parsed = JSON.parse(rawMessage) as { actorId?: unknown }
        if (parsed && typeof parsed.actorId === 'string' && parsed.actorId.length > 0) {
            return parsed.actorId
        }
    } catch (e) {
        // 非 JSON 日志，直接忽略
    }
    return null
}

// 领域对象（Kotlin data class）转成面板数据，可空属性统一兜底
function toVisibleItem(actorId: string, visible: any): VisibleItem {
    return {
        id: visible.id || actorId,
        text: visible.text || '(unknow stuff)',
        // 缺省视为存在，只有明确为 false 时才视为已消失
        existed: visible.existed !== false,
        geometry: visible.geometry ?? null,
        physics: visible.physics ?? null,
        biology: visible.biology ?? null,
        progress: visible.progress ?? null,
    }
}

// 行的次要信息：形状与位置
function describe(item: VisibleItem): string {
    const parts: string[] = []
    if (item.geometry) {
        parts.push(`${item.geometry.model}(${item.geometry.size})`)
    }
    if (item.physics) {
        parts.push(`(${item.physics.x}, ${item.physics.y})`)
    }
    return parts.join(' · ')
}

function fillRow(row: HTMLElement, item: VisibleItem): void {
    const textSpan = row.querySelector('.visible-text')
    const metaSpan = row.querySelector('.visible-meta')
    if (textSpan) textSpan.textContent = item.text
    if (metaSpan) metaSpan.textContent = describe(item)
}

function createRow(item: VisibleItem): HTMLElement {
    const row = document.createElement('div')
    row.className = 'visible-item'
    row.classList.toggle('selected', item.id === selectedVisibleId)
    row.title = item.id

    const textSpan = document.createElement('span')
    textSpan.className = 'visible-text'
    row.appendChild(textSpan)

    const metaSpan = document.createElement('span')
    metaSpan.className = 'visible-meta'
    row.appendChild(metaSpan)

    fillRow(row, item)
    return row
}

function updateCount(): void {
    const countDisplay = document.getElementById('visibleCount')
    if (countDisplay) {
        countDisplay.textContent = String(visibleItems.size)
    }
}

// 从列表中移除一条 Visible（如物体已不存在）
function removeVisibleItem(id: string): void {
    if (!visibleItems.has(id)) return
    visibleItems.delete(id)
    const row = visibleRows.get(id)
    if (row) {
        row.remove()
        visibleRows.delete(id)
    }
    if (selectedVisibleId === id) {
        selectedVisibleId = null
    }
    updateCount()
    notifyVisibleChange()
}

// 新增或更新一条 Visible 记录
function upsertVisibleItem(item: VisibleItem): void {
    // existed 为 false 表示物体已不存在，不显示在列表与画布中
    if (!item.existed) {
        removeVisibleItem(item.id)
        return
    }

    const isNew = !visibleItems.has(item.id)
    visibleItems.set(item.id, item)

    const existingRow = visibleRows.get(item.id)
    if (existingRow) {
        // 已存在：原地更新文本与位置，保持列表顺序稳定
        fillRow(existingRow, item)
    } else {
        const list = document.getElementById('visibleList')
        if (!list) return
        const row = createRow(item)
        visibleRows.set(item.id, row)
        list.appendChild(row)
    }

    if (isNew) {
        updateCount()
    }

    notifyVisibleChange()
}

// 清空列表（世界重建时旧 id 全部失效）
export function resetVisibleList(): void {
    visibleItems.clear()
    visibleRows.clear()
    selectedVisibleId = null

    const list = document.getElementById('visibleList')
    if (list) {
        list.innerHTML = ''
    }
    updateCount()
    notifyVisibleChange()
}

// 消费一条日志：TRACE 及以上 → 解析 actorId → 查询 Visible → 更新列表
export function handleLogRecord(record: LogRecord, story: any): void {
    if (!record || !story) return
    if (!isTraceOrAbove(record)) return

    const actorId = parseActorId(record.message)
    if (!actorId) return

    let visible: any = null
    try {
        visible = story.visible(actorId)
    } catch (e) {
        // 域层查找失败（如 World 尚未就绪）时只跳过这一条
        console.debug('查询 visible 失败:', actorId, e)
        return
    }
    if (!visible) return

    upsertVisibleItem(toVisibleItem(actorId, visible))
}
