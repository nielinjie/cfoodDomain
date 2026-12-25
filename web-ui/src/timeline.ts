// Cards 时间轴面板：横向时间轴，按 story.cardsLine() 的结果在轴上渲染即将到来的卡片
// 使用方式：页面初始化时调用 initCardsTimeline()，世界初始化后每次 tick/卡片变化时调用 refreshCardsTimeline(story)

export interface CardVisible {
    id: string
    text: string
    brief: string
    faction: string
    level: string
}

interface TimelineCard extends CardVisible {
    timePoint: number
}

function normalizeFaction(raw: any): string {
    const faction = String(raw ?? 'neutral')
    return faction === 'positive' || faction === 'negative' ? faction : 'neutral'
}

// 把 Kotlin 的 CardVisible 转成前端使用的结构，缺省字段做兜底
export function parseCardVisible(item: any): CardVisible {
    return {
        id: String(item?.id ?? ''),
        text: String(item?.text ?? '(unknown card)'),
        brief: String(item?.brief ?? '卡片'),
        faction: normalizeFaction(item?.faction),
        level: String(item?.level ?? '1'),
    }
}

export function factionLabel(faction: string): string {
    if (faction === 'positive') return '正面'
    if (faction === 'negative') return '负面'
    return '中立'
}

export function cardTooltip(card: CardVisible): string {
    return `${card.brief} · Lv.${card.level} · ${factionLabel(card.faction)}\n${card.text}`
}

// 时间轴布局常量（与 index.html 中 .cards-timeline 的高度保持一致）
const AXIS_PADDING = 24
const CARD_HALF_WIDTH = 64
const LANE_COUNT = 2
const LANE_BASE_BOTTOM = 40
const LANE_SPACING = 26
const MIN_AXIS_MAX = 20
// 横轴最多显示到 200 tick，超出范围的卡片会被夹到轴的最右端
const MAX_AXIS_MAX = 200

const TICK_STEPS = [1, 2, 5, 10, 20, 50, 100, 200]

let container: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null
let latestCards: TimelineCard[] = []
let renderScheduled = false
// 轴线与刻度图层（只随尺寸/刻度范围变化重建）
let gridLayer: HTMLElement | null = null
let gridKey = ''
// 卡片元素按 cardId 复用，避免每次刷新重建 DOM
const cardElements = new Map<string, HTMLElement>()

// 兼容 Kotlin List：优先用 asJsReadonlyArrayView 转成 JS 数组，其余情况兜底
export function toJsArray(list: any): any[] {
    if (!list) return []
    if (Array.isArray(list)) return list
    try {
        if (typeof list.asJsReadonlyArrayView === 'function') {
            return Array.from(list.asJsReadonlyArrayView())
        }
        if (typeof list[Symbol.iterator] === 'function') {
            return Array.from(list as Iterable<any>)
        }
    } catch (e) {
        console.debug('解析 Kotlin List 结果失败:', e)
    }
    return []
}

// 根据最远时间点选择刻度步长与轴范围（最多约 5 段，且轴范围不超过 MAX_AXIS_MAX）
function computeScale(maxTimePoint: number): { axisMax: number; step: number } {
    const target = Math.min(MAX_AXIS_MAX, Math.max(MIN_AXIS_MAX, maxTimePoint))
    let step = TICK_STEPS[TICK_STEPS.length - 1]
    for (const candidate of TICK_STEPS) {
        if (target / candidate <= 5) {
            step = candidate
            break
        }
    }
    const axisMax = Math.min(MAX_AXIS_MAX, Math.max(step, Math.ceil(target / step) * step))
    return { axisMax, step }
}

function createCardElement(card: TimelineCard): HTMLElement {
    const el = document.createElement('div')
    el.className = `timeline-card faction-${card.faction}`
    el.dataset.cardId = card.id
    el.title = `${cardTooltip(card)}（${card.timePoint} tick 后到来）`
    el.textContent = card.brief
    return el
}

// 原地更新已有卡片的内容，保持元素本身不变
function updateCardElement(el: HTMLElement, card: TimelineCard): void {
    const className = `timeline-card faction-${card.faction}`
    if (el.className !== className) {
        el.className = className
    }
    const title = `${cardTooltip(card)}（${card.timePoint} tick 后到来）`
    if (el.title !== title) {
        el.title = title
    }
    if (el.textContent !== card.brief) {
        el.textContent = card.brief
    }
}

function ensureGridLayer(target: HTMLElement): HTMLElement {
    if (gridLayer) return gridLayer
    const layer = document.createElement('div')
    layer.className = 'timeline-grid'
    target.insertBefore(layer, target.firstChild)
    gridLayer = layer
    return layer
}

