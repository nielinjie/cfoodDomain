// 左下方卡片展示区：卡片包（story.cardsPackage）和卡片槽（story.cardsSlot）
// 刷新时机与 Cards Line 一致：由 main.ts 在相同位置调用 refreshCardsHolding(story)

import {cardTooltip, parseCardVisible, toJsArray, type CardVisible} from './timeline'

type HoldingCard = CardVisible

let packageList: HTMLElement | null = null
let slotList: HTMLElement | null = null
let packageCount: HTMLElement | null = null
let slotCount: HTMLElement | null = null
let slotState: HTMLElement | null = null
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

// 卡片包上方的「自动使用」开关（对应 story.autoUseInPackage），默认开启
let autoUseToggle: HTMLInputElement | null = null
let autoUseInPackage = true
// 已下发开关状态的 story 实例：世界重建（新 Story 对象）后需重新下发
let autoUseAppliedStory: any = null

function toCards(raw: any): HoldingCard[] {
    return toJsArray(raw).map((item: any) => parseCardVisible(item))
}

function createCardElement(card: HoldingCard, draggable: boolean): HTMLElement {
    const el = document.createElement('div')
    el.className = `holding-card faction-${card.faction}`
    el.title = cardTooltip(card)
    el.dataset.cardId = card.id

    const briefSpan = document.createElement('span')
    briefSpan.className = 'holding-card-brief'
    briefSpan.textContent = card.brief
    el.appendChild(briefSpan)

    const textSpan = document.createElement('span')
    textSpan.className = 'holding-card-text'
    textSpan.textContent = card.text
    el.appendChild(textSpan)

    const levelSpan = document.createElement('span')
    levelSpan.className = 'holding-card-level'
    levelSpan.textContent = `Lv.${card.level}`
    el.appendChild(levelSpan)

    if (draggable) {
        el.draggable = true
        el.addEventListener('dragstart', (event) => handleDragStart(event, card.id, el))
        // 双击卡片包中的卡片直接使用
        el.addEventListener('dblclick', (event) => {
            event.preventDefault()
            handleUseCard(card.id)
        })
    }
    return el
}

// 原地更新已有卡片元素内容，保持元素本身不变（避免重建 DOM 导致双击丢失）
function updateCardElement(el: HTMLElement, card: HoldingCard): void {
    const factionClass = `faction-${card.faction}`
    if (!el.classList.contains(factionClass)) {
        el.classList.remove('faction-positive', 'faction-negative', 'faction-neutral')
        el.classList.add(factionClass)
    }

    const tooltip = cardTooltip(card)
    if (el.title !== tooltip) {
        el.title = tooltip
    }

    const briefSpan = el.querySelector<HTMLElement>('.holding-card-brief')
    if (briefSpan && briefSpan.textContent !== card.brief) {
        briefSpan.textContent = card.brief
    }

    const textSpan = el.querySelector<HTMLElement>('.holding-card-text')
    if (textSpan && textSpan.textContent !== card.text) {
        textSpan.textContent = card.text
    }

    const levelSpan = el.querySelector<HTMLElement>('.holding-card-level')
    const levelText = `Lv.${card.level}`
    if (levelSpan && levelSpan.textContent !== levelText) {
        levelSpan.textContent = levelText
    }
}

// 按 cardId 复用已有元素、只增删变化项，保持列表稳定
function renderList(container: HTMLElement | null, cards: HoldingCard[], draggable: boolean): void {
    if (!container) return

    const existingById = new Map<string, HTMLElement>()
    Array.from(container.children).forEach(child => {
        const el = child as HTMLElement
        const id = el.dataset.cardId
        if (id) existingById.set(id, el)
    })

    const usedIds = new Set<string>()
    cards.forEach((card, index) => {
        let el: HTMLElement | null = null
        if (!usedIds.has(card.id)) {
            el = existingById.get(card.id) ?? null
        }
        if (el) {
            updateCardElement(el, card)
        } else {
            el = createCardElement(card, draggable)
        }
        usedIds.add(card.id)

        if (container.children[index] !== el) {
            container.insertBefore(el, container.children[index] ?? null)
        }
    })

    // 移除不再存在的卡片
    Array.from(container.children).forEach((child, index) => {
        if (index >= cards.length) {
            child.remove()
        }
    })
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

// 卡片槽容量状态（story.cardSlotVisible，形如 "当前/上限"）
function updateSlotState(state: string): void {
    if (slotState && slotState.textContent !== state) {
        slotState.textContent = state
    }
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

// 卡片操作后统一刷新（调用方传入的 onCardsChanged 会同时刷新 Cards Line）
function refreshAfterCardChange(story: any): void {
    if (onCardsChanged) {
        onCardsChanged(story)
    } else {
        refreshCardsHolding(story)
    }
}

// 双击使用卡片包中的卡片
function handleUseCard(cardId: string): void {
    const story = currentStory
    if (!story) return

    try {
        story.useCard(cardId)
    } catch (e) {
        console.debug('使用卡片失败:', e)
    }
    refreshAfterCardChange(story)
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
    refreshAfterCardChange(story)
}

function handleDragEnd(): void {
    draggingCardId = null
    clearDropHighlight()
    if (renderPendingWhileDragging) {
        renderPendingWhileDragging = false
        scheduleRender()
    }
}

// 把开关状态下发给 story.autoUseInPackage；同一 story 实例默认只下发一次
function applyAutoUseToStory(story: any, force = false): void {
    if (!story) return
    if (!force && autoUseAppliedStory === story) return
    try {
        story.autoUseInPackage(autoUseInPackage)
        autoUseAppliedStory = story
    } catch (e) {
        console.debug('设置 autoUseInPackage 失败:', e)
    }
}

// 开关切换：下发状态并刷新卡片展示（打开时可能立即将卡片包中的卡片移入卡片槽）
function handleAutoUseChange(): void {
    autoUseInPackage = autoUseToggle?.checked ?? autoUseInPackage
    const story = currentStory
    if (!story) return
    applyAutoUseToStory(story, true)
    refreshAfterCardChange(story)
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
    slotState = document.getElementById('cardsSlotState')
    packageZone = document.getElementById('cardsPackageZone')
    slotZone = document.getElementById('cardsSlotZone')
    mapZone = document.getElementById('worldCanvas')

    autoUseToggle = document.getElementById('autoUseInPackageToggle') as HTMLInputElement | null
    if (autoUseToggle) {
        autoUseToggle.checked = autoUseInPackage
        autoUseToggle.addEventListener('change', handleAutoUseChange)
    }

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
        autoUseAppliedStory = null
        draggingCardId = null
        renderPendingWhileDragging = false
        clearDropHighlight()
        latestPackage = []
        latestSlot = []
        updateCount()
        updateSlotState('0/0')
        scheduleRender()
        return
    }

    // 新世界重建后把开关状态同步给当前 story；若开关为开，会立即把卡片包卡片移入卡片槽，需在读取前完成
    applyAutoUseToStory(story)

    let rawPackage: any
    let rawSlot: any
    let rawSlotState: string
    try {
        rawPackage = story.cardsPackage()
        rawSlot = story.cardsSlot()
        rawSlotState = story.cardSlotVisible()
    } catch (e) {
        // 世界尚未就绪等情况下跳过本次刷新
        console.debug('读取 cardsPackage / cardsSlot 失败:', e)
        return
    }

    currentStory = story
    latestPackage = toCards(rawPackage)
    latestSlot = toCards(rawSlot)
    updateCount()
    updateSlotState(rawSlotState)
    scheduleRender()
}
