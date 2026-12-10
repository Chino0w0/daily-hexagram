package io.github.mossener.dailyhexagram.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.mossener.dailyhexagram.core.ContentLicense
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.core.HexagramSearch
import io.github.mossener.dailyhexagram.core.Reading
import io.github.mossener.dailyhexagram.core.RelationKind
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.ui.components.formatDateLabel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class ReadingMethod(val label: String) {
    GUA("卦辞"),
    TUAN("彖曰"),
    XIANG("象曰"),
    HELOU("河洛理数"),
}

data class ActiveDetailState(
    val activeNode: TrailNode,
    val rootNode: TrailNode,
    val previousHexagram: Hexagram?,
    val hexagram: Hexagram,
    val reading: Reading,
    val license: ContentLicense,
    val shownDayGrade: String?,
    val contextDateLabel: String,
    val isNormalTodayView: Boolean,
    val selectedMethod: ReadingMethod,
    val yaociExpanded: Boolean,
    val trailSize: Int,
)

data class DailyHexagramUiState(
    val currentTab: AppDestination,
    val highlightedNavTab: AppDestination,
    val todayDate: LocalDate,
    val todayRecord: DayRecordSnapshot?,
    val trail: List<TrailNode>,
    val detail: ActiveDetailState,
    val libraryQuery: String,
    val libraryResults: List<Hexagram>,
    val scrollToYaociTrigger: Int,
    val scrollToTopTrigger: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DailyHexagramViewModel(
    private val readingRepository: ReadingRepository,
    private val dailyRecordPort: DailyRecordPort,
    private val dateProvider: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {

    private data class NavState(
        val currentTab: AppDestination = AppDestination.TODAY,
        val trail: List<TrailNode> = listOf(TrailNode.Sample()),
        val selectedMethod: ReadingMethod = ReadingMethod.GUA,
        val yaociExpanded: Boolean = false,
        val libraryQuery: String = "",
        val libraryResults: List<Hexagram> = HexagramEngine.list,
        val scrollToYaociTrigger: Int = 0,
        val scrollToTopTrigger: Int = 0,
    )

    private val todayDateFlow = MutableStateFlow(dateProvider())
    private val navState = MutableStateFlow(NavState())

    private val todayRecordFlow: Flow<DayRecordSnapshot?> = todayDateFlow.flatMapLatest { date ->
        dailyRecordPort.observeDay(date.toString())
    }

    private val viewedRecordFlow: Flow<DayRecordSnapshot?> = navState.flatMapLatest { state ->
        val active = state.trail.lastOrNull()
        if (active is TrailNode.Record) {
            dailyRecordPort.observeDay(active.localDate)
        } else {
            flowOf(null)
        }
    }

    val uiState: StateFlow<DailyHexagramUiState> = combine(
        todayDateFlow,
        todayRecordFlow,
        viewedRecordFlow,
        navState,
    ) { todayDate, todayRecord, viewedRecord, nav ->
        buildUiState(
            todayDate = todayDate,
            todayRecord = todayRecord,
            viewedRecord = viewedRecord,
            nav = nav,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = buildUiState(
            todayDate = todayDateFlow.value,
            todayRecord = null,
            viewedRecord = null,
            nav = navState.value,
        ),
    )

    init {
        viewModelScope.launch {
            todayRecordFlow.collect { record ->
                val dateStr = todayDateFlow.value.toString()
                navState.update { state ->
                    val root = state.trail.firstOrNull()
                    if (state.trail.size == 1 && (root is TrailNode.Sample || root is TrailNode.Daily)) {
                        state.copy(trail = listOf(baseNodeFor(dateStr, record)))
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun selectTab(destination: AppDestination) {
        refreshDateIfNeeded()
        when (destination) {
            AppDestination.TODAY -> {
                val base = baseNodeFor(todayDateFlow.value.toString(), uiState.value.todayRecord)
                navState.update {
                    it.copy(
                        currentTab = AppDestination.TODAY,
                        trail = listOf(base),
                        selectedMethod = ReadingMethod.GUA,
                        yaociExpanded = false,
                        scrollToTopTrigger = it.scrollToTopTrigger + 1,
                    )
                }
            }

            AppDestination.LIBRARY -> {
                navState.update {
                    it.copy(currentTab = AppDestination.LIBRARY)
                }
            }

            AppDestination.CALENDAR -> {
                navState.update {
                    it.copy(currentTab = AppDestination.CALENDAR)
                }
            }
        }
    }

    fun drawToday() {
        refreshDateIfNeeded()
        val now = todayDateFlow.value
        viewModelScope.launch {
            val record = dailyRecordPort.drawToday(now)
            val hexId = record.originalHexId ?: TrailNode.DEFAULT_SAMPLE_HEX_ID
            navState.update {
                it.copy(
                    currentTab = AppDestination.TODAY,
                    trail = listOf(TrailNode.Daily(hexId = hexId, localDate = record.localDate)),
                    selectedMethod = ReadingMethod.GUA,
                    yaociExpanded = false,
                    scrollToTopTrigger = it.scrollToTopTrigger + 1,
                )
            }
        }
    }

    fun goToJournalToday() {
        selectTab(AppDestination.CALENDAR)
    }

    fun returnToToday() {
        selectTab(AppDestination.TODAY)
    }

    fun openFromCatalog(hexId: Int) {
        if (HexagramEngine.get(hexId) == null) return
        refreshDateIfNeeded()
        navState.update {
            it.copy(
                currentTab = AppDestination.TODAY,
                trail = listOf(TrailNode.Catalog(hexId = hexId)),
                selectedMethod = ReadingMethod.GUA,
                yaociExpanded = false,
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
            )
        }
    }

    fun openFromRecord(hexId: Int, localDate: String) {
        if (HexagramEngine.get(hexId) == null) return
        refreshDateIfNeeded()
        navState.update {
            it.copy(
                currentTab = AppDestination.TODAY,
                trail = listOf(TrailNode.Record(hexId = hexId, localDate = localDate)),
                selectedMethod = ReadingMethod.GUA,
                yaociExpanded = false,
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
            )
        }
    }

    fun flipLine(index: Int) {
        val currentHexId = navState.value.trail.lastOrNull()?.hexId ?: return
        val next = HexagramEngine.flip(currentHexId, index) ?: return
        navState.update {
            it.copy(
                trail = it.trail + TrailNode.Flip(
                    hexId = next.id,
                    lineIndex = index,
                    fromHexId = currentHexId,
                ),
            )
        }
    }

    fun openRelation(kind: RelationKind) {
        val currentHexId = navState.value.trail.lastOrNull()?.hexId ?: return
        val related = HexagramEngine.related(currentHexId) ?: return
        val target = when (kind) {
            RelationKind.HU -> related.hu
            RelationKind.ZONG -> related.zong
            RelationKind.CUO -> related.cuo
        }
        navState.update {
            it.copy(
                trail = it.trail + TrailNode.Relation(
                    hexId = target.id,
                    kind = kind,
                    fromHexId = currentHexId,
                ),
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
            )
        }
    }

    fun popBack(): Boolean {
        val state = navState.value
        if (state.currentTab != AppDestination.TODAY) {
            selectTab(AppDestination.TODAY)
            return true
        }
        if (state.trail.size > 1) {
            navState.update {
                it.copy(
                    trail = it.trail.dropLast(1),
                    scrollToTopTrigger = it.scrollToTopTrigger + 1,
                )
            }
            return true
        }
        return when (state.trail.firstOrNull()) {
            is TrailNode.Catalog -> {
                navState.update { it.copy(currentTab = AppDestination.LIBRARY) }
                true
            }

            is TrailNode.Record -> {
                navState.update { it.copy(currentTab = AppDestination.CALENDAR) }
                true
            }

            else -> false
        }
    }

    fun selectReadingMethod(method: ReadingMethod) {
        navState.update { it.copy(selectedMethod = method) }
    }

    fun toggleYaoci() {
        navState.update { it.copy(yaociExpanded = !it.yaociExpanded) }
    }

    fun expandYaociAndScroll() {
        navState.update {
            it.copy(
                yaociExpanded = true,
                scrollToYaociTrigger = it.scrollToYaociTrigger + 1,
            )
        }
    }

    fun updateLibraryQuery(query: String) {
        val clamped = query.take(MAX_QUERY_LENGTH)
        navState.update {
            it.copy(
                libraryQuery = clamped,
                libraryResults = HexagramSearch.search(clamped),
            )
        }
    }

    fun clearLibraryQuery() {
        updateLibraryQuery("")
    }

    fun refreshDateIfNeeded() {
        val current = dateProvider()
        if (current != todayDateFlow.value) {
            todayDateFlow.value = current
        }
    }

    private fun baseNodeFor(localDate: String, record: DayRecordSnapshot?): TrailNode {
        val hexId = record?.originalHexId
        return if (hexId != null) {
            TrailNode.Daily(hexId = hexId, localDate = localDate)
        } else {
            TrailNode.Sample(hexId = TrailNode.DEFAULT_SAMPLE_HEX_ID)
        }
    }

    private fun buildUiState(
        todayDate: LocalDate,
        todayRecord: DayRecordSnapshot?,
        viewedRecord: DayRecordSnapshot?,
        nav: NavState,
    ): DailyHexagramUiState {
        val trail = nav.trail.ifEmpty { listOf(TrailNode.Sample()) }
        val activeNode = trail.last()
        val rootNode = trail.first()
        val previousNode = if (trail.size > 1) trail[trail.size - 2] else null
        val previousHexagram = previousNode?.let { readingRepository.hexagramOf(it.hexId) }

        val hexagram = requireNotNull(
            readingRepository.hexagramOf(activeNode.hexId)
                ?: HexagramEngine.get(activeNode.hexId),
        ) { "Missing hexagram #${activeNode.hexId}" }
        val reading = requireNotNull(readingRepository.readingOf(activeNode.hexId)) {
            "Missing reading #${activeNode.hexId}"
        }

        val isNormalTodayView = trail.size == 1 && (rootNode is TrailNode.Sample || rootNode is TrailNode.Daily)
        val shownDayGrade = when (activeNode) {
            is TrailNode.Daily -> {
                todayRecord
                    ?.takeIf { it.originalHexId == activeNode.hexId }
                    ?.let { it.gradeAtCast ?: reading.calendarTag.label }
            }

            is TrailNode.Record -> {
                viewedRecord
                    ?.takeIf { it.originalHexId == activeNode.hexId }
                    ?.let { it.gradeAtCast ?: reading.calendarTag.label }
                    ?: reading.calendarTag.label
            }

            else -> null
        }

        val contextDateLabel = when (rootNode) {
            is TrailNode.Record -> {
                val parsed = runCatching { LocalDate.parse(rootNode.localDate) }.getOrNull() ?: todayDate
                "记录日 · ${formatDateLabel(parsed)}"
            }

            is TrailNode.Catalog -> "查阅日 · ${formatDateLabel(todayDate)}"
            else -> formatDateLabel(todayDate)
        }

        val highlightedNavTab = when {
            nav.currentTab == AppDestination.TODAY && rootNode is TrailNode.Catalog -> AppDestination.LIBRARY
            nav.currentTab == AppDestination.TODAY && rootNode is TrailNode.Record -> AppDestination.CALENDAR
            else -> nav.currentTab
        }

        return DailyHexagramUiState(
            currentTab = nav.currentTab,
            highlightedNavTab = highlightedNavTab,
            todayDate = todayDate,
            todayRecord = todayRecord,
            trail = trail,
            detail = ActiveDetailState(
                activeNode = activeNode,
                rootNode = rootNode,
                previousHexagram = previousHexagram,
                hexagram = hexagram,
                reading = reading,
                license = readingRepository.bundle.license,
                shownDayGrade = shownDayGrade,
                contextDateLabel = contextDateLabel,
                isNormalTodayView = isNormalTodayView,
                selectedMethod = nav.selectedMethod,
                yaociExpanded = nav.yaociExpanded,
                trailSize = trail.size,
            ),
            libraryQuery = nav.libraryQuery,
            libraryResults = nav.libraryResults,
            scrollToYaociTrigger = nav.scrollToYaociTrigger,
            scrollToTopTrigger = nav.scrollToTopTrigger,
        )
    }

    class Factory(
        private val readingRepository: ReadingRepository,
        private val dailyRecordPort: DailyRecordPort,
        private val dateProvider: () -> LocalDate = { LocalDate.now() },
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(DailyHexagramViewModel::class.java))
            return DailyHexagramViewModel(
                readingRepository = readingRepository,
                dailyRecordPort = dailyRecordPort,
                dateProvider = dateProvider,
            ) as T
        }
    }

    companion object {
        const val MAX_QUERY_LENGTH: Int = 50
    }
}
