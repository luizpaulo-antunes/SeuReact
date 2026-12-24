package com.seureact.app.data

import com.seureact.app.domain.model.ArtworkFont
import com.seureact.app.domain.model.ArtworkKind
import com.seureact.app.domain.model.ArtworkSticker
import com.seureact.app.domain.model.ArtworkStyle
import com.seureact.app.domain.model.ReactionArtwork
import org.json.JSONArray
import org.json.JSONObject

internal fun encodeArtwork(artwork: List<ReactionArtwork>): String {
    if (artwork.isEmpty()) return "[]"
    val array = JSONArray()
    for (item in artwork) {
        array.put(JSONObject().apply {
            put("id", item.id)
            put("kind", item.kind.name)
            put("text", item.text)
            put("style", item.style.name)
            put("font", item.font.name)
            put("sticker", item.sticker.name)
            put("x", item.centerX.toDouble())
            put("y", item.centerY.toDouble())
            put("scale", item.scale.toDouble())
            put("rotationDegrees", item.rotationDegrees.toDouble())
        })
    }
    return array.toString()
}

internal fun decodeArtwork(json: String): List<ReactionArtwork> {
    if (json == "[]") return emptyList()
    val array = JSONArray(json)
    return List(array.length()) { index ->
        val item = array.getJSONObject(index)
        ReactionArtwork(
            id = item.getString("id"),
            kind = ArtworkKind.valueOf(item.getString("kind")),
            text = item.getString("text"),
            style = ArtworkStyle.valueOf(item.getString("style")),
            font = ArtworkFont.valueOf(item.getString("font")),
            sticker = ArtworkSticker.valueOf(item.getString("sticker")),
            centerX = item.getDouble("x").toFloat(),
            centerY = item.getDouble("y").toFloat(),
            scale = item.getDouble("scale").toFloat(),
            rotationDegrees = item.optDouble("rotationDegrees", 0.0).toFloat(),
        )
    }
}
