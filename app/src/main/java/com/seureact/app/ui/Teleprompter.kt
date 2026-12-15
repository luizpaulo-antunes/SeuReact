package com.seureact.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.flow.collectLatest

private const val MAX_TELEPROMPTER_CHARACTERS = 20_000

@Immutable
data class TeleprompterSettings(
    val script: String = "",
    val speed: TeleprompterSpeed = TeleprompterSpeed.MEDIUM,
    val enabled: Boolean = false,
) {
    val canOpenOnRecording: Boolean get() = enabled && script.isNotBlank()
}

enum class TeleprompterSpeed(
    val label: String,
    val dpPerSecond: Float,
) {
    SLOW("Lenta", 8f),
    MEDIUM("Média", 12f),
    FAST("Rápida", 18f),
}

enum class TeleprompterPhase { PAUSED, RUNNING, FINISHED }

@Stable
class TeleprompterState internal constructor(
    visible: Boolean = false,
    editing: Boolean = false,
    private val onVisibilitySelected: (Boolean) -> Unit,
) {
    private var resumeAfterEditing = false
    var isVisible by mutableStateOf(visible)
        private set
    var isEditing by mutableStateOf(editing)
        private set
    var phase by mutableStateOf(TeleprompterPhase.PAUSED)
        private set
    internal var resetRequest by mutableIntStateOf(0)
        private set

    fun openEditor() {
        resumeAfterEditing = phase == TeleprompterPhase.RUNNING
        pause()
        isEditing = true
    }

    fun dismissEditor() {
        isEditing = false
        if (resumeAfterEditing) start()
        resumeAfterEditing = false
    }

    fun saveAndShow() {
        isEditing = false
        isVisible = true
        phase = if (resumeAfterEditing) TeleprompterPhase.RUNNING else TeleprompterPhase.PAUSED
        resumeAfterEditing = false
    }

    fun hide() {
        pause()
        isVisible = false
        isEditing = false
        resumeAfterEditing = false
    }

    fun restart() {
        resetRequest++
        isVisible = true
        phase = TeleprompterPhase.PAUSED
    }

    fun pause() {
        if (phase == TeleprompterPhase.RUNNING) phase = TeleprompterPhase.PAUSED
    }

    fun start(reset: Boolean = false) {
        if (reset || phase == TeleprompterPhase.FINISHED) resetRequest++
        isVisible = true
        phase = TeleprompterPhase.RUNNING
    }

    fun togglePlayback() {
        if (phase == TeleprompterPhase.RUNNING) pause() else start()
    }

    internal fun finish() {
        phase = TeleprompterPhase.FINISHED
    }

    fun hideByUser() {
        onVisibilitySelected(false)
        hide()
    }

    fun showByUser() {
        onVisibilitySelected(true)
        start()
    }

    fun onRecordingStarted(settings: TeleprompterSettings) {
        if (settings.canOpenOnRecording) start(reset = true) else hide()
    }
}

@Composable
fun rememberTeleprompterState(
    settings: TeleprompterSettings,
    onSettingsChange: (TeleprompterSettings) -> Unit,
): TeleprompterState {
    val updateVisibility by rememberUpdatedState<(Boolean) -> Unit> { enabled ->
        onSettingsChange(settings.copy(enabled = enabled))
    }
    fun create(editing: Boolean) = TeleprompterState(
        visible = settings.canOpenOnRecording,
        editing = editing,
        onVisibilitySelected = { updateVisibility(it) },
    )
    val saver = Saver<TeleprompterState, List<Boolean>>(
        save = { listOf(it.isVisible, it.isEditing) },
        restore = { create(editing = it.getOrElse(1) { false }) },
    )
    return rememberSaveable(saver = saver) { create(editing = false) }
}

