// Cards 时间轴面板：横向时间轴，按 story.cardsLine() 的结果在轴上渲染即将到来的卡片
// 使用方式：页面初始化时调用 initCardsTimeline()，世界初始化后每次 tick/卡片变化时调用 refreshCardsTimeline(story)

interface TimelineCard {
    id: string
    text: string
    timePoint: number
}

// 时间轴布局常量（与 index.html 中 .cards-timeline 的高度保持一致）
const AXIS_PADDING = 24
const CARD_HALF_WIDTH = 64
const LANE_COUNT = 2
const LANE_BASE_BOTTOM = 46
const LANE_SPACING = 26
const MIN_AXIS_MAX = 20
// 横轴最多显示到 200 tick，超出范围的卡片会被夹到轴的最右端
const MAX_AXIS_MAX = 200

const TICK_STEPS = [1, 2, 5, 10, 20, 50, 100, 200]

let container: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null
let latestCards: TimelineCard[] = []
let renderScheduled = false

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
    el.className = 'timeline-card'
    el.title = `${card.text}（${card.timePoint} tick 后到来）`

    const textSpan = document.createElement('span')
    textSpan.className = 'timeline-card-text'
    textSpan.textContent = card.text
    el.appendChild(textSpan)

    const timeSpan = document.createElement('span')
    timeSpan.className = 'timeline-card-time'
    timeSpan.textContent = `+${card.timePoint}`
    el.appendChild(timeSpan)

    return el
}

function render(): void {
    if (!container) return
    const width = container.clientWidth
    if (width <= 0) return

    container.innerHTML = ''

    const maxTimePoint = latestCards.reduce((max, card) => Math.max(max, card.timePoint), 0)
    const { axisMax, step } = computeScale(maxTimePoint)
    const usable = Math.max(1, width - AXIS_PADDING * 2)
    const xOf = (timePoint: number) => {
        const clamped = Math.min(Math.max(timePoint, 0), axisMax)
        return AXIS_PADDING + (clamped / axisMax) * usable
    }

    // 轴线
    const axis = document.createElement('div')
    axis.className = 'timeline-axis'
    axis.style.left = `${AXIS_PADDING}px`
    axis.style.right = `${AXIS_PADDING}px`
    container.appendChild(axis)

    // 刻度与时间标签
    for (let t = 0; t <= axisMax; t += step) {
        const x = xOf(t)

        const tick = document.createElement('div')
        tick.className = 'timeline-tick'
        tick.style.left = `${x}px`
        container.appendChild(tick)

        const label = document.createElement('span')
        label.className = 'timeline-tick-label'
        label.textContent = t === 0 ? '现在' : `+${t}`
        label.style.left = `${x}px`
        container.appendChild(label)
    }

    // 卡片：按时间点定位，时间相近的卡片分到不同层避免重叠；超出横轴范围的不显示
    const sorted = latestCards.slice().sort((a, b) => a.timePoint - b.timePoint)
    const laneLastX: number[] = new Array(LANE_COUNT).fill(-Infinity)
    const minX = Math.min(CARD_HALF_WIDTH, width / 2)
    const maxX = Math.max(minX, width - CARD_HALF_WIDTH)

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

        const el = createCardElement(card)
        el.style.left = `${x}px`
        el.style.bottom = `${LANE_BASE_BOTTOM + lane * LANE_SPACING}px`
        container.appendChild(el)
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
        id: String(item?.visible?.id ?? ''),
        text: String(item?.visible?.text ?? '(unknow card)'),
        timePoint: Number(item?.timePoint ?? 0),
    }))
    updateCount()
    scheduleRender()
}
