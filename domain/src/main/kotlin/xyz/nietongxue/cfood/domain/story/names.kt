package xyz.nietongxue.cfood.domain.story

private const val names: String = """
山鬼
河伯
湘君
湘夫人
云中君
大庭
栗陆
骊连
赫胥
尊卢
混沌
赤松
玄冥
句芒
蓐收
飞廉
屏翳
丰隆
望舒
子庚
子辛
王亥
大戊
仲壬
妇妫
小甲
亚丁
周平
卫安
鲁成
晋和
齐简
郑武
宋文
陈敬
蔡良
曹顺
滕恭
虞信
"""
val smallNames: String = """

    """

private val namesList = names.split(Regex("[\\s\\p{P}]+")).filter { it.isNotBlank() }

// 已用名字的先进先出队列，超出容量后淘汰最早使用的名字
private const val USED_NAMES_CAPACITY = 30
internal val usedNames = ArrayDeque<String>()
internal fun rememberUsedName(name: String) {
    usedNames.addLast(name)
    while (usedNames.size > USED_NAMES_CAPACITY) usedNames.removeFirst()
}

fun getNames(count: Int = 1): List<String> {
    val result = mutableListOf<String>()
    while (result.size < count) {
        val name = namesList.random()
        if (usedNames.contains(name)) continue
        rememberUsedName(name)
        result.add(name)
    }
    return result
}
fun getName() = getNames(1).single()

