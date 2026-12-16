package com.example.domain

enum class Chapter(
    val title: String, val caption: String, val mode: CosmosMode, val body: CelestialBodyId = CelestialBodyId.EARTH
) {
    DAWN("على حافة النهار", "تتبّع الخط الفاصل بين ضوء الشمس وأضواء المدن.", CosmosMode.SPACE),
    RINGS("عالم من الجليد", "راقب كيف يتغيّر عرض حلقات زحل مع ميل الكاميرا.", CosmosMode.SPACE, CelestialBodyId.SATURN),
    WAKE("في أثر الشمس", "الخط الأزرق يرسم رحلة الأرض. المسافات مضغوطة لإظهار الحركة.", CosmosMode.HELICAL),
    SPIRAL("بين أذرع المجرّة", "على امتداد قرص درب التبانة، تحجب سحب الغبار بعض ضوء النجوم.", CosmosMode.GALAXY),
    KERR("عند حافة الظل", "ينحني الضوء حول الثقب الأسود فيظهر جزء من القرص خلفه فوق الظل.", CosmosMode.BLACK_HOLE)
}

/** One monotonic playhead drives the GL camera and the Compose transport. */
data class Voyage(val anchor: Long, val offset: Long = 0, val playing: Boolean = true) {
    fun position(now: Long): Long = (offset + if (playing) (now - anchor).coerceAtLeast(0) else 0L)
        .coerceIn(0L, duration)
    fun pause(now: Long) = Voyage(now, position(now), false)
    fun toggle(now: Long) = when {
        position(now) == duration -> Voyage(now)
        playing -> pause(now)
        else -> Voyage(now, offset)
    }
    fun seek(index: Int, now: Long) = Voyage(now,
        index.coerceIn(0, Chapter.entries.lastIndex) * length, playing || position(now) == duration)

    companion object {
        const val length = 12_000L
        val duration = length * Chapter.entries.size
        fun chapter(at: Long) = Chapter.entries[(at / length).toInt().coerceIn(0, Chapter.entries.lastIndex)]
        fun phase(at: Long) = (at - chapter(at).ordinal * length).toFloat() / length
    }
}
