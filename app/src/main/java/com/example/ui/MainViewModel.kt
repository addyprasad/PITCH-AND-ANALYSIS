package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiChatMessage
import com.example.data.ai.AiCoachReport
import com.example.data.ai.AiRepository
import com.example.data.local.BatterHand
import com.example.data.local.BowlerEntity
import com.example.data.local.CricketRepository
import com.example.data.local.DeliveryEntity
import com.example.data.local.DeliveryOutcome
import com.example.data.local.DeliveryType
import com.example.data.local.LengthZone
import com.example.data.local.PitchCondition
import com.example.data.local.PitchViewMode
import com.example.data.local.SessionEntity
import com.example.data.local.TargetPreset
import com.example.domain.BowlerComparisonRow
import com.example.domain.BowlingAnalytics
import com.example.domain.BowlingStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OutcomeFilter(val label: String) {
    ALL("All"),
    WICKETS("Wickets"),
    DOTS("Dots"),
    BOUNDARIES("4s/6s"),
}

enum class AppTab(val label: String) {
    PITCH("Pitch Map"),
    STATS("Stats"),
    COACH("AI Coach"),
    SPELLS("Spells"),
}

data class PendingPitchTap(
    val pitchX: Float,
    val pitchY: Float,
)

data class MainUiState(
    val isLoading: Boolean = true,
    val selectedTab: AppTab = AppTab.PITCH,
    val bowlers: List<BowlerEntity> = emptyList(),
    val sessions: List<SessionEntity> = emptyList(),
    val allDeliveries: List<DeliveryEntity> = emptyList(),
    val selectedSessionId: Long? = null,
    val statsBowlerFilterId: Long? = null, // null = all bowlers
    val viewMode: PitchViewMode = PitchViewMode.BALLS,
    val batterHand: BatterHand = BatterHand.RHB,
    val showTargetZone: Boolean = true,
    val outcomeFilter: OutcomeFilter = OutcomeFilter.ALL,
    val lengthFilter: LengthZone? = null,
    val selectedDeliveryId: Long? = null,
    val pendingTap: PendingPitchTap? = null,
    val toastMessage: String? = null,
    val aiReport: AiCoachReport? = null,
    val isAiGenerating: Boolean = false,
    val aiMessages: List<AiChatMessage> = emptyList(),
    val isAiChatLoading: Boolean = false,
    val isLiveAiConnected: Boolean = false,
) {
    val activeSession: SessionEntity?
        get() = sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull()

    val activeBowler: BowlerEntity?
        get() {
            val session = activeSession ?: return bowlers.firstOrNull()
            return bowlers.firstOrNull { it.id == session.bowlerId } ?: bowlers.firstOrNull()
        }

    val activeTargetPreset: TargetPreset
        get() = activeSession?.let { s ->
            TargetPreset.entries.firstOrNull { it.name == s.targetPreset }
        } ?: TargetPreset.TOP_OF_OFF

    val activePitchCondition: PitchCondition
        get() = activeSession?.let { s ->
            PitchCondition.entries.firstOrNull { it.name == s.pitchCondition }
        } ?: PitchCondition.BALANCED

    val sessionDeliveries: List<DeliveryEntity>
        get() {
            val sid = activeSession?.id ?: return emptyList()
            return allDeliveries.filter { it.sessionId == sid }
        }

    val filteredPitchDeliveries: List<DeliveryEntity>
        get() = sessionDeliveries.filter { d ->
            val outcome = BowlingAnalytics.outcomeOf(d)
            val outcomeOk = when (outcomeFilter) {
                OutcomeFilter.ALL -> true
                OutcomeFilter.WICKETS -> outcome.isWicket
                OutcomeFilter.DOTS -> outcome == DeliveryOutcome.DOT
                OutcomeFilter.BOUNDARIES -> outcome.isBoundary
            }
            val lengthOk = lengthFilter == null ||
                com.example.data.local.PitchGeometry.lengthZoneOf(d.pitchY) == lengthFilter
            outcomeOk && lengthOk
        }

    val activeSessionStats: BowlingStats
        get() = BowlingAnalytics.compute(sessionDeliveries, activeTargetPreset)

    val filteredStatsDeliveries: List<DeliveryEntity>
        get() = if (statsBowlerFilterId == null) {
            allDeliveries
        } else {
            allDeliveries.filter { it.bowlerId == statsBowlerFilterId }
        }

    val aggregatedStats: BowlingStats
        get() = BowlingAnalytics.compute(filteredStatsDeliveries, activeTargetPreset)

    val leaderboard: List<BowlerComparisonRow>
        get() = BowlingAnalytics.buildLeaderboard(bowlers, allDeliveries, activeTargetPreset)

    val selectedDelivery: DeliveryEntity?
        get() = sessionDeliveries.firstOrNull { it.id == selectedDeliveryId }
}

