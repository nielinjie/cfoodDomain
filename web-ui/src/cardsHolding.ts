// 左下方卡片展示区：卡片包（story.cardsPackage）和卡片槽（story.cardsSlot）
// 刷新时机与 Cards Line 一致：由 main.ts 在相同位置调用 refreshCardsHolding(story)

import {toJsArray} from './timeline'

interface HoldingCard {
    id: string
    text: string
}

let packageList: HTMLElement | null = null
let slotList: HTMLElement | null = null
let packageCount: HTMLElement | null = null
let slotCount: HTMLElement | null = null
let packageZone: HTMLElement | null = null
let slotZone: HTMLElement | null = null
let mapZone: HTMLElement | null = null
let currentStory: any = null
let latestPackage: HoldingCard[] = []
let latestSlot: HoldingCard[] = []
let renderScheduled = false
let draggingCardId: string | null = null
let renderPendingWhileDragging = false
let onCardsChanged: ((story: any) => void) | null = null

function toCards(raw: any): HoldingCard[] {
    return toJsArray(raw).map((item: any) => ({
        id: String(item?.id ?? ''),
        text: String(item?.text ?? '(unknown card)'),
    }))
}

function createCardElement(card: HoldingCard, draggable: boolean): HTMLElement {
    const el = document.createElement('div')
    el.className = 'holding-card'
    el.title = card.text
    el.textContent = card.text
    el.dataset.cardId = card.id
    if (draggable) {
        el.draggable = true
        el.addEventListener('dragstart', (event) => handleDragStart(event, card.id, el))
    }
    return el
}

function renderList(container: HTMLElement | null, cards: HoldingCard[], draggable: boolean): void {
    if (!container) return
    container.innerHTML = ''
    cards.forEach(card => container.appendChild(createCardElement(card, draggable)))
}

function render(): void {
    // 拖拽过程中不重建 DOM，避免被拖动的元素被移除导致拖拽中断
    if (draggingCardId) {
        renderPendingWhileDragging = true
        return
    }
    renderList(packageList, latestPackage, true)
    renderList(slotList, latestSlot, false)
}

// 与 Visible 列表、时间轴类似：一批日志可能连续触发多次刷新，合并到下一帧统一重绘
function scheduleRender(): void {
    if (renderScheduled) return
    renderScheduled = true
    requestAnimationFrame(() => {
        renderScheduled = false
        render()
    })
}

function updateCount(): void {
    if (packageCount) packageCount.textContent = String(latestPackage.length)
    if (slotCount) slotCount.textContent = String(latestSlot.length)
}

// Kotlin/JS 导出方法参数为 Kotlin List，需要用 KtList.fromJsArray 把 JS 数组转过去
function toKotlinList(ids: string[]): any {
    const domain = (globalThis as any).domain
    const ktList = domain?.kotlin?.collections?.KtList
    if (ktList && typeof ktList.fromJsArray === 'function') {
        return ktList.fromJsArray(ids)
    }
    return ids
}

type DropZone = 'slot' | 'map' | 'package' | 'other'

function dropZoneAt(event: DragEvent): DropZone {
    const el = document.elementFromPoint(event.clientX, event.clientY)
    if (!el) return 'other'
    if (el.closest('#cardsSlotZone')) return 'slot'
    if (el.closest('#worldCanvas')) return 'map'
    if (el.closest('#cardsPackageZone')) return 'package'
    return 'other'
}

function updateDropHighlight(zone: DropZone): void {
    slotZone?.classList.toggle('drag-over', zone === 'slot')
    mapZone?.classList.toggle('drag-over', zone === 'map')
    packageZone?.classList.toggle('reorder-over', zone === 'package')
}

function clearDropHighlight(): void {
    slotZone?.classList.remove('drag-over')
    mapZone?.classList.remove('drag-over')
    packageZone?.classList.remove('reorder-over')
}

function handleDragStart(event: DragEvent, cardId: string, el: HTMLElement): void {
    if (!currentStory) {
        event.preventDefault()
        return
    }
    draggingCardId = cardId
    if (event.dataTransfer) {
        event.dataTransfer.effectAllowed = 'move'
        event.dataTransfer.setData('text/plain', cardId)
    }
    requestAnimationFrame(() => {
        if (draggingCardId === cardId) el.classList.add('dragging')
    })
}

