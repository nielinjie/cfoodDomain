package xyz.nietongxue.cfood.domain.base

///**
// * 本地日期时间 - JS 环境简化实现
// */
//data class LocalDateTime(
//    val year: Int,
//    val month: Int,
//    val day: Int,
//    val hour: Int = 0,
//    val minute: Int = 0,
//    val second: Int = 0
//) {
//    companion object {
//        fun now(): LocalDateTime {
//            val d = JsInterop.createDate()
//            return LocalDateTime(
//                year = d.getFullYear(),
//                month = d.getMonth() + 1,
//                day = d.getDate(),
//                hour = d.getHours(),
//                minute = d.getMinutes(),
//                second = d.getSeconds()
//            )
//        }
//    }
//
//    fun plusHours(hours: Int): LocalDateTime {
//        // 使用 JavaScript Date 对象进行时间计算
//        val d = JsInterop.createDate()
//        d.setFullYear(year, month - 1, day)
//        d.setHours(hour + hours, minute, second)
//
//        return LocalDateTime(
//            year = d.getFullYear(),
//            month = d.getMonth() + 1,
//            day = d.getDate(),
//            hour = d.getHours(),
//            minute = d.getMinutes(),
//            second = d.getSeconds()
//        )
//    }
//}

data class Time(val tick: Long) {
    fun plusHours(hours: Int): Time {
        return Time(tick + hours * 60)
    }
    fun next(): Time {
        return Time(tick + 1)
    }
}

data class Duration(val tick: Long)