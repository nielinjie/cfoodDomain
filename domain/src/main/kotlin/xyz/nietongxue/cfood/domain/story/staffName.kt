package xyz.nietongxue.cfood.domain.story

val staffNames = """
    游光
    野仲
    伯奇
    尺郭
    罗刹
    罔象
    委蛇
    毕方
    獬豸
    山魈
    木客
    虚耗
    庆忌
    彭侯
    犀犬
    傒囊
    囊囊
    山臊
""".trimIndent()

val staffNamesList = staffNames.split(Regex("[\\s\\p{P}]+")).filter { it.isNotBlank() }
fun getStaffNames(count: Int = 1): List<String> {
    val result = mutableListOf<String>()
    while (result.size < count) {
        val name = staffNamesList.random()
        if (usedNames.contains(name)) continue
        rememberUsedName(name)
        result.add(name)
    }
    return result
}
fun getStaffName():String{
    return getStaffNames(1).single()
}
