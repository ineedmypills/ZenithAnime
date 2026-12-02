package com.pilldev.zenith.feature.search.domain

public object KeyboardLayoutTranslator {
    private const val EN = "qwertyuiop[]asdfghjkl;'zxcvbnm,./QWERTYUIOP{}ASDFGHJKL:\"ZXCVBNM<>?`~"
    private const val RU = "йцукенгшщзхъфывапролджэячсмитьбю.ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ,ёЁ"

    public fun translate(input: String): String {
        val hasRu = input.any { it in 'а'..'я' || it in 'А'..'Я' || it == 'ё' || it == 'Ё' }
        val (from, to) = if (hasRu) RU to EN else EN to RU
        return buildString(input.length) {
            for (c in input) {
                val idx = from.indexOf(c)
                if (idx in 0 until to.length) {
                    append(to[idx])
                } else {
                    append(c)
                }
            }
        }
    }
}
