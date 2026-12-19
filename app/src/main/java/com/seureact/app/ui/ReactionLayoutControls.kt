package com.seureact.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.seureact.app.domain.model.ReactionLayout

internal val ReactionLayout.displayName: String
    get() = when (this) {
        ReactionLayout.SOURCE_PRIMARY -> "Vídeo principal"
        ReactionLayout.CAMERA_PRIMARY -> "Câmera principal"
        ReactionLayout.CAMERA_TOP_HALF -> "Meio a meio"
        ReactionLayout.CAMERA_TOP_THIRD -> "Câmera em 1/3"
    }

@Composable
internal fun ReactionLayoutControls(selected: ReactionLayout, onSelect: (ReactionLayout) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Layout da reação", style = MaterialTheme.typography.labelLarge)
        ReactionLayout.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { layout ->
                    val active = layout == selected
                    Surface(
                        modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.small)
                            .selectable(active, role = Role.RadioButton, onClick = { onSelect(layout) }),
                        shape = MaterialTheme.shapes.small,
                        color = if (active) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Row(
                            Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LayoutDiagram(layout)
                            Text(layout.displayName, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LayoutDiagram(layout: ReactionLayout) {
    val camera = MaterialTheme.colorScheme.secondary
    val video = MaterialTheme.colorScheme.outline
    val fraction = layout.topCameraFraction
    Box(Modifier.size(21.dp, 32.dp).clip(RoundedCornerShape(3.dp)).background(video)) {
        when {
            fraction != null -> Box(Modifier.fillMaxWidth().fillMaxHeight(fraction).background(camera))
            layout == ReactionLayout.CAMERA_PRIMARY -> {
                Box(Modifier.fillMaxSize().background(camera))
                Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(8.dp).background(video, CircleShape))
            }
            else -> Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(8.dp).background(camera, CircleShape))
        }
    }
}