function render(): void {
    if (!container) return
    const root = container
    const width = root.clientWidth
    if (width <= 0) return

    const maxTimePoint = latestCards.reduce((max, card) => Math.max(max, card.timePoint), 0)
    const { axisMax, step } = computeScale(maxTimePoint)
    const usable = Math.max(1, width - AXIS_PADDING * 2)
    const xOf = (timePoint: number) => {
        const clamped = Math.min(Math.max(timePoint, 0), axisMax)
        return AXIS_PADDING + (clamped / axisMax) * usable
    }

    // 轴线与刻度：只有尺寸或刻度范围变化时才重建
    const grid = ensureGridLayer(root)
    const nextGridKey = `${width}|${axisMax}|${step}`
    if (gridKey !== nextGridKey) {
        gridKey = nextGridKey
        grid.innerHTML = ''

        const axis = document.createElement('div')
        axis.className = 'timeline-axis'
        axis.style.left = `${AXIS_PADDING}px`
        axis.style.right = `${AXIS_PADDING}px`
        grid.appendChild(axis)

        for (let t = 0; t <= axisMax; t += step) {
            const x = xOf(t)

            const tick = document.createElement('div')
            tick.className = 'timeline-tick'
            tick.style.left = `${x}px`
            grid.appendChild(tick)

            const label = document.createElement('span')
            label.className = 'timeline-tick-label'
            label.textContent = t === 0 ? '现在' : `+${t}`
            label.style.left = `${x}px`
            grid.appendChild(label)
        }
    }

    // 卡片：按时间点定位，时间相近的卡片分到不同层避免重叠；超出横轴范围的不显示
    const sorted = latestCards.slice().sort((a, b) => a.timePoint - b.timePoint)
    const laneLastX: number[] = new Array(LANE_COUNT).fill(-Infinity)
    const minX = Math.min(CARD_HALF_WIDTH, width / 2)
    const maxX = Math.max(minX, width - CARD_HALF_WIDTH)
    const visibleElements = new Set<HTMLElement>()
    const reusedIds = new Set<string>()

    sorted.forEach(card => {
        if (card.timePoint > axisMax) return

        const x = Math.min(Math.max(xOf(card.timePoint), minX), maxX)

        let lane = 0
        while (lane < LANE_COUNT && Math.abs(x - laneLastX[lane]) < CARD_HALF_WIDTH * 2 + 8) {
            lane++
        }
        if (lane >= LANE_COUNT) {
            lane = 0
        }
        laneLastX[lane] = x

        let el: HTMLElement | null = null
        if (card.id && !reusedIds.has(card.id)) {
            el = cardElements.get(card.id) ?? null
        }
        if (el) {
            updateCardElement(el, card)
        } else {
            el = createCardElement(card)
            if (card.id && !reusedIds.has(card.id)) {
                cardElements.set(card.id, el)
            }
        }
        if (card.id) {
            reusedIds.add(card.id)
        }
        visibleElements.add(el)

        const left = `${x}px`
        const bottom = `${LANE_BASE_BOTTOM + lane * LANE_SPACING}px`
        if (el.style.left !== left) {
            el.style.left = left
        }
        if (el.style.bottom !== bottom) {
            el.style.bottom = bottom
        }
        if (el.parentElement !== root) {
            root.appendChild(el)
        }
    })

    // 移除已不在时间轴上的卡片
    Array.from(root.children).forEach(child => {
        const el = child as HTMLElement
        if (!el.classList.contains('timeline-card') || visibleElements.has(el)) return
        el.remove()
        const id = el.dataset.cardId
        if (id && cardElements.get(id) === el) {
            cardElements.delete(id)
        }
    })
}

// 与 Visible 列表类似：一批日志可能连续触发多次刷新，合并到下一帧统一重绘
function scheduleRender(): void {
    if (renderScheduled) return
    renderScheduled = true
    requestAnimationFrame(() => {
        renderScheduled = false
        render()
    })
}

function updateCount(): void {
    const countDisplay = document.getElementById('cardCount')
    if (countDisplay) {
        countDisplay.textContent = String(latestCards.filter(card => card.timePoint <= MAX_AXIS_MAX).length)
    }
}

// 初始化时间轴面板：在 DOM 就绪后调用一次
export function initCardsTimeline(): void {
    if (container) return
    const el = document.getElementById('cardsTimeline')
    if (!el) return
    container = el

    resizeObserver = new ResizeObserver(() => scheduleRender())
    resizeObserver.observe(el)
    scheduleRender()
}

// 从 story.cardsLine() 拉取最新卡片并刷新时间轴
export function refreshCardsTimeline(story: any): void {
    if (!story) {
        latestCards = []
        updateCount()
        scheduleRender()
        return
    }

    let raw: any
    try {
        raw = story.cardsLine()
    } catch (e) {
        // 世界尚未就绪等情况下跳过本次刷新
        console.debug('读取 cardsLine 失败:', e)
        return
    }

    latestCards = toJsArray(raw).map((item: any) => ({
        ...parseCardVisible(item?.visible),
        timePoint: Number(item?.timePoint ?? 0),
    }))
    updateCount()
    scheduleRender()
}
