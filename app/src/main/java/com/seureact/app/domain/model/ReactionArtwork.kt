package com.seureact.app.domain.model

import java.util.UUID

enum class ArtworkKind { TITLE, STICKER }
enum class ArtworkStyle { IMPACT, HEADLINE, HIGHLIGHT }
enum class ArtworkFont { CONDENSED, SANS, SERIF, MONO }

enum class ArtworkSticker(val glyph: String) {
    FIRE("🔥"), EYES("👀"), SHOCK("😮"), ARROW("➡️"), ALERT("⚠️"), HEART("❤️"),
}

/** Center coordinates are fractions of the final output frame, independent of video crops. */
data class ReactionArtwork(
    val id: String = UUID.randomUUID().toString(),
    val kind: ArtworkKind = ArtworkKind.TITLE,
    val text: String = "",
    val style: ArtworkStyle = ArtworkStyle.IMPACT,
    val font: ArtworkFont = ArtworkFont.CONDENSED,
    val sticker: ArtworkSticker = ArtworkSticker.FIRE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
) {
    companion object {
        const val MIN_SCALE = 0.5f
        const val MAX_SCALE = 2f
    }
}
