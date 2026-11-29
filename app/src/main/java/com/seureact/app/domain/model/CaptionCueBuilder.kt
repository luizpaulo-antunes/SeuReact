package com.seureact.app.domain.model

object CaptionCueBuilder {
    fun build(words: List<CaptionWord>, durationMs: Long): List<CaptionCue> {
        if (words.isEmpty()) return emptyList()
        val sorted = words.sortedBy(CaptionWord::startMs)
        val ordered = sorted.mapIndexed { index, word ->
            val nextStart = sorted.getOrNull(index + 1)?.startMs
            word.copy(
                startMs = word.startMs.coerceAtLeast(0L),
                endMs = maxOf(word.startMs + MINIMUM_WORD_DURATION_MS, minOf(word.endMs, nextStart ?: durationMs)),
            )
        }
        val groups = mutableListOf<List<CaptionWord>>()
        var current = mutableListOf<CaptionWord>()
        ordered.forEach { word ->
            val exceedsDuration = current.isNotEmpty() && word.endMs - current.first().startMs > MAXIMUM_CUE_DURATION_MS
            if (current.size >= MAXIMUM_WORDS || exceedsDuration) {
                groups += current
                current = mutableListOf()
            }
            current += word
            if (word.text.trimEnd().lastOrNull() in SENTENCE_ENDINGS) {
                groups += current
                current = mutableListOf()
            }
        }
        if (current.isNotEmpty()) groups += current
        return groups.map { cueWords ->
            CaptionCue(
                startMs = cueWords.first().startMs,
                endMs = (cueWords.last().endMs + CUE_TAIL_MS).coerceAtMost(durationMs).coerceAtLeast(cueWords.first().startMs + 1L),
                text = cueWords.joinToString(" ") { it.text }.replace(" ,", ",").replace(" .", "."),
                words = cueWords,
            )
        }
    }

    fun evenlyTimed(text: String, durationMs: Long): List<CaptionCue> {
        val tokens = text.trim().split(Regex("\\s+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return emptyList()
        val slotMs = (durationMs / tokens.size).coerceAtLeast(MINIMUM_WORD_DURATION_MS)
        return build(
            tokens.mapIndexed { index, token ->
                val start = index * slotMs
                CaptionWord(token, start, (start + slotMs).coerceAtMost(durationMs))
            },
            durationMs,
        )
    }

    private const val MAXIMUM_WORDS = 6
    private const val MAXIMUM_CUE_DURATION_MS = 2_800L
    private const val MINIMUM_WORD_DURATION_MS = 120L
    private const val CUE_TAIL_MS = 180L
    private val SENTENCE_ENDINGS = setOf('.', '!', '?')
}
