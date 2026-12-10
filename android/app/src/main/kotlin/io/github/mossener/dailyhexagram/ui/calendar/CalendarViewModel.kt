package io.github.mossener.dailyhexagram.ui.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.ui.navigation.DailyRecordPort
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap

enum class JournalSaveStatus {
    IDLE,
    SAVING,
    SAVED,
    ERROR,
}

data class JournalDraft(
    val feeling: String = "",
    val selfRating: PersonalGrade = PersonalGrade.UNRATED,
)

data class CalendarUiState(
    val today: LocalDate,
    val selectedDate: LocalDate,
    val displayedMonth: YearMonth,
    val monthEntries: Map<LocalDate, DayRecordSnapshot> = emptyMap(),
    val selectedEntry: DayRecordSnapshot? = null,
    val selectedHexagram: Hexagram? = null,
    val selectedSourceDescription: String = DEFAULT_GRADE_SOURCE_NOTE,
    val draftFeeling: String = "",
    val draftSelfRating: PersonalGrade = PersonalGrade.UNRATED,
    val saveStatus: JournalSaveStatus = JournalSaveStatus.IDLE,
    val isDrawing: Boolean = false,
) {
    val isFutureSelected: Boolean
        get() = selectedDate.isAfter(today)

    val isTodaySelected: Boolean
        get() = selectedDate == today

    companion object {
        const val DEFAULT_GRADE_SOURCE_NOTE = "日签采用编辑三档，供日常反思，与个人自评分开。"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(
    private val dailyRecordPort: DailyRecordPort,
    private val readingRepository: ReadingRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val debounceMillis: Long = DEFAULT_DEBOUNCE_MILLIS,
    private val persistScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {

    private val initialToday = LocalDate.now(clock)
    private val restoredSelectedDate: LocalDate = savedStateHandle
        .get<String>(KEY_SELECTED_DATE)
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        ?: initialToday
    private val restoredDisplayedMonth: YearMonth = savedStateHandle
        .get<String>(KEY_DISPLAYED_MONTH)
        ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        ?: YearMonth.from(restoredSelectedDate)

    private val todayFlow = MutableStateFlow(initialToday)
    private val selectedDateFlow = MutableStateFlow(restoredSelectedDate)
    private val displayedMonthFlow = MutableStateFlow(restoredDisplayedMonth)

    private val pendingDrafts = LinkedHashMap<LocalDate, JournalDraft>()
    private val inFlightDrafts = ConcurrentHashMap<LocalDate, JournalDraft>()
    private var debounceJob: Job? = null
    private var lastFlushJob: Job? = null

    private val restoredDraft: Pair<LocalDate, JournalDraft>? = run {
        val draftDateStr = savedStateHandle.get<String>(KEY_DRAFT_DATE) ?: return@run null
        val draftDate = runCatching { LocalDate.parse(draftDateStr) }.getOrNull() ?: return@run null
        if (draftDate.isAfter(initialToday)) return@run null
        val feeling = savedStateHandle.get<String>(KEY_DRAFT_FEELING).orEmpty()
            .take(DailyRepository.MAX_FEELING_LENGTH)
        val rating = PersonalGrade.fromStorageValue(savedStateHandle.get<String>(KEY_DRAFT_SELF_RATING))
        draftDate to JournalDraft(feeling = feeling, selfRating = rating)
    }

    private val _uiState = MutableStateFlow(
        CalendarUiState(
            today = initialToday,
            selectedDate = restoredSelectedDate,
            displayedMonth = restoredDisplayedMonth,
            draftFeeling = if (restoredDraft?.first == restoredSelectedDate) restoredDraft.second.feeling else "",
            draftSelfRating = if (restoredDraft?.first == restoredSelectedDate) {
                restoredDraft.second.selfRating
            } else {
                PersonalGrade.UNRATED
            },
            saveStatus = if (restoredDraft?.first == restoredSelectedDate) {
                JournalSaveStatus.SAVING
            } else {
                JournalSaveStatus.IDLE
            },
        ),
    )
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    init {
        restoredDraft?.let { (date, draft) ->
            pendingDrafts[date] = draft
            scheduleDebouncedSave()
        }
        observeMonthAndSelection()
    }

    private fun observeMonthAndSelection() {
        viewModelScope.launch {
            displayedMonthFlow
                .flatMapLatest { month ->
                    dailyRecordPort.observeMonth(month.toString())
                }
                .collect { snapshots ->
                    val byDate = snapshots.associateBy { LocalDate.parse(it.localDate) }
                    _uiState.update { state ->
                        state.copy(monthEntries = byDate)
                    }
                }
        }

        viewModelScope.launch {
            selectedDateFlow
                .flatMapLatest { date ->
                    combine(
                        dailyRecordPort.observeDay(date.toString()),
                        todayFlow,
                    ) { snapshot, today ->
                        Triple(date, snapshot, today)
                    }
                }
                .collect { (date, snapshot, today) ->
                    val hexagram = snapshot?.originalHexId?.let { readingRepository.hexagramOf(it) }
                    val sourceNote = CalendarUiState.DEFAULT_GRADE_SOURCE_NOTE
                    val activeDraft = pendingDrafts[date] ?: inFlightDrafts[date]

                    _uiState.update { state ->
                        if (state.selectedDate != date) return@update state
                        val nextFeeling = activeDraft?.feeling ?: snapshot?.feeling.orEmpty()
                        val nextRating = activeDraft?.selfRating ?: (snapshot?.personalGrade ?: PersonalGrade.UNRATED)
                        val nextStatus = when {
                            pendingDrafts.containsKey(date) || inFlightDrafts.containsKey(date) -> JournalSaveStatus.SAVING
                            snapshot?.hasJournal == true -> JournalSaveStatus.SAVED
                            else -> JournalSaveStatus.IDLE
                        }
                        state.copy(
                            today = today,
                            selectedEntry = snapshot,
                            selectedHexagram = hexagram,
                            selectedSourceDescription = sourceNote,
                            draftFeeling = nextFeeling,
                            draftSelfRating = nextRating,
                            saveStatus = nextStatus,
                        )
                    }
                }
        }
    }

    fun selectDay(date: LocalDate, syncMonth: Boolean = false) {
        flushDraft()
        val targetMonth = if (syncMonth) YearMonth.from(date) else displayedMonthFlow.value
        selectedDateFlow.value = date
        displayedMonthFlow.value = targetMonth
        persistNavigationSelection(date, targetMonth)

        val cachedEntry = _uiState.value.monthEntries[date]
        val activeDraft = pendingDrafts[date] ?: inFlightDrafts[date]
        val hexagram = cachedEntry?.originalHexId?.let { readingRepository.hexagramOf(it) }

        _uiState.update { state ->
            state.copy(
                selectedDate = date,
                displayedMonth = targetMonth,
                selectedEntry = cachedEntry,
                selectedHexagram = hexagram,
                draftFeeling = activeDraft?.feeling ?: cachedEntry?.feeling.orEmpty(),
                draftSelfRating = activeDraft?.selfRating ?: (cachedEntry?.personalGrade ?: PersonalGrade.UNRATED),
                saveStatus = when {
                    pendingDrafts.containsKey(date) || inFlightDrafts.containsKey(date) -> JournalSaveStatus.SAVING
                    cachedEntry?.hasJournal == true -> JournalSaveStatus.SAVED
                    else -> JournalSaveStatus.IDLE
                },
            )
        }
    }

    fun previousMonth() {
        shiftMonth(-1L)
    }

    fun nextMonth() {
        shiftMonth(1L)
    }

    fun shiftMonth(deltaMonths: Long) {
        flushDraft()
        val targetMonth = displayedMonthFlow.value.plusMonths(deltaMonths)
        val clampedDay = minOf(selectedDateFlow.value.dayOfMonth, targetMonth.lengthOfMonth())
        val nextSelected = targetMonth.atDay(clampedDay)

        displayedMonthFlow.value = targetMonth
        selectedDateFlow.value = nextSelected
        persistNavigationSelection(nextSelected, targetMonth)

        val activeDraft = pendingDrafts[nextSelected] ?: inFlightDrafts[nextSelected]
        _uiState.update { state ->
            state.copy(
                displayedMonth = targetMonth,
                selectedDate = nextSelected,
                selectedEntry = null,
                selectedHexagram = null,
                draftFeeling = activeDraft?.feeling.orEmpty(),
                draftSelfRating = activeDraft?.selfRating ?: PersonalGrade.UNRATED,
                saveStatus = if (activeDraft != null) JournalSaveStatus.SAVING else JournalSaveStatus.IDLE,
            )
        }
    }

    fun jumpToToday() {
        val currentToday = LocalDate.now(clock)
        todayFlow.value = currentToday
        selectDay(currentToday, syncMonth = true)
        _uiState.update { it.copy(today = currentToday) }
    }

    fun updateFeeling(feeling: String) {
        val current = _uiState.value
        if (current.selectedDate.isAfter(current.today)) return

        val clamped = feeling.take(DailyRepository.MAX_FEELING_LENGTH)
        stageDraft(
            date = current.selectedDate,
            draft = JournalDraft(
                feeling = clamped,
                selfRating = current.draftSelfRating,
            ),
        )
    }

    fun updateSelfRating(rating: PersonalGrade) {
        val current = _uiState.value
        if (current.selectedDate.isAfter(current.today)) return

        stageDraft(
            date = current.selectedDate,
            draft = JournalDraft(
                feeling = current.draftFeeling,
                selfRating = rating,
            ),
        )
    }

    private fun stageDraft(date: LocalDate, draft: JournalDraft) {
        pendingDrafts[date] = draft
        persistPendingDraftToSavedState(date, draft)
        _uiState.update { state ->
            if (state.selectedDate != date) return@update state
            state.copy(
                draftFeeling = draft.feeling,
                draftSelfRating = draft.selfRating,
                saveStatus = JournalSaveStatus.SAVING,
            )
        }
        scheduleDebouncedSave()
    }

    private fun scheduleDebouncedSave() {
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(debounceMillis)
            flushDraft()
        }
    }

    fun saveNow() {
        val current = _uiState.value
        if (current.selectedDate.isAfter(current.today)) return

        val draft = JournalDraft(
            feeling = current.draftFeeling.take(DailyRepository.MAX_FEELING_LENGTH),
            selfRating = current.draftSelfRating,
        )
        pendingDrafts[current.selectedDate] = draft
        persistPendingDraftToSavedState(current.selectedDate, draft)
        flushDraft()
    }

    /**
     * Synchronous hook to immediately commit any staged draft before day switch,
     * tab switch, detail open, or lifecycle pause/stop.
     */
    fun flushDraft() {
        debounceJob?.cancel()
        debounceJob = null

        if (pendingDrafts.isEmpty()) return

        val toFlush = LinkedHashMap(pendingDrafts)
        pendingDrafts.clear()
        inFlightDrafts.putAll(toFlush)
        val snapshotToday = todayFlow.value

        lastFlushJob = persistScope.launch(
            context = NonCancellable,
            start = CoroutineStart.UNDISPATCHED,
        ) {
            var hadError = false
            for ((date, draft) in toFlush) {
                if (date.isAfter(snapshotToday)) {
                    inFlightDrafts.remove(date, draft)
                    continue
                }
                try {
                    dailyRecordPort.saveJournal(
                        localDate = date,
                        feeling = draft.feeling,
                        selfRating = draft.selfRating,
                        today = snapshotToday,
                    )
                    clearSavedStateDraftIfMatches(date)
                } catch (_: Throwable) {
                    hadError = true
                } finally {
                    inFlightDrafts.remove(date, draft)
                }
            }

            _uiState.update { state ->
                val activeDate = state.selectedDate
                if (!toFlush.containsKey(activeDate) ||
                    pendingDrafts.containsKey(activeDate) ||
                    inFlightDrafts.containsKey(activeDate)
                ) {
                    return@update state
                }
                val savedDraft = toFlush[activeDate]
                val hasJournal = savedDraft != null && (
                    savedDraft.feeling.isNotBlank() ||
                        savedDraft.selfRating != PersonalGrade.UNRATED
                    )
                state.copy(
                    saveStatus = when {
                        hadError -> JournalSaveStatus.ERROR
                        hasJournal -> JournalSaveStatus.SAVED
                        else -> JournalSaveStatus.IDLE
                    },
                )
            }
        }
    }

    suspend fun awaitFlush() {
        lastFlushJob?.join()
    }

    fun drawToday(onDrawn: (DayRecordSnapshot) -> Unit = {}) {
        flushDraft()
        if (_uiState.value.isDrawing) return
        val targetToday = todayFlow.value

        _uiState.update { it.copy(isDrawing = true) }
        viewModelScope.launch {
            try {
                val snapshot = dailyRecordPort.drawToday(targetToday)
                onDrawn(snapshot)
            } finally {
                _uiState.update { it.copy(isDrawing = false) }
            }
        }
    }

    fun onDateRollover(newToday: LocalDate) {
        val priorToday = todayFlow.value
        if (newToday == priorToday) return

        flushDraft()
        todayFlow.value = newToday

        if (selectedDateFlow.value == priorToday) {
            val newMonth = YearMonth.from(newToday)
            selectedDateFlow.value = newToday
            displayedMonthFlow.value = newMonth
            persistNavigationSelection(newToday, newMonth)
            _uiState.update { state ->
                state.copy(
                    today = newToday,
                    selectedDate = newToday,
                    displayedMonth = newMonth,
                )
            }
        } else {
            _uiState.update { state ->
                state.copy(today = newToday)
            }
        }
    }

    private fun persistNavigationSelection(date: LocalDate, month: YearMonth) {
        savedStateHandle[KEY_SELECTED_DATE] = date.toString()
        savedStateHandle[KEY_DISPLAYED_MONTH] = month.toString()
    }

    private fun persistPendingDraftToSavedState(date: LocalDate, draft: JournalDraft) {
        savedStateHandle[KEY_DRAFT_DATE] = date.toString()
        savedStateHandle[KEY_DRAFT_FEELING] = draft.feeling
        savedStateHandle[KEY_DRAFT_SELF_RATING] = draft.selfRating.toStorageValue()
    }

    private fun clearSavedStateDraftIfMatches(date: LocalDate) {
        if (!pendingDrafts.containsKey(date) &&
            savedStateHandle.get<String>(KEY_DRAFT_DATE) == date.toString()
        ) {
            savedStateHandle.remove<String>(KEY_DRAFT_DATE)
            savedStateHandle.remove<String>(KEY_DRAFT_FEELING)
            savedStateHandle.remove<String>(KEY_DRAFT_SELF_RATING)
        }
    }

    override fun onCleared() {
        flushDraft()
        super.onCleared()
    }

    class Factory(
        private val dailyRecordPort: DailyRecordPort,
        private val readingRepository: ReadingRepository,
        private val clock: Clock = Clock.systemDefaultZone(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            require(modelClass.isAssignableFrom(CalendarViewModel::class.java))
            return CalendarViewModel(
                dailyRecordPort = dailyRecordPort,
                readingRepository = readingRepository,
                clock = clock,
                savedStateHandle = extras.createSavedStateHandle(),
            ) as T
        }
    }

    companion object {
        const val DEFAULT_DEBOUNCE_MILLIS = 550L
        const val KEY_SELECTED_DATE = "cal_selected_date"
        const val KEY_DISPLAYED_MONTH = "cal_displayed_month"
        const val KEY_DRAFT_DATE = "cal_draft_date"
        const val KEY_DRAFT_FEELING = "cal_draft_feeling"
        const val KEY_DRAFT_SELF_RATING = "cal_draft_self_rating"
    }
}
