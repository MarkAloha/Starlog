package com.example.caloriecounting.data

private data class CommonFood(
    val name: String,
    val kcalPer100g: Int,
    val aliases: List<String> = emptyList()
)

object CommonFoods {
    fun find(query: String): List<FoundProduct> {
        val needle = normalizeFoodQuery(query)
        if (needle.length < 2) return emptyList()
        val words = needle.split(' ').filter { it.length >= 2 }
        return foods.mapNotNull { food ->
            val hay = normalizeFoodQuery((listOf(food.name) + food.aliases).joinToString(" "))
            val matched = hay.contains(needle) || (words.isNotEmpty() && words.all { hay.contains(it) })
            if (!matched) null else food to rank(food.name, hay, needle)
        }
            .sortedWith(compareBy({ it.second }, { it.first.name }))
            .take(4)
            .map { FoundProduct(name = it.first.name, kcalPer100g = it.first.kcalPer100g) }
    }
}

internal fun normalizeFoodQuery(value: String): String =
    value.lowercase()
        .replace('ё', 'е')
        .replace(Regex("\\s+"), " ")
        .trim()

private fun rank(name: String, hay: String, needle: String): Int {
    val normalizedName = normalizeFoodQuery(name)
    return when {
        normalizedName == needle -> 0
        normalizedName.startsWith(needle) -> 1
        hay.contains(needle) -> 2
        else -> 3
    }
}

private val foods = listOf(
    CommonFood("Помидоры", 20, listOf("помидор", "томат", "томаты", "помидоры черри")),
    CommonFood("Огурцы", 15, listOf("огурец")),
    CommonFood("Картофель отварной", 82, listOf("картошка", "картофель", "картошка вареная")),
    CommonFood("Картофель фри", 312, listOf("картошка фри", "фри")),
    CommonFood("Картофельное пюре", 106, listOf("пюре")),
    CommonFood("Капуста", 28),
    CommonFood("Морковь", 35),
    CommonFood("Лук репчатый", 41, listOf("лук")),
    CommonFood("Яблоко", 47, listOf("яблоки")),
    CommonFood("Банан", 89, listOf("бананы")),
    CommonFood("Апельсин", 43),
    CommonFood("Виноград", 69),
    CommonFood("Куриная грудка варёная", 137, listOf("курица", "грудка", "куриная грудка")),
    CommonFood("Курица жареная", 240),
    CommonFood("Говядина варёная", 254, listOf("говядина")),
    CommonFood("Свинина жареная", 267, listOf("свинина")),
    CommonFood("Фарш жареный", 254, listOf("фарш")),
    CommonFood("Яйцо варёное", 156, listOf("яйцо", "яйца")),
    CommonFood("Яичница", 196),
    CommonFood("Гречка варёная", 110, listOf("гречка")),
    CommonFood("Рис варёный", 116, listOf("рис")),
    CommonFood("Макароны варёные", 112, listOf("макароны", "паста")),
    CommonFood("Овсянка на воде", 88, listOf("овсянка", "геркулес")),
    CommonFood("Хлеб белый", 265, listOf("хлеб")),
    CommonFood("Хлеб чёрный", 201, listOf("черный хлеб", "бородинский")),
    CommonFood("Молоко 2,5%", 52, listOf("молоко")),
    CommonFood("Кефир", 40),
    CommonFood("Творог 5%", 121, listOf("творог")),
    CommonFood("Сметана 20%", 206, listOf("сметана")),
    CommonFood("Сыр твёрдый", 356, listOf("сыр")),
    CommonFood("Масло сливочное", 748, listOf("масло")),
    CommonFood("Майонез", 680),
    CommonFood("Колбаса варёная", 260, listOf("колбаса")),
    CommonFood("Сосиски", 266),
    CommonFood("Пельмени варёные", 275, listOf("пельмени")),
    CommonFood("Борщ", 49),
    CommonFood("Пицца", 266),
    CommonFood("Бургер", 295, listOf("гамбургер")),
    CommonFood("Шаурма", 220),
    CommonFood("Роллы с лососем", 176, listOf("роллы", "суши")),
    CommonFood("Шоколад молочный", 535, listOf("шоколад")),
    CommonFood("Печенье", 417),
    CommonFood("Чипсы", 520),
    CommonFood("Мороженое", 207),
    CommonFood("Сахар", 399),
    CommonFood("Мёд", 304, listOf("мед")),
    CommonFood("Кофе без сахара", 2, listOf("кофе")),
    CommonFood("Чай без сахара", 1, listOf("чай")),
    CommonFood("Кола", 42),
    CommonFood("Пиво светлое", 45, listOf("пиво")),
    CommonFood("Рыба варёная", 97, listOf("рыба")),
    CommonFood("Лосось запечённый", 206, listOf("лосось")),
    CommonFood("Салат овощной", 45, listOf("салат")),
    CommonFood("Йогурт", 73)
)
