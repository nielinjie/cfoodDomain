// 世界画布：用 Konva 把 Visible 列表中的物体按 geometry（形状/大小）与 physics（位置）绘制出来
// 刷新时机与 Visible 列表一致：世界重建 reset 时清空，Visible 新增/更新时重绘

import Konva from 'konva'
import { getVisibleItems, onVisibleChange, setSelectedVisible, type VisibleItem } from './visibles'

// 世界坐标范围，与 web-ui/src/map.json 中 map.width / map.height 保持一致
const WORLD_WIDTH = 200
const WORLD_HEIGHT = 200

// geometry.size 是相对尺寸，绘制时放大一些以便肉眼可见
const SIZE_BOOST = 2.5
const MIN_SHAPE_PX = 6
const LABEL_FONT_SIZE = 11
const LABEL_WIDTH = 90

// 物体上方进度条：细细的横向条
const PROGRESS_BAR_HEIGHT = 3
const PROGRESS_BAR_MIN_WIDTH = 18
const PROGRESS_BAR_GAP = 4
const PROGRESS_BAR_TRACK = '#dee2e6'
const PROGRESS_BAR_FILL = '#28a745'

// 生命/魔法条：样式参照进度条，叠放在进度条上方
const LIFE_BAR_FILL = '#dc3545'
const MANA_BAR_FILL = '#0d6efd'
const BIOLOGY_BAR_GAP = 2

// 点击命中检测：容许多点几像素，方便点中较小物体
const HIT_PADDING = 2
// 连续点击同一位置时判定为“同一点”的像素阈值
const CLICK_CYCLE_TOLERANCE = 6

let stage: Konva.Stage | null = null
let layer: Konva.Layer | null = null
let container: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null

// 最近一次的 Visible 快照
let latestItems: VisibleItem[] = []
let renderScheduled = false

// 上次渲染使用的坐标变换，用于点击命中检测
let lastTransform: { scale: number; offsetX: number; offsetY: number } | null = null

// 同一点连续点击的轮流选中状态
let lastClick: { x: number; y: number; ids: string[]; index: number } | null = null

