// 世界画布：用 Konva 把 Visible 列表中的物体按 geometry（形状/大小）与 physics（位置）绘制出来
// 刷新时机与 Visible 列表一致：世界重建 reset 时清空，Visible 新增/更新时重绘

import Konva from 'konva'
import {
    extractBiologyPercent,
    extractProgressPercent,
    getVisibleItems,
    onVisibleChange,
    setSelectedVisible,
    type VisibleItem,
} from './visibles'

// 地图在世界坐标中的尺寸：默认值与 web-ui/src/map.json 保持一致，初始化世界时由 setWorldSize 同步
let mapWidth = 200
let mapHeight = 200

// geometry 的 width/height 是相对尺寸，绘制时放大一些以便肉眼可见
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

// 缩放范围：1 表示整张地图适配画布（铺满可见区域）
const MIN_ZOOM = 1
const MAX_ZOOM = 16
const ZOOM_BUTTON_FACTOR = 1.25
// 滚轮 deltaY 换算成缩放倍数的灵敏度
const WHEEL_ZOOM_SENSITIVITY = 0.0015
// 拖拽超过该像素距离视为平移地图，不触发点击选中
const PAN_CLICK_TOLERANCE = 4

let stage: Konva.Stage | null = null
let layer: Konva.Layer | null = null
let container: HTMLElement | null = null
let resizeObserver: ResizeObserver | null = null

// 最近一次的 Visible 快照
let latestItems: VisibleItem[] = []
let renderScheduled = false

// 视口：维护地图世界坐标与界面展示像素的对应关系
// zoom 是相对「整图适配画布」的缩放倍数；centerX/centerY 是视口中心对应的地图世界坐标
interface Viewport {
    zoom: number
    centerX: number
    centerY: number
}

const viewport: Viewport = {
    zoom: 1,
    centerX: mapWidth / 2,
    centerY: mapHeight / 2,
}

// 世界坐标到画布像素的变换
interface ViewTransform {
    // 每 1 个世界坐标单位对应的画布像素数
    scale: number
    // 世界原点 (0, 0) 对应的画布像素坐标
    offsetX: number
    offsetY: number
}

// 拖拽平移状态
let panState: {
    pointerId: number
    startX: number
    startY: number
    startCenterX: number
    startCenterY: number
    moved: boolean
} | null = null
// 平移拖拽结束后抑制紧随其后的 click 选中
let suppressClick = false

// 同一点连续点击的轮流选中状态
let lastClick: { x: number; y: number; ids: string[]; index: number } | null = null