function handleDragOver(event: DragEvent): void {
    if (!draggingCardId) return
    // 允许在任意位置释放：slot/map 视为使用卡片，其余位置视为调整 package 顺序
    event.preventDefault()
    if (event.dataTransfer) {
        event.dataTransfer.dropEffect = 'move'
    }
    updateDropHighlight(dropZoneAt(event))
}

// 按拖放位置计算被拖卡片在 package 中的新顺序
function reorderedPackageIds(draggingId: string, clientX: number, clientY: number): string[] {
    const remaining = latestPackage.map(card => card.id).filter(id => id !== draggingId)
    let insertIndex = remaining.length

    if (packageList) {
        const cards = Array.from(packageList.querySelectorAll<HTMLElement>('.holding-card'))
        let index = 0
        for (const el of cards) {
            const id = el.dataset.cardId
            if (!id || id === draggingId) continue
            const rect = el.getBoundingClientRect()
            const before = clientY < rect.top
                || (clientY <= rect.bottom && clientX < rect.left + rect.width / 2)
            if (before) {
                insertIndex = index
                break
            }
            index++
        }
    }

    remaining.splice(insertIndex, 0, draggingId)
    return remaining
}

function handleDrop(event: DragEvent): void {
    if (!draggingCardId) return
    const cardId = draggingCardId
    const zone = dropZoneAt(event)
    event.preventDefault()
    clearDropHighlight()
    draggingCardId = null
    renderPendingWhileDragging = false

    const story = currentStory
    if (!story) return

    try {
        if (zone === 'slot' || zone === 'map') {
            story.useCard(cardId)
        } else {
            const ids = reorderedPackageIds(cardId, event.clientX, event.clientY)
            story.reorderCards(toKotlinList(ids))
        }
    } catch (e) {
        console.debug('拖拽卡片失败:', e)
    }
    // 与 Cards Line 使用同一刷新入口，保证两者的刷新时机一致
    if (onCardsChanged) {
        onCardsChanged(story)
    } else {
        refreshCardsHolding(story)
    }
}

function handleDragEnd(): void {
    draggingCardId = null
    clearDropHighlight()
    if (renderPendingWhileDragging) {
        renderPendingWhileDragging = false
        scheduleRender()
    }
}

// 初始化卡片展示区：在 DOM 就绪后调用一次，onChanged 用于卡片操作后统一刷新
export function initCardsHolding(onChanged?: (story: any) => void): void {
    if (packageList) return
    onCardsChanged = onChanged ?? null
    packageList = document.getElementById('cardsPackage')
    slotList = document.getElementById('cardsSlot')
    if (!packageList && !slotList) return
    packageCount = document.getElementById('cardsPackageCount')
    slotCount = document.getElementById('cardsSlotCount')
    packageZone = document.getElementById('cardsPackageZone')
    slotZone = document.getElementById('cardsSlotZone')
    mapZone = document.getElementById('worldCanvas')

    document.addEventListener('dragenter', handleDragOver)
    document.addEventListener('dragover', handleDragOver)
    document.addEventListener('drop', handleDrop)
    document.addEventListener('dragend', handleDragEnd)
    scheduleRender()
}

// 从 story.cardsPackage() 与 story.cardsSlot() 拉取最新卡片并刷新展示区
export function refreshCardsHolding(story: any): void {
    if (!story) {
        currentStory = null
        draggingCardId = null
        renderPendingWhileDragging = false
        clearDropHighlight()
        latestPackage = []
        latestSlot = []
        updateCount()
        scheduleRender()
        return
    }

    let rawPackage: any
    let rawSlot: any
    try {
        rawPackage = story.cardsPackage()
        rawSlot = story.cardsSlot()
    } catch (e) {
        // 世界尚未就绪等情况下跳过本次刷新
        console.debug('读取 cardsPackage / cardsSlot 失败:', e)
        return
    }

    currentStory = story
    latestPackage = toCards(rawPackage)
    latestSlot = toCards(rawSlot)
    updateCount()
    scheduleRender()
}
