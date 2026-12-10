package io.github.mossener.dailyhexagram.data.content

import android.content.Context
import android.content.res.AssetManager
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.ContentBundle
import io.github.mossener.dailyhexagram.core.ContentBundleParser
import io.github.mossener.dailyhexagram.core.HeluoGrade
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.Reading

class ReadingRepository(
    private val assetManager: AssetManager,
    private val assetFileName: String = DEFAULT_ASSET_FILE,
) {
    constructor(context: Context) : this(context.assets)

    val bundle: ContentBundle by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        assetManager.open(assetFileName).use(ContentBundleParser::parse)
    }

    fun readingOf(id: Int): Reading? = bundle.reading(id)

    fun hexagramOf(id: Int): Hexagram? = bundle.hexagram(id)

    fun calendarGradeOf(id: Int): CalendarGrade? = readingOf(id)?.calendarTag

    fun heluoGradeOf(id: Int): HeluoGrade? = readingOf(id)?.heluoTag

    companion object {
        const val DEFAULT_ASSET_FILE: String = "hexagrams_v1.json"
    }
}
