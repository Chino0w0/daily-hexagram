package io.github.mossener.dailyhexagram.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.mossener.dailyhexagram.core.ContentLicense
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.core.HexagramSearch
import io.github.mossener.dailyhexagram.core.Reading
import io.github.mossener.dailyhexagram.core.RelationKind
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.lifecycle.RolloverNodeKind
import io.github.mossener.dailyhexagram.lifecycle.RolloverState
import io.github.mossener.dailyhexagram.lifecycle.RolloverStateReducer
import io.github.mossener.dailyhexagram.lifecycle.RolloverTrailEntry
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
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.YearMonth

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

@Serializable
private data class SavedTrailEntry(
    val kind: String,
    val hexId: Int,
    val localDate: String? = null,
    val lineIndex: Int? = null,
    val relationKind: String? = null,
    val fromHexId: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class DailyHexagramViewModel(
    internal val readingRepository: ReadingRepository,
    internal val dailyRecordPort: DailyRecordPort,
    private val dateProvider: () -> LocalDate = { LocalDate.now() },
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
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

    private val initialToday = dateProvider()
    private val todayDateFlow = MutableStateFlow(initialToday)
    private val navState = MutableStateFlow(restoreNavState())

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
                updateNavState { state ->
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
                updateNavState {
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
                updateNavState {
                    it.copy(currentTab = AppDestination.LIBRARY)
                }
            }

            AppDestination.CALENDAR -> {
                updateNavState {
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
            openDrawnToday(hexId, record.localDate)
        }
    }

    fun openDrawnToday(hexId: Int, localDate: String) {
        updateNavState {
            it.copy(
                currentTab = AppDestination.TODAY,
                trail = listOf(TrailNode.Daily(hexId = hexId, localDate = localDate)),
                selectedMethod = ReadingMethod.GUA,
                yaociExpanded = false,
                scrollToTopTrigger = it.scrollToTopTrigger + 1,
            )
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
        updateNavState {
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
        updateNavState {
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
        updateNavState {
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
        updateNavState {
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
            updateNavState {
                it.copy(
                    trail = it.trail.dropLast(1),
                    scrollToTopTrigger = it.scrollToTopTrigger + 1,
                )
            }
            return true
        }
        return when (state.trail.firstOrNull()) {
            is TrailNode.Catalog -> {
                updateNavState { it.copy(currentTab = AppDestination.LIBRARY) }
                true
            }

            is TrailNode.Record -> {
                updateNavState { it.copy(currentTab = AppDestination.CALENDAR) }
                true
            }

            else -> false
        }
    }

    fun selectReadingMethod(method: ReadingMethod) {
        updateNavState { it.copy(selectedMethod = method) }
    }

    fun toggleYaoci() {
        updateNavState { it.copy(yaociExpanded = !it.yaociExpanded) }
    }

    fun expandYaociAndScroll() {
        updateNavState {
            it.copy(
                yaociExpanded = true,
                scrollToYaociTrigger = it.scrollToYaociTrigger + 1,
            )
        }
    }

    fun updateLibraryQuery(query: String) {
        val clamped = query.take(MAX_QUERY_LENGTH)
        updateNavState {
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
        onDateRollover(dateProvider())
    }

    fun onDateRollover(newToday: LocalDate) {
        val priorDay = todayDateFlow.value
        if (newToday == priorDay) return

        todayDateFlow.value = newToday
        updateNavState { nav ->
            val currentRolloverState = RolloverState(
                momentDay = priorDay,
                calDay = priorDay,
                displayedMonth = YearMonth.from(priorDay),
                trail = nav.trail.map { it.toRolloverEntry(priorDay) },
                yaoOpen = nav.yaociExpanded,
            )
            val result = RolloverStateReducer.reduce(
                current = currentRolloverState,
                newToday = newToday,
                newDayBaseEntry = RolloverTrailEntry(
                    hexId = TrailNode.DEFAULT_SAMPLE_HEX_ID,
                    kind = RolloverNodeKind.SAMPLE,
                ),
            )
            val updatedTrail = result.state.trail.mapIndexed { idx, entry ->
                entry.toTrailNode(nav.trail.getOrNull(idx), priorDay)
            }
            nav.copy(
                trail = updatedTrail.ifEmpty { listOf(TrailNode.Sample()) },
                yaociExpanded = result.state.yaoOpen,
            )
        }
    }

    private inline fun updateNavState(transform: (NavState) -> NavState) {
        navState.update { previous ->
            val next = transform(previous)
            persistNavState(next)
            next
        }
    }

    private fun persistNavState(state: NavState) {
        savedStateHandle[KEY_ACTIVE_TAB] = state.currentTab.name
        savedStateHandle[KEY_SEARCH_QUERY] = state.libraryQuery
        savedStateHandle[KEY_SELECTED_METHOD] = state.selectedMethod.name
        savedStateHandle[KEY_YAO_EXPANDED] = state.yaociExpanded
        savedStateHandle[KEY_TRAIL] = json.encodeToString(state.trail.map { it.toSavedEntry() })
    }

    private fun restoreNavState(): NavState {
        val tabName = savedStateHandle.get<String>(KEY_ACTIVE_TAB)
        val restoredTab = AppDestination.entries.firstOrNull { it.name == tabName }
            ?: AppDestination.TODAY

        val restoredQuery = savedStateHandle.get<String>(KEY_SEARCH_QUERY)
            ?.take(MAX_QUERY_LENGTH)
            .orEmpty()
        val restoredResults = if (restoredQuery.isEmpty()) {
            HexagramEngine.list
        } else {
            HexagramSearch.search(restoredQuery)
        }

        val methodName = savedStateHandle.get<String>(KEY_SELECTED_METHOD)
        val restoredMethod = ReadingMethod.entries.firstOrNull { it.name == methodName }
            ?: ReadingMethod.GUA

        val restoredYaoExpanded = savedStateHandle.get<Boolean>(KEY_YAO_EXPANDED) ?: false

        val trailJson = savedStateHandle.get<String>(KEY_TRAIL)
        val restoredTrail = trailJson?.let { raw ->
            runCatching {
                json.decodeFromString<List<SavedTrailEntry>>(raw).mapNotNull { it.toTrailNode() }
            }.getOrNull()
        }?.takeIf { it.isNotEmpty() } ?: listOf(TrailNode.Sample())

        return NavState(
            currentTab = restoredTab,
            trail = restoredTrail,
            selectedMethod = restoredMethod,
            yaociExpanded = restoredYaoExpanded,
            libraryQuery = restoredQuery,
            libraryResults = restoredResults,
        )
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
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            require(modelClass.isAssignableFrom(DailyHexagramViewModel::class.java))
            return DailyHexagramViewModel(
                readingRepository = readingRepository,
                dailyRecordPort = dailyRecordPort,
                dateProvider = dateProvider,
                savedStateHandle = extras.createSavedStateHandle(),
            ) as T
        }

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
        const val KEY_ACTIVE_TAB = "nav_active_tab"
        const val KEY_TRAIL = "nav_trail"
        const val KEY_SEARCH_QUERY = "nav_search_query"
        const val KEY_SELECTED_METHOD = "nav_selected_method"
        const val KEY_YAO_EXPANDED = "nav_yao_expanded"

        private val json = Json { ignoreUnknownKeys = true }
    }
}

private fun TrailNode.toSavedEntry(): SavedTrailEntry = when (this) {
    is TrailNode.Sample -> SavedTrailEntry(kind = "SAMPLE", hexId = hexId)
    is TrailNode.Daily -> SavedTrailEntry(kind = "DAILY", hexId = hexId, localDate = localDate)
    is TrailNode.Catalog -> SavedTrailEntry(kind = "CATALOG", hexId = hexId)
    is TrailNode.Record -> SavedTrailEntry(kind = "RECORD", hexId = hexId, localDate = localDate)
    is TrailNode.Flip -> SavedTrailEntry(
        kind = "FLIP",
        hexId = hexId,
        lineIndex = lineIndex,
        fromHexId = fromHexId,
    )
    is TrailNode.Relation -> SavedTrailEntry(
        kind = "RELATION",
        hexId = hexId,
        relationKind = kind.name,
        fromHexId = fromHexId,
    )
}

private fun SavedTrailEntry.toTrailNode(): TrailNode? {
    if (HexagramEngine.get(hexId) == null) return null
    return when (kind) {
        "SAMPLE" -> TrailNode.Sample(hexId = hexId)
        "DAILY" -> TrailNode.Daily(hexId = hexId, localDate = localDate ?: return null)
        "CATALOG" -> TrailNode.Catalog(hexId = hexId)
        "RECORD" -> TrailNode.Record(hexId = hexId, localDate = localDate ?: return null)
        "FLIP" -> TrailNode.Flip(
            hexId = hexId,
            lineIndex = lineIndex ?: return null,
            fromHexId = fromHexId ?: return null,
        )
        "RELATION" -> {
            val rel = relationKind?.let { name -> RelationKind.entries.firstOrNull { it.name == name } }
                ?: return null
            TrailNode.Relation(
                hexId = hexId,
                kind = rel,
                fromHexId = fromHexId ?: return null,
            )
        }
        else -> null
    }
}

private fun TrailNode.toRolloverEntry(priorDay: LocalDate): RolloverTrailEntry = when (this) {
    is TrailNode.Sample -> RolloverTrailEntry(hexId = hexId, kind = RolloverNodeKind.SAMPLE)
    is TrailNode.Daily -> RolloverTrailEntry(
        hexId = hexId,
        kind = RolloverNodeKind.DAILY,
        recordDate = runCatching { LocalDate.parse(localDate) }.getOrNull() ?: priorDay,
    )
    is TrailNode.Catalog -> RolloverTrailEntry(hexId = hexId, kind = RolloverNodeKind.CATALOG)
    is TrailNode.Record -> RolloverTrailEntry(
        hexId = hexId,
        kind = RolloverNodeKind.RECORD,
        recordDate = runCatching { LocalDate.parse(localDate) }.getOrNull() ?: priorDay,
    )
    is TrailNode.Flip -> RolloverTrailEntry(
        hexId = hexId,
        kind = RolloverNodeKind.FLIP,
        flippedLineIndex = lineIndex,
    )
    is TrailNode.Relation -> RolloverTrailEntry(
        hexId = hexId,
        kind = RolloverNodeKind.RELATION,
        relationKind = kind,
    )
}

private fun RolloverTrailEntry.toTrailNode(original: TrailNode?, priorDay: LocalDate): TrailNode = when (kind) {
    RolloverNodeKind.SAMPLE -> TrailNode.Sample(hexId = hexId)
    RolloverNodeKind.DAILY -> TrailNode.Daily(
        hexId = hexId,
        localDate = (recordDate ?: priorDay).toString(),
    )
    RolloverNodeKind.CATALOG -> TrailNode.Catalog(hexId = hexId)
    RolloverNodeKind.RECORD -> TrailNode.Record(
        hexId = hexId,
        localDate = (recordDate ?: priorDay).toString(),
    )
    RolloverNodeKind.FLIP -> original as? TrailNode.Flip ?: TrailNode.Flip(
        hexId = hexId,
        lineIndex = flippedLineIndex ?: 0,
        fromHexId = hexId,
    )
    RolloverNodeKind.RELATION -> original as? TrailNode.Relation ?: TrailNode.Relation(
        hexId = hexId,
        kind = relationKind ?: RelationKind.HU,
        fromHexId = hexId,
    )
}
