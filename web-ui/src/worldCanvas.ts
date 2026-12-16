// 世界画布：用 Konva 把 Visible 列表中的物体按 geometry（形状/大小）与 physics（位置）绘制出来
// 刷新时机与 Visible 列表一致：世界重建 reset 时清空，Visible 新增/更新时重绘

import Konva from 'konva'
import { getVisibleItems, onVisibleChange, type VisibleItem } from './visibles'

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

let stage: Konva.Stage | null = null
let layer: Konva.Layer | null = null
let container: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null

// 最近一次的 Visible 快照
let latestItems: VisibleItem[] = []
let renderScheduled = false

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

    // 进度条：位于物体上方
    const percent = extractProgressPercent(item.progress)
    if (percent !== null) {
        const barWidth = Math.max(diameter, PROGRESS_BAR_MIN_WIDTH)
        const barX = cx - barWidth / 2
        const barY = cy - radius - PROGRESS_BAR_GAP - PROGRESS_BAR_HEIGHT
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
                fill: PROGRESS_BAR_FILL,
                cornerRadius: PROGRESS_BAR_HEIGHT / 2,
            }))
        }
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

    // 刷新时机参照 Visible 列表：内容变化即重绘（reset 后快照为空，画布自然清空）
    latestItems = getVisibleItems()
    onVisibleChange((items) => {
        latestItems = items
        scheduleRender()
    })
    scheduleRender()
}
