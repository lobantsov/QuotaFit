package com.quotafit.app.domain.workoutimport

import com.quotafit.app.domain.model.ExerciseCategory
import com.quotafit.app.domain.model.InputBounds
import com.quotafit.app.domain.model.RestTime
import com.quotafit.app.domain.model.muscles
import kotlinx.serialization.json.JsonPrimitive

/**
 * The request template a person copies to have a workout plan written in the import format. It carries
 * only the names of catalog exercises (no weights, history or body data) so the plan uses those names.
 */
object WorkoutRequestTemplate {
    /** A reply in the format; the template shows it and tests read it back. */
    val EXAMPLE = """
        {
          "format": "${WorkoutImportFormat.ID}",
          "version": ${WorkoutImportFormat.VERSION},
          "name": "Все тіло А",
          "exercises": [
            {"name": "Присідання зі штангою", "rest": 150, "sets": [
              {"weight": 40, "reps": 10, "warmup": true},
              {"weight": 80, "reps": 8, "rest": 180},
              {"weight": 80, "reps": 8}
            ]},
            {"name": "Випади з гантелями", "rest": 90, "oneSided": true, "new": true, "group": "LEGS", "muscle": "QUADS", "sets": [
              {"weight": 12.5, "reps": 10, "weightRight": 12.5, "repsRight": 10}
            ]}
          ]
        }
    """.trimIndent()

    fun build(catalogNames: List<String>): String {
        val names = catalogNames.map(InputBounds::fitName).filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        val catalog = if (names.isEmpty()) "(каталог порожній: усі вправи позначай \"new\": true)"
            else names.joinToString(",\n", "[\n", "\n]") { "  " + JsonPrimitive(it).toString() }
        val groups = ExerciseCategory.entries.joinToString("\n") { group ->
            val muscles = group.muscles()
            if (muscles.isEmpty()) "${group.name}: без м'язів, \"muscle\" не потрібен"
            else "${group.name}: ${muscles.joinToString(", ") { it.name }}"
        }
        return """
            |Шаблон запиту для генерації плану тренування
            |
            |Склади план одного тренування (або перетвори план, уже складений у цій розмові) і дай відповідь лише одним JSON-об'єктом за правилами нижче, без тексту до чи після нього.
            |
            |Правила:
            |1. Корінь: {"format": "${WorkoutImportFormat.ID}", "version": ${WorkoutImportFormat.VERSION}, "name": "<назва тренування>", "exercises": [...]}.
            |2. Кожна вправа: {"name": "<назва>", "sets": [...]}, у порядку виконання. Не більше ${WorkoutImportLimits.MAX_EXERCISES} вправ, у кожній від 1 до ${WorkoutImportLimits.MAX_SETS} підходів.
            |3. Кожен підхід: {"weight": <вага>, "reps": <повтори>}. Вага в кілограмах, число від 0 до ${InputBounds.MAX_WEIGHT_KG.toInt()} з крапкою як десятковим роздільником (наприклад 22.5); 0 означає без додаткової ваги. Повтори: ціле число від 1 до ${InputBounds.MAX_REPS}. Розминковий підхід познач "warmup": true.
            |4. Вправа на одну руку чи ногу: додай "oneSided": true; тоді "weight" і "reps" це ліва сторона, а "weightRight" і "repsRight" права (якщо вони такі самі, їх можна не писати).
            |5. Назви вправ бери лише зі списку "Вправи в каталозі" нижче, слово в слово. Якщо потрібної вправи там немає, додай до неї "new": true, а також "group" і "muscle" з довідника нижче; назва до ${InputBounds.MAX_NAME_LENGTH} символів.
            |6. До кожної вправи додай "rest": звичайний відпочинок між її підходами в секундах, ціле число від 0 до ${RestTime.MAX_SECONDS} (наприклад 90 для півтори хвилини). Якщо після якогось підходу відпочинок інший, додай "rest" і в цей підхід: це відпочинок після нього.
            |7. Без коментарів, без інших полів і без тексту поза JSON.
            |
            |Групи та м'язи (group: muscle):
            |$groups
            |
            |Приклад відповіді:
            |$EXAMPLE
            |
            |Вправи в каталозі:
            |$catalog
        """.trimMargin()
    }
}
