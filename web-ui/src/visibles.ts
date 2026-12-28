// 对象区：上部为对象列表（简略显示），下部为选中对象的详细信息
// 消费 Action Logging 流，从日志的 actorId 解析出 Visible 物品并渲染
// 使用方式：世界初始化前调用 resetVisibleList()，订阅日志流后把每条记录交给 handleLogRecord(record, story)

import {createLogEntry, getActorLogs, type LogLevelName, type LogRecord} from './actionLogging'

// 级别顺序，与 actionLogging.ts / domain 侧 events.LogLevel 保持一致（按详细程度从低到高）
const LOG_LEVEL_ORDER: string[] = ['MUTTER', 'TRACE', 'EVENTS', 'SHOP', 'STORY']

// 只关心 TRACE 及以上的日志
const MIN_LEVEL = 'TRACE'

interface DomainGeometry {
    model: string
    pose: string
    width: number
    height: number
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

// 对象详情日志的最低显示级别（默认 EVENTS）
let detailMinLevel: LogLevelName = 'EVENTS'

const DETAIL_LEVEL_OPTIONS: LogLevelName[] = ['MUTTER', 'TRACE', 'EVENTS', 'SHOP', 'STORY']

// 设置当前选中的 Visible（null 表示取消选中），并同步列表高亮与下方详情
// 点击列表项与点击地图物体都通过该入口选中对象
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
    renderDetail()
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

// 判断日志是否满足对象详情日志的最低显示级别
function isDetailLevelVisible(record: LogRecord): boolean {
    const index = LOG_LEVEL_ORDER.indexOf(levelNameOf(record))
    const minIndex = LOG_LEVEL_ORDER.indexOf(detailMinLevel)
    return index >= (minIndex >= 0 ? minIndex : 0)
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

// 从 Visible.progress.values 中取进度百分比（0~100）
// Kotlin/JS 的 Map 不是原生 JS Map，优先用 asJsReadonlyMapView() 转成可遍历视图（世界画布与对象区共用）
export function extractProgressPercent(progress: any): number | null {
    if (!progress || !progress.values) return null

    const raw = progress.values
    let iterable: Iterable<[unknown, unknown]> | null = null
    try {
        if (typeof raw.asJsReadonlyMapView === 'function') {
            iterable = raw.asJsReadonlyMapView().entries()
        } else if (raw instanceof Map) {
            iterable = raw.entries()
        } else if (Array.isArray(raw)) {
            iterable = raw as [unknown, unknown][]
        } else if (typeof raw === 'object') {
            iterable = Object.entries(raw) as [string, unknown][]
        }
    } catch (e) {
        console.debug('解析 progress 失败:', e)
        return null
    }
    if (!iterable) return null

    // 多个 job 时取最大值代表当前最有进展的任务
    let result: number | null = null
    for (const [, value] of iterable) {
        const num = Number(value)
        if (!Number.isFinite(num)) continue
        const clamped = Math.max(0, Math.min(100, num))
        result = result === null ? clamped : Math.max(result, clamped)
    }
    return result
}

// 读取 blue/red 值：null/undefined 或非数字时不展示，其余限制在 0~100
export function extractBiologyPercent(value: unknown): number | null {
    if (value === null || value === undefined) return null
    const num = Number(value)
    if (!Number.isFinite(num)) return null
    return Math.max(0, Math.min(100, num))
}

interface BarSpec {
    kind: 'progress' | 'blue' | 'red'
    percent: number
    title: string
}

// 简略显示包含的细条：progress、blue、red（存在时才显示；hideFullBiology 为 true 时红蓝满值 100 不显示）
function barsOf(item: VisibleItem, hideFullBiology: boolean): BarSpec[] {
    const bars: BarSpec[] = []
    const progress = extractProgressPercent(item.progress)
    if (progress !== null) {
        bars.push({kind: 'progress', percent: progress, title: `progress ${Math.round(progress)}%`})
    }
    const blue = extractBiologyPercent(item.biology?.blue)
    if (blue !== null && !(hideFullBiology && blue === 100)) {
        bars.push({kind: 'blue', percent: blue, title: `blue ${Math.round(blue)}`})
    }
    const red = extractBiologyPercent(item.biology?.red)
    if (red !== null && !(hideFullBiology && red === 100)) {
        bars.push({kind: 'red', percent: red, title: `red ${Math.round(red)}`})
    }
    return bars
}

function createBarElement(spec: BarSpec): HTMLElement {
    const bar = document.createElement('div')
    bar.className = `obj-bar ${spec.kind}`
    bar.title = spec.title

    const fill = document.createElement('div')
    fill.className = 'obj-bar-fill'
    fill.style.width = `${spec.percent}%`
    bar.appendChild(fill)
    return bar
}

// 初始化对象区列表交互：在容器上使用事件委托处理点击，避免单元格频繁更新导致点击丢失
export function initVisibleArea(): void {
    const list = document.getElementById('visibleList')
    if (!list || list.dataset.clickBound === 'true') return
    list.dataset.clickBound = 'true'

    list.addEventListener('click', (event) => {
        const target = event.target as HTMLElement | null
        const row = target?.closest<HTMLElement>('.visible-item')
        if (!row || !list.contains(row)) return
        const id = row.dataset.visibleId
        if (id) setSelectedVisible(id)
    })
}

function fillRow(row: HTMLElement, item: VisibleItem): void {
    let textSpan = row.querySelector<HTMLElement>(':scope > .visible-text')
    if (!textSpan) {
        textSpan = document.createElement('span')
        textSpan.className = 'visible-text'
        row.insertBefore(textSpan, row.firstChild)
    }
    if (textSpan.textContent !== item.text) {
        textSpan.textContent = item.text
    }

    // 对象列表中红蓝条满值 100 时不显示
    reconcileBars(row, item, true)
}

// 数值条原地更新：按 kind 复用已有条，只改宽度与显隐，不重建 DOM（避免影响点击与悬停）
function reconcileBars(parent: HTMLElement, item: VisibleItem, hideFullBiology: boolean, extraClass = ''): void {
    const specs = barsOf(item, hideFullBiology)
    const existingContainer = parent.querySelector<HTMLElement>(':scope > .visible-bars')
    if (specs.length === 0) {
        existingContainer?.remove()
        return
    }

    let container = existingContainer
    if (!container) {
        container = document.createElement('div')
        container.className = extraClass ? `visible-bars ${extraClass}` : 'visible-bars'
        parent.appendChild(container)
    }
    const barsContainer: HTMLElement = container
    if (extraClass && !barsContainer.classList.contains(extraClass)) {
        barsContainer.classList.add(extraClass)
    }

    const existingByKind = new Map<string, HTMLElement>()
    Array.from(barsContainer.children).forEach(child => {
        const el = child as HTMLElement
        const kind = el.dataset.kind
        if (kind) existingByKind.set(kind, el)
    })

    specs.forEach((spec, index) => {
        let bar = existingByKind.get(spec.kind)
        if (!bar) {
            bar = createBarElement(spec)
            bar.dataset.kind = spec.kind
        }
        if (bar.title !== spec.title) {
            bar.title = spec.title
        }
        const fill = bar.firstElementChild as HTMLElement | null
        if (fill) {
            const width = `${spec.percent}%`
            if (fill.style.width !== width) {
                fill.style.width = width
            }
        }
        if (barsContainer.children[index] !== bar) {
            barsContainer.insertBefore(bar, barsContainer.children[index] ?? null)
        }
    })

    // 移除不再显示的条（如红蓝值变为 100）
    const validKinds = new Set<string>(specs.map(spec => spec.kind))
    Array.from(barsContainer.children).forEach(child => {
        const el = child as HTMLElement
        if (!el.dataset.kind || !validKinds.has(el.dataset.kind)) {
            el.remove()
        }
    })
}

function createRow(item: VisibleItem): HTMLElement {
    const row = document.createElement('div')
    row.className = 'visible-item'
    row.classList.toggle('selected', item.id === selectedVisibleId)
    row.title = item.id
    row.dataset.visibleId = item.id

    fillRow(row, item)
    return row
}

// ---- 对象详细信息（对象区下半部分） ----

function updateDetailSummary(item: VisibleItem): void {
    const summary = document.getElementById('detailSummary')
    if (!summary) return

    // 原地更新名称与数值条，不重建详情头部 DOM
    let nameEl = summary.querySelector<HTMLElement>(':scope > .detail-name')
    if (!nameEl) {
        nameEl = document.createElement('div')
        nameEl.className = 'detail-name'
        summary.insertBefore(nameEl, summary.firstChild)
    }
    if (nameEl.textContent !== item.text) {
        nameEl.textContent = item.text
    }

    reconcileBars(summary, item, false, 'detail-bars')
}

// 对象详情日志的 level 选择控件（按最低显示级别筛选，默认 EVENTS）
function createDetailLevelFilter(): HTMLSelectElement {
    const select = document.createElement('select')
    select.id = 'detailLogLevelFilter'
    select.className = 'log-level-filter detail-log-level-filter'
    select.title = '最低显示级别'
    DETAIL_LEVEL_OPTIONS.forEach(level => {
        const option = document.createElement('option')
        option.value = level
        option.textContent = level
        select.appendChild(option)
    })
    select.value = detailMinLevel

    select.addEventListener('change', () => {
        detailMinLevel = select.value as LogLevelName
        const logList = document.getElementById('detailLogList')
        if (!logList || !selectedVisibleId) return
        fillDetailLogList(logList, getActorLogs(selectedVisibleId))
    })
    return select
}

function updateDetailLogCount(count: number): void {
    const logsCount = document.getElementById('detailLogCount')
    if (logsCount) {
        logsCount.textContent = String(count)
    }
}

// 按当前最低显示级别重绘详情日志列表（从新到旧，最新的在最上面）
function fillDetailLogList(logList: HTMLElement, logs: LogRecord[]): void {
    const visibleLogs = logs.filter(isDetailLevelVisible)
    logList.innerHTML = ''
    for (let i = visibleLogs.length - 1; i >= 0; i--) {
        logList.appendChild(createLogEntry(visibleLogs[i]))
    }
    logList.scrollTop = 0
    updateDetailLogCount(visibleLogs.length)
}

// 重绘对象详情：显示选中对象的简略信息 + actorId==id 的日志列表（未选中时显示占位文案）
function renderDetail(): void {
    const body = document.getElementById('visibleDetailBody')
    if (!body) return
    body.innerHTML = ''

    const item = selectedVisibleId ? visibleItems.get(selectedVisibleId) : null
    if (!item) {
        const placeholder = document.createElement('div')
        placeholder.className = 'visible-detail-placeholder'
        placeholder.textContent = '点击列表或地图中的对象查看详情'
        body.appendChild(placeholder)
        return
    }

    const summary = document.createElement('div')
    summary.id = 'detailSummary'
    summary.className = 'detail-summary'
    body.appendChild(summary)
    updateDetailSummary(item)

    const logsTitle = document.createElement('div')
    logsTitle.className = 'detail-logs-title'

    const logsLabel = document.createElement('span')
    logsLabel.className = 'detail-logs-label'
    logsLabel.textContent = '日志'

    const logsCount = document.createElement('span')
    logsCount.id = 'detailLogCount'
    logsCount.className = 'visible-count'
    logsLabel.appendChild(logsCount)
    logsTitle.appendChild(logsLabel)

    logsTitle.appendChild(createDetailLevelFilter())
    body.appendChild(logsTitle)

    const logList = document.createElement('div')
    logList.id = 'detailLogList'
    logList.className = 'detail-log-list'
    body.appendChild(logList)

    fillDetailLogList(logList, getActorLogs(item.id))
}

// 选中对象有新日志时实时追加到详情日志列表顶部（不满足当前级别筛选则忽略）
function appendDetailLog(record: LogRecord): void {
    if (!isDetailLevelVisible(record)) return
    const logList = document.getElementById('detailLogList')
    if (!logList) return

    const wasAtTop = logList.scrollTop <= 50
    const prevScrollHeight = logList.scrollHeight
    logList.insertBefore(createLogEntry(record), logList.firstChild)

    // 用户停留在顶部时保持展示最新日志；翻阅旧日志时补偿插入高度，避免内容跳动
    if (wasAtTop) {
        logList.scrollTop = 0
    } else {
        logList.scrollTop += logList.scrollHeight - prevScrollHeight
    }

    updateDetailLogCount(logList.children.length)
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
        renderDetail()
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
        // 已存在：原地更新文本与数值条，保持列表顺序稳定
        fillRow(existingRow, item)
    } else {
        const list = document.getElementById('visibleList')
        if (!list) return
        const row = createRow(item)
        visibleRows.set(item.id, row)
        list.appendChild(row)
    }

    // 选中的对象：同步更新下方详情中的简略信息
    if (item.id === selectedVisibleId) {
        updateDetailSummary(item)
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
    renderDetail()
    notifyVisibleChange()
}

// 消费一条日志：解析 actorId → 更新选中对象的详情日志 → TRACE 及以上更新 Visible
// （详情日志展示 actorId==id 的日志，按详情日志级别控件筛选，默认 EVENTS）
export function handleLogRecord(record: LogRecord, story: any): void {
    if (!record || !story) return

    const actorId = parseActorId(record.message)
    if (!actorId) return

    // 选中对象有新日志时实时追加到详情日志列表
    if (actorId === selectedVisibleId) {
        appendDetailLog(record)
    }

    if (!isTraceOrAbove(record)) return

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