// 从 Visible.progress.values 中取进度百分比（0~100）
// Kotlin/JS 的 Map 不是原生 JS Map，优先用 asJsReadonlyMapView() 转成可遍历视图
function extractProgressPercent(progress: any): number | null {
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

// 读取生命/魔法值：null/undefined 或 100（满值）时不展示，其余限制在 0~100
function extractBiologyValue(value: unknown): number | null {
    if (value === null || value === undefined) return null
    const num = Number(value)
    if (!Number.isFinite(num)) return null
    const clamped = Math.max(0, Math.min(100, num))
    if (clamped === 100) return null
    return clamped
}

// 在指定位置画一条百分比条（进度/生命/魔法通用）
function addBar(group: Konva.Group, barX: number, barY: number, barWidth: number, percent: number, fill: string): void {
    group.add(new Konva.Rect({
        x: barX,
        y: barY,
        width: barWidth,
        height: PROGRESS_BAR_HEIGHT,
        fill: PROGRESS_BAR_TRACK,
        cornerRadius: PROGRESS_BAR_HEIGHT / 2,
    }))
    if (percent > 0) {
        group.add(new Konva.Rect({
            x: barX,
            y: barY,
            width: barWidth * (percent / 100),
            height: PROGRESS_BAR_HEIGHT,
            fill,
            cornerRadius: PROGRESS_BAR_HEIGHT / 2,
        }))
    }
}

// 形状配色：矩形（设施）与圆形（人/物）
function fillColorOf(item: VisibleItem): string {
    switch (item.geometry?.model) {
        case 'rectangle':
            return '#6f42c1'
        case 'circle':
            return '#17a2b8'
        default:
            return '#495057'
    }
}

function measure(): { width: number; height: number } {
    if (!container) return { width: 1, height: 1 }
    const rect = container.getBoundingClientRect()
    return {
        width: Math.max(1, Math.floor(rect.width)),
        height: Math.max(1, Math.floor(rect.height)),
    }
}

// 计算世界坐标到画布坐标的缩放与居中偏移
function computeTransform(width: number, height: number): { scale: number; offsetX: number; offsetY: number } {
    const padding = 12
    const availWidth = Math.max(1, width - padding * 2)
    const availHeight = Math.max(1, height - padding * 2)
    const scale = Math.min(availWidth / WORLD_WIDTH, availHeight / WORLD_HEIGHT)
    const offsetX = (width - WORLD_WIDTH * scale) / 2
    const offsetY = (height - WORLD_HEIGHT * scale) / 2
    return { scale, offsetX, offsetY }
}

function drawItem(item: VisibleItem, scale: number, offsetX: number, offsetY: number): Konva.Group | null {
    if (!item.geometry || !item.physics) return null

    const cx = offsetX + item.physics.x * scale
    const cy = offsetY + item.physics.y * scale
    const diameter = Math.max(MIN_SHAPE_PX, item.geometry.size * scale * SIZE_BOOST)
    const radius = diameter / 2
    const fill = fillColorOf(item)

    const group = new Konva.Group({ listening: false })

    if (item.geometry.model === 'rectangle') {
        group.add(new Konva.Rect({
            x: cx - radius,
            y: cy - radius,
            width: diameter,
            height: diameter,
            fill,
            stroke: '#ffffff',
            strokeWidth: 1,
            cornerRadius: 2,
        }))
    } else {
        group.add(new Konva.Circle({
            x: cx,
            y: cy,
            radius,
            fill,
            stroke: '#ffffff',
            strokeWidth: 1,
        }))
    }

    // 物体上方的条：从下往上依次为进度条（绿）、生命条（红）、魔法条（蓝）
    const barWidth = Math.max(diameter, PROGRESS_BAR_MIN_WIDTH)
    const barX = cx - barWidth / 2
    let barY = cy - radius - PROGRESS_BAR_GAP - PROGRESS_BAR_HEIGHT

    const percent = extractProgressPercent(item.progress)
    if (percent !== null) {
        addBar(group, barX, barY, barWidth, percent, PROGRESS_BAR_FILL)
        barY -= PROGRESS_BAR_HEIGHT + BIOLOGY_BAR_GAP
    }

    const life = extractBiologyValue(item.biology?.red)
    if (life !== null) {
        addBar(group, barX, barY, barWidth, life, LIFE_BAR_FILL)
        barY -= PROGRESS_BAR_HEIGHT + BIOLOGY_BAR_GAP
    }

    const mana = extractBiologyValue(item.biology?.blue)
    if (mana !== null) {
        addBar(group, barX, barY, barWidth, mana, MANA_BAR_FILL)
    }

    group.add(new Konva.Text({
        text: item.text,
        x: cx - LABEL_WIDTH / 2,
        y: cy + radius + 2,
        width: LABEL_WIDTH,
        align: 'center',
        fontSize: LABEL_FONT_SIZE,
        fontFamily: '-apple-system, BlinkMacSystemFont, Segoe UI, sans-serif',
        fill: '#343a40',
        wrap: 'none',
        ellipsis: true,
    }))

    return group
}

function render(): void {
    if (!stage || !layer) return

    layer.destroyChildren()

    const { width, height } = stage.size()
    const { scale, offsetX, offsetY } = computeTransform(width, height)
    lastTransform = {scale, offsetX, offsetY}

    // 世界边界框，便于判断物体所在范围
    layer.add(new Konva.Rect({
        x: offsetX,
        y: offsetY,
        width: WORLD_WIDTH * scale,
        height: WORLD_HEIGHT * scale,
        stroke: '#ced4da',
        strokeWidth: 1,
        dash: [4, 4],
        listening: false,
    }))

    // 大物体先画、小物体后画，避免小物体被覆盖
    const drawable = latestItems
        .filter(item => item.existed !== false && item.geometry && item.physics)
        .sort((a, b) => (b.geometry?.size ?? 0) - (a.geometry?.size ?? 0))

    drawable.forEach(item => {
        const node = drawItem(item, scale, offsetX, offsetY)
        if (node) layer!.add(node)
    })

    stage.batchDraw()
}

// 与 Visible 列表同一批日志可能连续触发多次，合并到下一帧统一重绘
function scheduleRender(): void {
    if (renderScheduled) return
    renderScheduled = true
    requestAnimationFrame(() => {
        renderScheduled = false
        render()
    })
}

// 命中检测：返回点击位置包含的所有物体（按绘制层级从上到下：小物体优先）
function hitTestCandidates(x: number, y: number): VisibleItem[] {
    if (!lastTransform) return []
    const {scale, offsetX, offsetY} = lastTransform
    const hits: VisibleItem[] = []

    latestItems.forEach(item => {
        if (item.existed === false || !item.geometry || !item.physics) return
        const cx = offsetX + item.physics.x * scale
        const cy = offsetY + item.physics.y * scale
        const diameter = Math.max(MIN_SHAPE_PX, item.geometry.size * scale * SIZE_BOOST)
        const radius = diameter / 2 + HIT_PADDING
        const dx = x - cx
        const dy = y - cy
        const inShape = item.geometry.model === 'rectangle'
            ? Math.abs(dx) <= radius && Math.abs(dy) <= radius
            : dx * dx + dy * dy <= radius * radius
        if (inShape) hits.push(item)
    })

    // 绘制时按尺寸从大到小排列（小物体在上层），命中列表同样按从小到大优先（最上层优先）
    return hits.sort((a, b) => (a.geometry?.size ?? 0) - (b.geometry?.size ?? 0))
}

// 画布点击：选中命中的对象；同一点有多个对象时连续点击轮流选中；点空白处取消选中
function handleStageClick(): void {
    if (!stage) return
    const pos = stage.getPointerPosition()
    if (!pos) return

    const candidates = hitTestCandidates(pos.x, pos.y)
    if (candidates.length === 0) {
        lastClick = null
        setSelectedVisible(null)
        return
    }

    const ids = candidates.map(item => item.id)
    const sameSpot = lastClick !== null
        && Math.hypot(pos.x - lastClick.x, pos.y - lastClick.y) <= CLICK_CYCLE_TOLERANCE
        && lastClick.ids.join('|') === ids.join('|')

    const index = sameSpot && lastClick
        ? (lastClick.index + 1) % candidates.length
        : 0
    lastClick = {x: pos.x, y: pos.y, ids, index}
    setSelectedVisible(ids[index])
}

function handleResize(): void {
    if (!stage) return
    const { width, height } = measure()
    if (width === stage.width() && height === stage.height()) return
    stage.size({ width, height })
    scheduleRender()
}

// 初始化画布：在 DOM 就绪后调用一次
export function initWorldCanvas(): void {
    if (stage) return
    const el = document.getElementById('worldCanvas')
    if (!el) return
    container = el

    const { width, height } = measure()
    stage = new Konva.Stage({
        container: el,
        width,
        height,
    })
    layer = new Konva.Layer()
    stage.add(layer)

    resizeObserver = new ResizeObserver(() => handleResize())
    resizeObserver.observe(el)

    // 点击画布选中对象（同一位置多个对象时连续点击轮流选中）
    stage.on('click tap', handleStageClick)

    // 刷新时机参照 Visible 列表：内容变化即重绘（reset 后快照为空，画布自然清空）
    latestItems = getVisibleItems()
    onVisibleChange((items) => {
        latestItems = items
        scheduleRender()
    })
    scheduleRender()
}
