// 运行档位控制：运行/停止状态切换 + 正常/更快/最快三个速度档位
// 包含按钮绑定、状态同步、定时器管理与全局快捷键（空格 运行/停止，1/2/3 切档）
// 使用方式：页面初始化时调用 initRunControl(hooks)，由调用方提供初始化、tick 执行与日志回调

// 运行状态：停止 / 运行
export type RunState = 'stopped' | 'running'

// 运行中的速度档位
export type SpeedGear = 'normal' | 'faster' | 'fastest'

interface SpeedConfig {
    intervalMs: number
    status: string
}

const SPEED_CONFIG: Record<SpeedGear, SpeedConfig> = {
    normal: {intervalMs: 300, status: '运行中（正常）'},
    faster: {intervalMs: 100, status: '运行中（更快）'},
    fastest: {intervalMs: 30, status: '运行中（最快）'},
}

// 快捷键 -> 速度档位
const GEAR_BY_KEY: Record<string, SpeedGear> = {'1': 'normal', '2': 'faster', '3': 'fastest'}

export interface RunControlHooks {
    // 首次运行前确保 world 已就绪，返回 false 表示初始化失败
    prepare: () => Promise<boolean>
    // 每次 tick 的执行体（抛错会停止仿真）
    onTick: () => void
    // 输出日志
    onLog?: (message: string) => void
}

let hooks: RunControlHooks | null = null
let runState: RunState = 'stopped'
let speedGear: SpeedGear = 'faster'
let simulationInterval: ReturnType<typeof setInterval> | null = null

function updateStatus(status: string): void {
    const statusDisplay = document.getElementById('status')
    if (statusDisplay) {
        statusDisplay.textContent = status
    }
}

// 停止/运行状态切换与档位按钮的显示同步
function syncRunControls(): void {
    const runToggleBtn = document.getElementById('runToggleBtn') as HTMLButtonElement | null
    if (runToggleBtn) {
        if (runState === 'running') {
            runToggleBtn.textContent = '⏹️ 停止'
            runToggleBtn.classList.add('running')
        } else {
            runToggleBtn.textContent = '▶️ 运行'
            runToggleBtn.classList.remove('running')
        }
    }

    const gearGroup = document.getElementById('gearGroup')
    if (gearGroup) {
        gearGroup.classList.toggle('inactive', runState !== 'running')
    }
    document.querySelectorAll<HTMLButtonElement>('.gear-btn').forEach(btn => {
        btn.classList.toggle('active', btn.dataset.gear === speedGear)
    })
}

// 停止仿真：停止定时器但保留当前世界与档位记忆
function stopRun(): void {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }
    runState = 'stopped'
    syncRunControls()
    updateStatus('已停止')
}

// 停止仿真（出错调用）：回到停止状态并禁用输入顾客
function stopSimulation(): void {
    stopRun()

    const inputCustomerBtn = document.getElementById('inputCustomerBtn') as HTMLButtonElement | null
    if (inputCustomerBtn) {
        inputCustomerBtn.disabled = true
    }
}

// 按指定档位启动（或切档）仿真：重建定时器以应用新间隔
function startRun(gear: SpeedGear): void {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }

    const config = SPEED_CONFIG[gear]
    runState = 'running'
    speedGear = gear
    syncRunControls()
    updateStatus(config.status)

    simulationInterval = setInterval(() => {
        try {
            hooks?.onTick()
        } catch (error: any) {
            console.error('Tick 错误:', error)
            hooks?.onLog?.(`❌ Tick 错误: ${error.message}`)
            stopSimulation()
        }
    }, config.intervalMs)
}

// 切换运行/停止状态
async function toggleRun(): Promise<void> {
    if (runState === 'running') {
        stopRun()
        hooks?.onLog?.('⏹️  仿真已停止')
        return
    }

    const ready = hooks ? await hooks.prepare() : false
    if (!ready) return

    // 仿真启动后允许手动输入顾客
    const inputCustomerBtn = document.getElementById('inputCustomerBtn') as HTMLButtonElement | null
    if (inputCustomerBtn) {
        inputCustomerBtn.disabled = false
    }

    hooks?.onLog?.('🚀 启动仿真...')
    startRun(speedGear)
}

// 选择速度档位：运行中立即切档，停止状态下仅记住档位
function selectGear(gear: SpeedGear): void {
    if (!SPEED_CONFIG[gear]) return
    speedGear = gear
    if (runState === 'running') {
        startRun(gear)
    } else {
        syncRunControls()
    }
}

// 初始化运行档位控制：绑定按钮与全局快捷键（捕获阶段监听，不受焦点位置影响）
export function initRunControl(controlHooks: RunControlHooks): void {
    if (hooks) return
    hooks = controlHooks

    const runToggleBtn = document.getElementById('runToggleBtn')
    if (runToggleBtn) {
        runToggleBtn.addEventListener('click', (e: Event) => {
            e.preventDefault()
            void toggleRun()
        })
    }

    document.querySelectorAll<HTMLButtonElement>('.gear-btn').forEach(btn => {
        btn.addEventListener('click', (e: Event) => {
            e.preventDefault()
            selectGear(btn.dataset.gear as SpeedGear)
        })
    })

    // 全局快捷键：空格 运行/停止，1/2/3 切换速度档位（正常/更快/最快）
    // 处理时阻止焦点控件对按键的原生行为，避免重复触发
    window.addEventListener('keydown', (e: KeyboardEvent) => {
        if (e.repeat || e.ctrlKey || e.metaKey || e.altKey) return

        if (e.code === 'Space') {
            e.preventDefault()
            e.stopPropagation()
            runToggleBtn?.click()
            return
        }

        const gear = GEAR_BY_KEY[e.key]
        if (gear) {
            e.preventDefault()
            e.stopPropagation()
            document.querySelector<HTMLButtonElement>(`.gear-btn[data-gear="${gear}"]`)?.click()
        }
    }, true)

    syncRunControls()
}