@Composable
fun TeleprompterButton(
    settings: TeleprompterSettings,
    state: TeleprompterState,
    enabled: Boolean,
    showLabel: Boolean,
    darkChrome: Boolean,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val hasScript = settings.script.isNotBlank()
    val actionLabel = when {
        !hasScript -> "Adicionar roteiro ao teleprompter"
        state.isVisible -> "Ocultar teleprompter"
        else -> "Mostrar teleprompter"
    }
    val statusLabel = when {
        !hasScript -> "Sem roteiro"
        !state.isVisible -> "Oculto"
        state.phase == TeleprompterPhase.RUNNING -> "Rolando"
        state.phase == TeleprompterPhase.FINISHED -> "Finalizado"
        else -> "Pausado"
    }
    val onClick = {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        when {
            !hasScript -> state.openEditor()
            state.isVisible -> state.hideByUser()
            else -> state.showByUser()
        }
    }
    val semanticsModifier = Modifier.semantics {
        contentDescription = actionLabel
        stateDescription = statusLabel
    }

    when {
        showLabel && !darkChrome -> OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.fillMaxWidth().heightIn(min = 52.dp).then(semanticsModifier),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Article, null, Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(if (hasScript) "Teleprompter • $statusLabel" else "Adicionar roteiro")
        }
        showLabel -> Column(
            modifier = modifier.width(88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f),
            ) {
                IconButton(
                    onClick = onClick,
                    enabled = enabled,
                    modifier = Modifier.size(52.dp).then(semanticsModifier),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Article, null, tint = Color.White)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Roteiro",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = if (enabled) 0.74f else 0.38f),
                maxLines = 1,
            )
        }
        else -> Surface(
            modifier = modifier.size(52.dp),
            shape = CircleShape,
            color = if (darkChrome) Color.Black.copy(alpha = 0.68f) else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (darkChrome) Color.White else MaterialTheme.colorScheme.onSecondaryContainer,
            tonalElevation = 3.dp,
        ) {
            IconButton(
                onClick = onClick,
                enabled = enabled,
                modifier = semanticsModifier,
            ) {
                Icon(Icons.AutoMirrored.Filled.Article, null)
            }
        }
    }
}

@Composable
fun TeleprompterOverlay(
    settings: TeleprompterSettings,
    state: TeleprompterState,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    val engine = remember { TeleprompterScrollEngine(settings.speed.dpPerSecond.toDouble()) }
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var contentHeightPx by remember { mutableIntStateOf(0) }
    var lifecycleActive by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    val contentMeasured = viewportHeightPx > 0 && contentHeightPx > 0

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> lifecycleActive = true
                Lifecycle.Event.ON_STOP -> lifecycleActive = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(settings.script, state.resetRequest) {
        engine.reset()
        scrollState.scrollTo(0)
    }
    LaunchedEffect(settings.speed) {
        withFrameNanos { nowNanos ->
            engine.setSpeed(settings.speed.dpPerSecond.toDouble(), nowNanos)
        }
    }
    LaunchedEffect(state.phase, contentMeasured, scrollState.maxValue, lifecycleActive) {
        when (state.phase) {
            TeleprompterPhase.RUNNING -> if (lifecycleActive) {
                withFrameNanos { nowNanos -> engine.start(nowNanos, reset = false) }
                while (true) {
                    val nowNanos = withFrameNanos { it }
                    val maxPositionDp = with(density) { scrollState.maxValue.toDp().value.toDouble() }
                    val positionDp = engine.tick(
                        nowNanos = nowNanos,
                        maxPositionDp = maxPositionDp,
                        contentMeasured = contentMeasured,
                    )
                    scrollState.scrollTo(with(density) { positionDp.dp.roundToPx() })
                    if (engine.phase == TeleprompterPhase.FINISHED) {
                        state.finish()
                        break
                    }
                }
            } else engine.pause()
            TeleprompterPhase.PAUSED -> engine.pause()
            TeleprompterPhase.FINISHED -> engine.pause()
        }
    }
    LaunchedEffect(state.phase, density) {
        if (state.phase == TeleprompterPhase.PAUSED) {
            snapshotFlow { scrollState.value }.collectLatest { positionPx ->
                engine.seek(with(density) { positionPx.toDp().value.toDouble() })
            }
        }
    }

    AnimatedVisibility(
        visible = state.isVisible && settings.script.isNotBlank(),
        modifier = modifier,
        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.98f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.98f),
    ) {
        Surface(
            modifier = Modifier.widthIn(max = if (compact) 560.dp else 420.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xE6111115),
            contentColor = Color(0xFFF7F5FA),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 8.dp,
        ) {
            Column {
                TeleprompterHeader(state)
                Box(
                    Modifier.fillMaxWidth()
                        .height(if (compact) 112.dp else 184.dp)
                        .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                        .background(Color.Black.copy(alpha = 0.18f))
                        .onSizeChanged { viewportHeightPx = it.height }
                        .clearAndSetSemantics { },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .verticalScroll(
                                state = scrollState,
                                enabled = state.phase != TeleprompterPhase.RUNNING,
                            )
                            .onSizeChanged { contentHeightPx = it.height }
                            .padding(horizontal = if (compact) 28.dp else 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(if (compact) 40.dp else 66.dp))
                        Text(
                            settings.script,
                            color = Color(0xFFF7F5FA),
                            style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            lineHeight = if (compact) MaterialTheme.typography.titleMedium.lineHeight * 1.18f else MaterialTheme.typography.titleLarge.lineHeight * 1.18f,
                        )
                        Spacer(Modifier.height(if (compact) 40.dp else 66.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TeleprompterHeader(state: TeleprompterState) {
    val status = when (state.phase) {
        TeleprompterPhase.RUNNING -> "Rolando"
        TeleprompterPhase.FINISHED -> "Finalizado"
        TeleprompterPhase.PAUSED -> "Pausado"
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).semantics {
                contentDescription = "Teleprompter"
                stateDescription = status
            },
        ) {
            Text(
                "ROTEIRO",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.48f),
                maxLines = 1,
            )
        }
        IconButton(onClick = state::restart, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.RestartAlt, "Reiniciar roteiro", tint = Color.White)
        }
        IconButton(onClick = state::togglePlayback, modifier = Modifier.size(48.dp)) {
            Icon(
                if (state.phase == TeleprompterPhase.RUNNING) Icons.Default.Pause else Icons.Default.PlayArrow,
                if (state.phase == TeleprompterPhase.RUNNING) "Pausar roteiro" else "Continuar roteiro",
                tint = Color.White,
            )
        }
        IconButton(onClick = state::openEditor, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Edit, "Editar roteiro", tint = Color.White)
        }
        IconButton(onClick = state::hideByUser, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Default.Close, "Ocultar teleprompter", tint = Color.White)
        }
    }
}

