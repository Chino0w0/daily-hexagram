package io.github.mossener.dailyhexagram.ui.navigation

import io.github.mossener.dailyhexagram.core.RelationKind

sealed interface TrailNode {
    val hexId: Int

    data class Sample(override val hexId: Int = DEFAULT_SAMPLE_HEX_ID) : TrailNode

    data class Daily(override val hexId: Int, val localDate: String) : TrailNode

    data class Catalog(override val hexId: Int) : TrailNode

    data class Record(override val hexId: Int, val localDate: String) : TrailNode

    data class Flip(
        override val hexId: Int,
        val lineIndex: Int,
        val fromHexId: Int,
    ) : TrailNode

    data class Relation(
        override val hexId: Int,
        val kind: RelationKind,
        val fromHexId: Int,
    ) : TrailNode

    companion object {
        const val DEFAULT_SAMPLE_HEX_ID: Int = 13
    }
}
