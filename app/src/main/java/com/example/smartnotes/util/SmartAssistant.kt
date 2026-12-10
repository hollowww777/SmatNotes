package com.example.smartnotes.util

import com.example.smartnotes.data.local.entity.CategoryEntity

/**
 * Локальные интеллектуальные помощники (п. 7 плана: автоопределение категории,
 * выделение ключевых слов, преобразование текста в список задач).
 */
object SmartAssistant {

    private val categoryKeywords: Map<String, List<String>> = mapOf(
        "Учёба" to listOf(
            "лекц", "экзамен", "зачёт", "зачет", "курсов", "диплом", "лаборатор",
            "домаш", "конспект", "универ", "пара", "препод", "тест", "семинар", "учеб", "kotlin", "android"
        ),
        "Работа" to listOf(
            "отчёт", "отчет", "проект", "встреч", "созвон", "дедлайн", "клиент",
            "задач", "начальник", "офис", "релиз", "договор", "презентац", "работ", "kpi"
        ),
        "Личное" to listOf(
            "купить", "магазин", "дом", "семь", "врач", "спорт", "трениров",
            "отпуск", "день рожден", "подарок", "продукт", "фильм", "книг", "личн"
        ),
        "Идеи" to listOf(
            "идея", "стартап", "придумать", "концепт", "мечт", "план", "мысл", "вдохнов"
        )
    )

    private val stopWords = setOf(
        "и", "в", "во", "не", "что", "он", "на", "я", "с", "со", "как", "а", "то",
        "все", "она", "так", "его", "но", "да", "ты", "к", "у", "же", "вы", "за",
        "бы", "по", "только", "ее", "мне", "было", "вот", "от", "меня", "еще",
        "нет", "о", "из", "ему", "теперь", "когда", "даже", "ну", "для", "или",
        "это", "чтобы", "при", "над", "под", "без", "про", "будет", "нужно", "надо"
    )

    fun suggestCategory(
        title: String,
        content: String,
        availableCategories: List<CategoryEntity>
    ): CategoryEntity? {
        val text = "$title $content".lowercase()
        if (text.isBlank()) return null

        var bestName: String? = null
        var bestScore = 0

        for ((categoryName, keywords) in categoryKeywords) {
            val score = keywords.count { keyword -> text.contains(keyword) }
            if (score > bestScore) {
                bestScore = score
                bestName = categoryName
            }
        }

        if (bestName == null || bestScore == 0) return null
        return availableCategories.firstOrNull { it.name.equals(bestName, ignoreCase = true) }
    }

    fun convertTextToChecklistLines(content: String): List<String> {
        return content
            .lines()
            .flatMap { line ->
                if (line.contains(";") && line.length > 20) line.split(";") else listOf(line)
            }
            .map { raw ->
                raw.trim()
                    .removePrefix("-")
                    .removePrefix("•")
                    .removePrefix("*")
                    .replace(Regex("^\\d+[.)]\\s*"), "")
                    .trim()
            }
            .filter { it.isNotBlank() }
    }

    fun extractKeywords(title: String, content: String, limit: Int = 5): List<String> {
        val tokens = "$title $content"
            .lowercase()
            .split(Regex("[^a-zа-яё0-9]+"))
            .filter { it.length >= 4 && it !in stopWords }

        return tokens
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }
}
