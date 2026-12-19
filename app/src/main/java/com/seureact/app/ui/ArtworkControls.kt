package com.seureact.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.seureact.app.domain.model.ArtworkFont
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ArtworkSticker
import com.seureact.app.domain.model.ArtworkStyle
import com.seureact.app.domain.model.ReactionArtwork
import com.seureact.app.media.ReactionArtworkPainter
import kotlin.math.roundToInt

@Composable
internal fun ArtworkControls(
    artwork: List<ReactionArtwork>,
    onArtworkChange: (List<ReactionArtwork>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = artwork.firstOrNull { it.id == selectedId } ?: artwork.lastOrNull()

    fun add(item: ReactionArtwork) {
        selectedId = item.id
        onArtworkChange(artwork + item)
    }

    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Títulos e adesivos aparecem durante todo o vídeo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { add(ReactionArtwork()) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Novo título")
            }
            OutlinedButton(
                onClick = { add(ReactionArtwork(kind = ArtworkKind.STICKER, centerX = 0.78f, centerY = 0.30f)) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Novo adesivo")
            }
        }
        if (selected != null) {
            if (artwork.size > 1) {
                val listState = rememberLazyListState()
                LaunchedEffect(selected.id) {
                    val index = artwork.indexOfFirst { it.id == selected.id }
                    if (listState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                        listState.scrollToItem(index)
                    }
                }
                LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(artwork, key = ReactionArtwork::id) { item ->
                        FilterChip(
                            selected = item.id == selected.id,
                            onClick = { selectedId = item.id },
                            label = {
                                val name = when (item.kind) {
                                    ArtworkKind.TITLE -> item.text.ifBlank { "Título sem texto" }
                                    ArtworkKind.STICKER -> item.sticker.label()
                                }
                                Text(name, Modifier.widthIn(max = 132.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            leadingIcon = {
                                when (item.kind) {
                                    ArtworkKind.TITLE -> Icon(Icons.Default.Title, null, Modifier.size(18.dp))
                                    ArtworkKind.STICKER -> Text(item.sticker.glyph)
                                }
                            },
                        )
                    }
                }
            }
            key(selected.id) {
                val update: (ReactionArtwork) -> Unit = { edited ->
                    onArtworkChange(artwork.map { if (it.id == edited.id) edited else it })
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.medium) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val isTitle = selected.kind == ArtworkKind.TITLE
                            Text(
                                if (isTitle) "Editar título" else "Escolher adesivo",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            IconButton(onClick = { onArtworkChange(artwork.filterNot { it.id == selected.id }) }) {
                                Icon(Icons.Default.DeleteOutline, if (isTitle) "Excluir título" else "Excluir adesivo")
                            }
                        }
                        when (selected.kind) {
                            ArtworkKind.TITLE -> TitleControls(selected, update)
                            ArtworkKind.STICKER -> StickerChoices(selected.sticker) { update(selected.copy(sticker = it)) }
                        }
                        PlacementControls(selected, update)
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleControls(item: ReactionArtwork, update: (ReactionArtwork) -> Unit) {
    OutlinedTextField(
        value = item.text,
        onValueChange = { update(item.copy(text = it)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Texto do título") },
        maxLines = 4,
    )
    Text("Estilo", style = MaterialTheme.typography.labelLarge)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArtworkStyle.entries.forEach { style ->
            val painter = remember { ReactionArtworkPainter() }
            val sample = remember(style, item.font) {
                listOf(ReactionArtwork(id = "sample", text = "Seu\ntítulo", style = style, font = item.font, scale = 2f))
            }
            FilterChip(
                selected = item.style == style,
                onClick = { update(item.copy(style = style)) },
                label = {
                    Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.width(64.dp).height(36.dp)) {
                            clipRect {
                                translate(top = (size.height - size.width) / 2f) {
                                    painter.draw(drawContext.canvas.nativeCanvas, sample, size.width, size.width)
                                }
                            }
                        }
                        Text(style.label(), style = MaterialTheme.typography.labelMedium)
                    }
                },
            )
        }
    }
    Text("Fonte", style = MaterialTheme.typography.labelLarge)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArtworkFont.entries.forEach { font ->
            val fontFamily = remember(font) { FontFamily(ReactionArtworkPainter.typeface(font)) }
            FilterChip(
                selected = item.font == font,
                onClick = { update(item.copy(font = font)) },
                label = { Text(font.label(), fontFamily = fontFamily) },
            )
        }
    }
}

@Composable
private fun StickerChoices(selected: ArtworkSticker, onSelect: (ArtworkSticker) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ArtworkSticker.entries.forEach { sticker ->
            FilterChip(
                selected == sticker,
                { onSelect(sticker) },
                label = {
                    Text(
                        sticker.glyph,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { contentDescription = sticker.label() },
                    )
                },
            )
        }
    }
}

@Composable
private fun PlacementControls(item: ReactionArtwork, update: (ReactionArtwork) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    TextButton(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "Expandido" else "Recolhido" },
    ) {
        Text("Posição e tamanho", Modifier.weight(1f))
        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
    }
    AnimatedVisibility(expanded) {
        Column {
            ArtworkSlider("Posição horizontal", item.centerX, 0f..1f) { update(item.copy(centerX = it)) }
            ArtworkSlider("Posição vertical", item.centerY, 0f..1f) { update(item.copy(centerY = it)) }
            ArtworkSlider("Tamanho", item.scale, ReactionArtwork.MIN_SCALE..ReactionArtwork.MAX_SCALE) {
                update(item.copy(scale = it))
            }
        }
    }
}

@Composable
private fun ArtworkSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val percentage = "${(value * 100).roundToInt()}%"
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Text(percentage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Slider(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        modifier = Modifier.semantics {
            contentDescription = label
            stateDescription = percentage
        },
    )
}

private fun ArtworkStyle.label(): String = when (this) {
    ArtworkStyle.IMPACT -> "Impacto"
    ArtworkStyle.HEADLINE -> "Manchete"
    ArtworkStyle.HIGHLIGHT -> "Destaque"
}

private fun ArtworkFont.label(): String = when (this) {
    ArtworkFont.CONDENSED -> "Condensada"
    ArtworkFont.SANS -> "Sem serifa"
    ArtworkFont.SERIF -> "Serifada"
    ArtworkFont.MONO -> "Mono"
}

private fun ArtworkSticker.label(): String = when (this) {
    ArtworkSticker.FIRE -> "Fogo"
    ArtworkSticker.EYES -> "Olhos"
    ArtworkSticker.SHOCK -> "Surpresa"
    ArtworkSticker.ARROW -> "Seta"
    ArtworkSticker.ALERT -> "Alerta"
    ArtworkSticker.HEART -> "Coração"
}
