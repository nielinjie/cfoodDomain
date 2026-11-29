// DomainJSModule 已经通过 index.html 中的 <script> 标签加载到全局对象
// UMD 模块导出到 window["domain-js"].xyz
const domainJsExport = globalThis['domain-js']



let storyF = domainJsExport.xyz?.nietongxue?.cfood?.domain?.world?.Story
let story = null
// 全局变量
let world = null
let tickCount = 0
let simulationInterval = null
let isRunning = false

// 初始化页面
document.addEventListener('DOMContentLoaded', () => {
    initDemoPage()
})

function initDemoPage() {


    // 获取页面元素
    const outputDiv = document.getElementById('output')
    const actionLogPanel = document.getElementById('actionLogPanel')
    const initButton = document.getElementById('initBtn')
    const startButton = document.getElementById('startBtn')
    const stopButton = document.getElementById('stopBtn')
    const statusDisplay = document.getElementById('status')
    const tickCountDisplay = document.getElementById('tickCount')
    const versionDisplay = document.getElementById('version')



    // 绑定初始化按钮
    if (initButton) {
        initButton.addEventListener('click', async (e) => {
                e.preventDefault()

                // 清空输出
                if (outputDiv) {
                    outputDiv.innerHTML = ''
                }

                addOutputLine(outputDiv, '🔄 正在初始化 World...')

                // 清空 Action Logging Panel
                if (actionLogPanel) {
                    actionLogPanel.innerHTML = '<p style="color: #6c757d; text-align: center;">等待仿真启动...</p>'
                }

                // 加载配置文件
                const [mapResponse, productsResponse] = await Promise.all([
                    fetch('/src/map.json'),
                    fetch('/src/products.json')
                ])

                if (!mapResponse.ok) {
                    throw new Error(`Failed to load map.json: HTTP ${mapResponse.status} ${mapResponse.statusText}`)
                }
                if (!productsResponse.ok) {
                    throw new Error(`Failed to load products.json: HTTP ${productsResponse.status} ${productsResponse.statusText}`)
                }

                const mapJson = await mapResponse.text()
                const productsJson = await productsResponse.text()

                 story = new storyF()
                story.start(mapJson,productsJson)

                story.inputMaterial()
                story.inputOrder()

                if(startButton){
                    startButton.disabled = false
                }
            }
        )
    }

    // 绑定启动按钮
    if (startButton) {
        startButton.addEventListener('click', (e) => {
            e.preventDefault()



            if (simulationInterval) {
                // 暂停仿真
                clearInterval(simulationInterval)
                simulationInterval = null
                isRunning = false
                addOutputLine(outputDiv, '⏸️  仿真已暂停')
                updateStatus('已暂停')
                if (stopButton) {
                    stopButton.disabled = true
                }
                startButton.textContent = '▶️ 启动仿真'
                return
            }

            // 启动仿真
            isRunning = true

            addOutputLine(outputDiv, '🚀 启动仿真...')
            updateStatus('运行中')

            // 每 500ms 执行一次 tick（参考 simulation.ts）
            simulationInterval = setInterval(() => {
                try {
                    story.run()
                    tickCount++

                    // 更新显示
                    if (tickCountDisplay) {
                        tickCountDisplay.textContent = tickCount
                    }

                    // 每 10 次 tick 输出一次日志
                    if (tickCount % 10 === 0) {
                        try {
                            // 获取 ActionLogging 记录
                            const actionLogging = story.actionLogging()
                            console.log('actionLogging object:', actionLogging)




                            if (actionLogging.length > 0) {
                                // 在 outputDiv 中只显示条数统计
                                addOutputLine(outputDiv, `📊 ActionLogging 记录数: ${actionLogging.length}`)

                                // 在 actionLogPanel 中显示详细日志
                                if (actionLogPanel) {
                                    // 清空之前的日志
                                    actionLogPanel.innerHTML = ''

                                    // 添加标题
                                    const title = document.createElement('h3')
                                    title.textContent = `📋 最近 ${actionLogging.length} 条动作日志`
                                    title.style.marginBottom = '10px'
                                    title.style.color = '#856404'
                                    actionLogPanel.appendChild(title)

                                    // 显示每条日志
                                    actionLogging.forEach((record, index) => {
                                        const level = record.level
                                        const message = record.message
                                        const timestamp = new Date(record.timestamp).toLocaleTimeString()

                                        const logEntry = document.createElement('div')
                                        logEntry.className = `log-entry ${level}`

                                        const timestampSpan = document.createElement('span')
                                        timestampSpan.className = 'log-timestamp'
                                        timestampSpan.textContent = timestamp

                                        const levelSpan = document.createElement('span')
                                        levelSpan.className = `log-level ${level}`
                                        levelSpan.textContent = level

                                        const messageSpan = document.createElement('span')
                                        messageSpan.style.marginLeft = '8px'
                                        messageSpan.textContent = message

                                        logEntry.appendChild(timestampSpan)
                                        logEntry.appendChild(levelSpan)
                                        logEntry.appendChild(messageSpan)

                                        actionLogPanel.appendChild(logEntry)
                                    })

                                    // 自动滚动到底部
                                    actionLogPanel.scrollTop = actionLogPanel.scrollHeight
                                }
                            } else {
                                addOutputLine(outputDiv, `⚠️ ActionLogging 为空 (${tickCount} ticks)`)
                            }

                            // 显示任务统计
                        } catch (e) {
                            console.error('Tick 统计错误:', e)
                            addOutputLine(outputDiv, `❌ Tick 统计错误: ${e.message}`)
                        }
                    }

                } catch (error) {
                    console.error('Tick 错误:', error)
                    addOutputLine(outputDiv, `❌ Tick 错误: ${error.message}`)
                    stopSimulation()
                }
            }, 500)

            if (stopButton) {
                stopButton.disabled = false
            }
            startButton.textContent = '⏸️ 暂停仿真'
        })
    }

    // 绑定停止按钮
    if (stopButton) {
        stopButton.addEventListener('click', (e) => {
            e.preventDefault()
            stopSimulation()
            addOutputLine(outputDiv, `⏸️  仿真已停止`)
            addOutputLine(outputDiv, `📊 总共执行了 ${tickCount} 个 tick`)
        })
    }

    // 初始欢迎信息
    addOutputLine(outputDiv, '👋 欢迎使用 Domain-JS 仿真演示')
    addOutputLine(outputDiv, '📌 点击“初始化 World”加载配置')
    addOutputLine(outputDiv, '🎮 然后点击“启动仿真”开始运行')

    console.log('Domain-JS Web UI initialized successfully!')
}

function stopSimulation() {
    if (simulationInterval) {
        clearInterval(simulationInterval)
        simulationInterval = null
    }
    isRunning = false

    const startButton = document.getElementById('startBtn')
    const stopButton = document.getElementById('stopBtn')

    if (startButton) {
        startButton.disabled = false
        startButton.textContent = '▶️ 启动仿真'
    }
    if (stopButton) {
        stopButton.disabled = true
    }

    updateStatus('已停止')
}

function updateStatus(status) {
    const statusDisplay = document.getElementById('status')
    if (statusDisplay) {
        statusDisplay.textContent = status
    }
}

function addOutputLine(element, text) {
    if (!element) return

    const p = document.createElement('p')
    p.textContent = text
    p.style.margin = '5px 0'
    p.style.lineHeight = '1.6'
    element.appendChild(p)

    // 自动滚动到底部
    element.scrollTop = element.scrollHeight
}