class MainViewModel(
    private val repository: CricketRepository,
    private val aiRepository: AiRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(isLiveAiConnected = aiRepository.isLiveAiConnected)
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var chatIdSeq = 1L

    init {
        viewModelScope.launch {
            repository.seedSampleDataIfEmpty()
        }

        viewModelScope.launch {
            combine(
                repository.bowlers,
                repository.sessions,
                repository.allDeliveries,
            ) { bowlers, sessions, deliveries ->
                Triple(bowlers, sessions, deliveries)
            }.collect { (bowlers, sessions, deliveries) ->
                _uiState.update { current ->
                    val resolvedSessionId = when {
                        current.selectedSessionId != null && sessions.any { it.id == current.selectedSessionId } ->
                            current.selectedSessionId
                        else -> sessions.firstOrNull()?.id
                    }
                    val resolvedDeliveryId = if (deliveries.any { it.id == current.selectedDeliveryId }) {
                        current.selectedDeliveryId
                    } else {
                        null
                    }
                    current.copy(
                        isLoading = false,
                        bowlers = bowlers,
                        sessions = sessions,
                        allDeliveries = deliveries,
                        selectedSessionId = resolvedSessionId,
                        selectedDeliveryId = resolvedDeliveryId,
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == AppTab.COACH && _uiState.value.aiReport == null && !_uiState.value.isAiGenerating) {
            generateAiAnalysis()
        }
    }

    fun selectSession(sessionId: Long) {
        _uiState.update {
            it.copy(
                selectedSessionId = sessionId,
                selectedDeliveryId = null,
                pendingTap = null,
                aiReport = null,
            )
        }
    }

    fun selectStatsBowler(bowlerId: Long?) {
        _uiState.update { it.copy(statsBowlerFilterId = bowlerId) }
    }

    fun setViewMode(mode: PitchViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun setBatterHand(hand: BatterHand) {
        _uiState.update { it.copy(batterHand = hand) }
    }

    fun toggleTargetZone() {
        _uiState.update { it.copy(showTargetZone = !it.showTargetZone) }
    }

    fun setTargetPreset(preset: TargetPreset) {
        val session = _uiState.value.activeSession ?: return
        viewModelScope.launch {
            repository.updateSession(session.copy(targetPreset = preset.name))
        }
    }

    fun setOutcomeFilter(filter: OutcomeFilter) {
        _uiState.update { it.copy(outcomeFilter = filter) }
    }

    fun setLengthFilter(zone: LengthZone?) {
        _uiState.update { it.copy(lengthFilter = zone) }
    }

    fun onPitchTapped(pitchX: Float, pitchY: Float) {
        val clampedX = pitchX.coerceIn(0.05f, 0.95f)
        val clampedY = pitchY.coerceIn(0.04f, 0.96f)
        _uiState.update {
            it.copy(
                selectedDeliveryId = null,
                pendingTap = PendingPitchTap(clampedX, clampedY),
            )
        }
    }

    fun openQuickLogCenter() {
        onPitchTapped(0.42f, 0.44f)
    }

    fun dismissPendingTap() {
        _uiState.update { it.copy(pendingTap = null) }
    }

    fun selectDelivery(deliveryId: Long?) {
        _uiState.update { it.copy(selectedDeliveryId = deliveryId, pendingTap = null) }
    }

    fun saveDelivery(
        pitchX: Float,
        pitchY: Float,
        speedKmh: Float,
        outcome: DeliveryOutcome,
        deliveryType: DeliveryType,
        batterHand: BatterHand,
        note: String,
    ) {
        val state = _uiState.value
        val session = state.activeSession ?: return
        viewModelScope.launch {
            val newId = repository.addDelivery(
                DeliveryEntity(
                    sessionId = session.id,
                    bowlerId = session.bowlerId,
                    pitchX = pitchX.coerceIn(0.04f, 0.96f),
                    pitchY = pitchY.coerceIn(0.03f, 0.97f),
                    speedKmh = speedKmh,
                    outcome = outcome.name,
                    deliveryType = deliveryType.name,
                    batterHand = batterHand.name,
                    note = note.trim(),
                )
            )
            _uiState.update {
                it.copy(
                    pendingTap = null,
                    selectedDeliveryId = newId,
                    batterHand = batterHand,
                    aiReport = null,
                    toastMessage = "Ball logged (${outcome.label})",
                )
            }
        }
    }

    fun undoLastDelivery() {
        val last = _uiState.value.sessionDeliveries.lastOrNull() ?: return
        viewModelScope.launch {
            repository.deleteDelivery(last.id)
            _uiState.update {
                it.copy(
                    selectedDeliveryId = null,
                    aiReport = null,
                    toastMessage = "Undid last delivery",
                )
            }
        }
    }

    fun deleteDelivery(deliveryId: Long) {
        viewModelScope.launch {
            repository.deleteDelivery(deliveryId)
            _uiState.update {
                it.copy(
                    selectedDeliveryId = if (it.selectedDeliveryId == deliveryId) null else it.selectedDeliveryId,
                    aiReport = null,
                    toastMessage = "Delivery removed",
                )
            }
        }
    }

    fun addBowler(name: String, style: String, targetSpeedKmh: Float, teamName: String) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch {
            repository.addBowler(
                BowlerEntity(
                    name = cleanName,
                    style = style.ifBlank { "Right-Arm Fast" },
                    targetSpeedKmh = targetSpeedKmh,
                    teamName = teamName.ifBlank { "Squad XI" },
                )
            )
            _uiState.update { it.copy(toastMessage = "Added bowler $cleanName") }
        }
    }

    fun createSession(
        bowlerId: Long,
        title: String,
        opponent: String,
        matchType: String,
        pitchCondition: PitchCondition,
        targetPreset: TargetPreset,
    ) {
        val cleanTitle = title.trim().ifBlank { "$matchType Spell" }
        viewModelScope.launch {
            val newId = repository.addSession(
                SessionEntity(
                    bowlerId = bowlerId,
                    title = cleanTitle,
                    opponent = opponent.trim().ifBlank { "Practice Nets" },
                    matchType = matchType,
                    pitchCondition = pitchCondition.name,
                    targetPreset = targetPreset.name,
                    isSample = false,
                )
            )
            _uiState.update {
                it.copy(
                    selectedSessionId = newId,
                    selectedTab = AppTab.PITCH,
                    selectedDeliveryId = null,
                    aiReport = null,
                    toastMessage = "Started $cleanTitle",
                )
            }
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            _uiState.update { it.copy(aiReport = null, toastMessage = "Spell deleted") }
        }
    }

    fun clearSessionDeliveries(sessionId: Long) {
        viewModelScope.launch {
            repository.clearSessionDeliveries(sessionId)
            _uiState.update {
                it.copy(
                    selectedDeliveryId = null,
                    aiReport = null,
                    toastMessage = "Cleared all balls in spell",
                )
            }
        }
    }

    fun generateAiAnalysis() {
        val state = _uiState.value
        val stats = state.activeSessionStats
        val bowler = state.activeBowler
        val pitchCondition = state.activePitchCondition
        val targetPreset = state.activeTargetPreset

        viewModelScope.launch {
            _uiState.update { it.copy(isAiGenerating = true) }
            val report = aiRepository.analyzeSpell(
                bowler = bowler,
                stats = stats,
                pitchCondition = pitchCondition,
                targetPreset = targetPreset,
            )
            _uiState.update { it.copy(aiReport = report, isAiGenerating = false) }
        }
    }

    fun askAiCoach(question: String) {
        val clean = question.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        val userMsg = AiChatMessage(id = chatIdSeq++, isUser = true, text = clean, isPreview = false)
        _uiState.update {
            it.copy(
                aiMessages = it.aiMessages + userMsg,
                isAiChatLoading = true,
            )
        }
        viewModelScope.launch {
            val reply = aiRepository.askCoach(
                question = clean,
                bowler = state.activeBowler,
                stats = state.activeSessionStats,
                targetPreset = state.activeTargetPreset,
            )
            val botMsg = AiChatMessage(
                id = chatIdSeq++,
                isUser = false,
                text = reply,
                isPreview = !aiRepository.isLiveAiConnected,
            )
            _uiState.update {
                it.copy(
                    aiMessages = it.aiMessages + botMsg,
                    isAiChatLoading = false,
                )
            }
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    companion object {
        fun factory(
            repository: CricketRepository,
            aiRepository: AiRepository,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(repository, aiRepository) as T
            }
        }
    }
}
