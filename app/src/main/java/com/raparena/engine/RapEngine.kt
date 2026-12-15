package com.raparena.engine

import kotlin.math.roundToInt
import kotlin.random.Random

data class ScoreBreakdown(
    val rhyme: Int, val originality: Int, val punch: Int,
    val topic: Int, val vocabulary: Int, val rhythm: Int
) {
    val total get() = rhyme + originality + punch + topic + vocabulary + rhythm
}

object RapEngine {
    val topics = listOf(
        "Улицы и свобода", "Город будущего", "Гордый молчаливый соперник",
        "Ночной город", "Амбиции и успех", "Битва за имя",
        "Старые друзья", "Сделать невозможное", "Война репутаций"
    )
    val randomTasks = listOf(
        "Используй три слова: огонь, зеркало, асфальт",
        "Начни с рифмы «тень — степень»",
        "Вставь неожиданное сравнение",
        "Ответь как будто это финал",
        "Упомяни собственное имя"
    )

    fun score(text: String, topic: String): ScoreBreakdown {
        val words = Regex("[А-Яа-яA-Za-z]+").findAll(text).map { it.value.lowercase() }.toList()
        if (words.isEmpty()) return ScoreBreakdown(0, 0, 0, 0, 0, 0)
        val unique = words.toSet().size
        val endings = words.map { it.takeLast(3) }.groupingBy { it }.eachCount()
        val rhymeScore = (endings.filterValues { it >= 2 }.size * 12).coerceAtMost(20)
        val originality = ((unique.toFloat() / words.size) * 25).roundToInt().coerceIn(5, 25)
        val punchWords = setOf("жар", "щит", "огонь", "король", "улица", "бит", "тень", "сила", "сталь", "финал")
        val punches = words.count { it in punchWords }
        val punchScore = (punches * 5).coerceIn(5, 20)
        val topicWords = Regex("[А-Яа-яA-Za-z]+").findAll(topic).map { it.value.lowercase() }.toSet()
        val topicHits = words.count { it in topicWords }
        val topicScore = (8 + topicHits * 4).coerceAtMost(20)
        val vocabulary = (unique * 2).coerceIn(5, 20)
        val rhythm = if (words.size in 12..40) 15 else (words.size * 2).coerceIn(5, 15)
        return ScoreBreakdown(rhymeScore, originality, punchScore, topicScore, vocabulary, rhythm)
    }
}

enum class AiStyle { AGGRESSIVE, FUNNY, TECHNICAL, STREET, FREESTYLE }
enum class AiDifficulty { EASY, HARD, LEGEND }

object RapAi {
    private val rhymePairs = listOf(
        "город" to "наготов", "тень" to "степень", "огонь" to "бездон",
        "улица" to "музыка", "бит" to "гримас и нарядбит",
        "финал" to "канал", "сталь" to "педаль", "ночь" to "мощь"
    )

    fun respond(playerText: String, topic: String, style: AiStyle, difficulty: AiDifficulty): String {
        val words = Regex("[А-Яа-яA-Za-z]+").findAll(playerText).map { it.value }.filter { it.length > 3 }.toList()
        val seedWord = words.randomOrNull() ?: "рюкзак"
        val pair = rhymePairs.random(Random(System.nanoTime()))
        val extra = if (difficulty != AiDifficulty.EASY) " На тему «$topic» я ставлю точку без права на сомнение." else ""
        return when (style) {
            AiStyle.AGGRESSIVE -> "Ты бросил «$seedWord», но мой удар стал тяжелее;\nкак ${pair.first}, я рядом — у твоей паузы всё на ${pair.second}. $extra"
            AiStyle.FUNNY -> "«$seedWord» — сильное слово, но оно просит кассу;\nты пришёл за славой, а мой панч обошёлся с тобой без всякой правды!"
            AiStyle.TECHNICAL -> "Разберём структуру: тема «$topic», ритм держу ровно;\n${pair.first}/${pair.second} — схема точна, кадры заново."
            AiStyle.STREET -> "Этот район помнит тех, кто мчался за битом;\nты сказал «$seedWord», я отвечаю — асфальт всё решил за титулом."
            AiStyle.FREESTYLE -> "Фраза «$seedWord» летит в микрофон — импровизация;\nна ${pair.first} и ${pair.second} я наношу новое воображение."
        }.trim()
    }
}