@Composable
fun TeleprompterEditorDialog(
    settings: TeleprompterSettings,
    state: TeleprompterState,
    onSave: (TeleprompterSettings) -> Unit,
) {
    if (!state.isEditing) return
    var draft by rememberSaveable(settings.script, state.isEditing) { mutableStateOf(settings.script) }
    var speed by rememberSaveable(settings.speed, state.isEditing) { mutableStateOf(settings.speed) }
    val canConfirm = draft.isNotBlank() || settings.script.isNotBlank()
    val clearing = draft.isBlank() && settings.script.isNotBlank()

    AlertDialog(
        onDismissRequest = state::dismissEditor,
        icon = { Icon(Icons.AutoMirrored.Filled.Article, null) },
        title = { Text("Teleprompter") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Cole seu roteiro e escolha o ritmo da rolagem.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(MAX_TELEPROMPTER_CHARACTERS) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 168.dp, max = 300.dp),
                    label = { Text("Roteiro do teleprompter") },
                    placeholder = { Text("Cole ou digite o que você quer falar…") },
                    supportingText = {
                        Text("${draft.length} / $MAX_TELEPROMPTER_CHARACTERS caracteres")
                    },
                    minLines = 6,
                    maxLines = 12,
                )
                Spacer(Modifier.height(16.dp))
                Text("Velocidade", style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TeleprompterSpeed.entries.forEach { option ->
                        FilterChip(
                            selected = speed == option,
                            onClick = { speed = option },
                            label = { Text(option.label) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "O roteiro serve apenas como apoio na tela e não aparece no vídeo gravado ou exportado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canConfirm,
                onClick = {
                    if (clearing) {
                        onSave(TeleprompterSettings(speed = speed))
                        state.hide()
                    } else {
                        onSave(TeleprompterSettings(script = draft.trim(), speed = speed, enabled = true))
                        state.saveAndShow()
                    }
                },
            ) { Text(if (clearing) "Apagar roteiro" else "Salvar e mostrar") }
        },
        dismissButton = {
            TextButton(onClick = state::dismissEditor) { Text("Cancelar") }
        },
    )
}