// 读取生命/魔法值：null/undefined 或 100（满值）时不在画布上展示，其余限制在 0~100
function extractBiologyValue(value: unknown): number | null {
    const clamped = extractBiologyPercent(value)
    return clamped === 100 ? null : clamped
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

// geometry 换算成画布上的像素尺寸：宽高分别换算，并保证最小可见尺寸
function shapeSizeOf(geometry: { width: number; height: number }, scale: number): { width: number; height: number } {
    return {
        width: Math.max(MIN_SHAPE_PX, geometry.width * scale * SIZE_BOOST),
        height: Math.max(MIN_SHAPE_PX, geometry.height * scale * SIZE_BOOST),
    }
}

// 面积用于同层级内的绘制顺序与命中优先级：大物体先画，小物体在上层
function areaOf(item: VisibleItem): number {
    const geometry = item.geometry
    return geometry ? geometry.width * geometry.height : 0
}

// physics.z 是层级：z 越小越在下层，缺省视为 0
function zOf(item: VisibleItem): number {
    return item.physics?.z ?? 0
}

function measure(): { width: number; height: number } {
    if (!container) return { width: 1, height: 1 }
    const rect = container.getBoundingClientRect()
    return {
        width: Math.max(1, Math.floor(rect.width)),
        height: Math.max(1, Math.floor(rect.height)),
    }
}

// 整张地图适配画布时的基准比例（zoom = 1）
function fitScaleOf(width: number, height: number): number {
    const padding = 12
    const availWidth = Math.max(1, width - padding * 2)
    const availHeight = Math.max(1, height - padding * 2)
    return Math.min(availWidth / mapWidth, availHeight / mapHeight)
}

// 当前视口变换：由画布像素尺寸、地图尺寸、缩放倍数与视口中心共同决定
function currentTransform(): ViewTransform {
    const { width, height } = stage ? stage.size() : measure()
    const scale = fitScaleOf(width, height) * viewport.zoom
    return {
        scale,
        offsetX: width / 2 - viewport.centerX * scale,
        offsetY: height / 2 - viewport.centerY * scale,
    }
}

// 世界坐标 -> 画布像素
function worldToScreen(wx: number, wy: number, transform: ViewTransform): { x: number; y: number } {
    return {
        x: transform.offsetX + wx * transform.scale,
        y: transform.offsetY + wy * transform.scale,
    }
}

// 画布像素 -> 世界坐标
function screenToWorld(sx: number, sy: number, transform: ViewTransform): { x: number; y: number } {
    return {
        x: (sx - transform.offsetX) / transform.scale,
        y: (sy - transform.offsetY) / transform.scale,
    }
}

// 限制视口中心不超出地图范围，避免地图被拖出画面
function clampViewportCenter(): void {
    viewport.centerX = Math.min(mapWidth, Math.max(0, viewport.centerX))
    viewport.centerY = Math.min(mapHeight, Math.max(0, viewport.centerY))
}

function drawItem(item: VisibleItem, transform: ViewTransform): Konva.Group | null {
    if (!item.geometry || !item.physics) return null

    const { x: cx, y: cy } = worldToScreen(item.physics.x, item.physics.y, transform)
    const size = shapeSizeOf(item.geometry, transform.scale)
    const top = cy - size.height / 2
    const bottom = cy + size.height / 2
    const fill = fillColorOf(item)

    const group = new Konva.Group({ listening: false })

    if (item.geometry.model === 'rectangle') {
        group.add(new Konva.Rect({
            x: cx - size.width / 2,
            y: top,
            width: size.width,
            height: size.height,
            fill,
            stroke: '#ffffff',
            strokeWidth: 1,
            cornerRadius: 2,
        }))
    } else {
        group.add(new Konva.Circle({
            x: cx,
            y: cy,
            radius: size.width / 2,
            fill,
            stroke: '#ffffff',
            strokeWidth: 1,
        }))
    }

    // 物体上方的条：从下往上依次为进度条（绿）、生命条（红）、魔法条（蓝）
    const barWidth = Math.max(size.width, PROGRESS_BAR_MIN_WIDTH)
    const barX = cx - barWidth / 2
    let barY = top - PROGRESS_BAR_GAP - PROGRESS_BAR_HEIGHT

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
        y: bottom + 2,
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

    const transform = currentTransform()
    const { scale, offsetX, offsetY } = transform

    // 世界边界框，便于判断物体所在范围
    layer.add(new Konva.Rect({
        x: offsetX,
        y: offsetY,
        width: mapWidth * scale,
        height: mapHeight * scale,
        stroke: '#ced4da',
        strokeWidth: 1,
        dash: [4, 4],
        listening: false,
    }))

    // 按层级从下到上绘制：z 小的先画；同层内大物体先画、小物体后画，避免小物体被覆盖
    const drawable = latestItems
        .filter(item => item.existed !== false && item.geometry && item.physics)
        .sort((a, b) => {
            const zDiff = zOf(a) - zOf(b)
            return zDiff !== 0 ? zDiff : areaOf(b) - areaOf(a)
        })

    drawable.forEach(item => {
        const node = drawItem(item, transform)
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
    const transform = currentTransform()
    const hits: VisibleItem[] = []

    latestItems.forEach(item => {
        if (item.existed === false || !item.geometry || !item.physics) return
        const { x: cx, y: cy } = worldToScreen(item.physics.x, item.physics.y, transform)
        const size = shapeSizeOf(item.geometry, transform.scale)
        const dx = x - cx
        const dy = y - cy
        const inShape = item.geometry.model === 'rectangle'
            ? Math.abs(dx) <= size.width / 2 + HIT_PADDING && Math.abs(dy) <= size.height / 2 + HIT_PADDING
            : dx * dx + dy * dy <= (size.width / 2 + HIT_PADDING) ** 2
        if (inShape) hits.push(item)
    })

    // 命中列表按绘制层级自上而下：z 大的优先；同层内小物体优先（最上层优先）
    return hits.sort((a, b) => {
        const zDiff = zOf(b) - zOf(a)
        return zDiff !== 0 ? zDiff : areaOf(a) - areaOf(b)
    })
}

// 画布点击：选中命中的对象；同一点有多个对象时连续点击轮流选中；点空白处取消选中
function handleStageClick(): void {
    if (!stage) return
    // 平移拖拽刚结束时抑制一次 click，避免误选中
    if (suppressClick) {
        suppressClick = false
        return
    }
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

// 更新缩放控件（百分比文本、按钮可用状态）与画布光标
function updateZoomControls(): void {
    const label = document.getElementById('worldZoomLabel')
    if (label) {
        label.textContent = `${Math.round(viewport.zoom * 100)}%`
    }
    const zoomOutBtn = document.getElementById('worldZoomOutBtn') as HTMLButtonElement | null
    if (zoomOutBtn) zoomOutBtn.disabled = viewport.zoom <= MIN_ZOOM
    const zoomInBtn = document.getElementById('worldZoomInBtn') as HTMLButtonElement | null
    if (zoomInBtn) zoomInBtn.disabled = viewport.zoom >= MAX_ZOOM
    if (container) container.style.cursor = viewport.zoom > MIN_ZOOM ? 'grab' : ''
}

// 以画布上的某个像素点为锚点缩放：锚点下的世界坐标保持不动
function zoomAt(screenX: number, screenY: number, targetZoom: number): void {
    if (!stage) return
    const nextZoom = Math.min(MAX_ZOOM, Math.max(MIN_ZOOM, targetZoom))
    if (nextZoom === viewport.zoom) return

    const { width, height } = stage.size()
    const anchor = screenToWorld(screenX, screenY, currentTransform())
    const nextScale = fitScaleOf(width, height) * nextZoom

    viewport.zoom = nextZoom
    if (nextZoom <= MIN_ZOOM) {
        // 缩回整图适配时回到地图中心
        viewport.centerX = mapWidth / 2
        viewport.centerY = mapHeight / 2
    } else {
        // 调整视口中心，使锚点下的世界坐标仍停留在原像素位置
        viewport.centerX = anchor.x + (width / 2 - screenX) / nextScale
        viewport.centerY = anchor.y + (height / 2 - screenY) / nextScale
        clampViewportCenter()
    }

    lastClick = null
    updateZoomControls()
    scheduleRender()
}

// 以视口中心为锚点缩放（缩放按钮使用）
function zoomBy(factor: number): void {
    if (!stage) return
    zoomAt(stage.width() / 2, stage.height() / 2, viewport.zoom * factor)
}

// 重置视口：回到整图适配并居中
function resetViewport(): void {
    viewport.zoom = 1
    viewport.centerX = mapWidth / 2
    viewport.centerY = mapHeight / 2
    lastClick = null
    updateZoomControls()
    scheduleRender()
}

// 同步地图尺寸（来自 map.json）：更新地图范围并重置视口
export function setWorldSize(width: number, height: number): void {
    if (!(width > 0) || !(height > 0)) return
    mapWidth = width
    mapHeight = height
    viewport.zoom = 1
    viewport.centerX = mapWidth / 2
    viewport.centerY = mapHeight / 2
    lastClick = null
    updateZoomControls()
    scheduleRender()
}

// 滚轮缩放：以光标所在位置为锚点
function handleWheel(event: WheelEvent): void {
    if (!stage || !container) return
    event.preventDefault()
    const rect = container.getBoundingClientRect()
    const deltaY = event.deltaY * (event.deltaMode === 1 ? 16 : event.deltaMode === 2 ? 100 : 1)
    const factor = Math.exp(-deltaY * WHEEL_ZOOM_SENSITIVITY)
    zoomAt(event.clientX - rect.left, event.clientY - rect.top, viewport.zoom * factor)
}

// 拖拽平移：放大后按住左键拖动地图
function handlePanStart(event: PointerEvent): void {
    if (!stage || !container) return
    if (event.button !== 0) return
    const target = event.target as Element | null
    if (target?.closest('.world-zoom-controls')) return
    suppressClick = false
    if (viewport.zoom <= MIN_ZOOM) return
    panState = {
        pointerId: event.pointerId,
        startX: event.clientX,
        startY: event.clientY,
        startCenterX: viewport.centerX,
        startCenterY: viewport.centerY,
        moved: false,
    }
    container.style.cursor = 'grabbing'
}

function handlePanMove(event: PointerEvent): void {
    if (!panState || event.pointerId !== panState.pointerId) return
    const dx = event.clientX - panState.startX
    const dy = event.clientY - panState.startY
    if (!panState.moved && Math.hypot(dx, dy) <= PAN_CLICK_TOLERANCE) return
    panState.moved = true
    suppressClick = true
    const { scale } = currentTransform()
    viewport.centerX = panState.startCenterX - dx / scale
    viewport.centerY = panState.startCenterY - dy / scale
    clampViewportCenter()
    lastClick = null
    scheduleRender()
}

function handlePanEnd(event: PointerEvent): void {
    if (!panState || event.pointerId !== panState.pointerId) return
    panState = null
    updateZoomControls()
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

    // 滚轮缩放（以光标位置为锚点）与拖拽平移
    container.addEventListener('wheel', handleWheel, { passive: false })
    container.addEventListener('pointerdown', handlePanStart)
    window.addEventListener('pointermove', handlePanMove)
    window.addEventListener('pointerup', handlePanEnd)
    window.addEventListener('pointercancel', handlePanEnd)

    // 缩放控件
    document.getElementById('worldZoomInBtn')?.addEventListener('click', () => zoomBy(ZOOM_BUTTON_FACTOR))
    document.getElementById('worldZoomOutBtn')?.addEventListener('click', () => zoomBy(1 / ZOOM_BUTTON_FACTOR))
    document.getElementById('worldZoomResetBtn')?.addEventListener('click', resetViewport)
    document.getElementById('worldZoomLabel')?.addEventListener('click', resetViewport)
    updateZoomControls()

    // 刷新时机参照 Visible 列表：内容变化即重绘（reset 后快照为空，画布自然清空）
    latestItems = getVisibleItems()
    onVisibleChange((items) => {
        latestItems = items
        scheduleRender()
    })
    scheduleRender()
}
