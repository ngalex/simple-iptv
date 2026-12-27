package com.simpleiptv.tv.data.parser

data class ParsedChannel(
    val name: String,
    val url: String,
    val groupTitle: String = DEFAULT_GROUP,
    val logoUrl: String? = null,
    val tvgId: String? = null
) {
    companion object {
        const val DEFAULT_GROUP = "Sin categoría"
    }
}

data class ParsedPlaylist(
    val channels: List<ParsedChannel>,
    val isDirectStream: Boolean
)

/**
 * Parser de archivos .m3u y .m3u8.
 * Soporta tanto listas de canales (#EXTINF) como manifests HLS directos (#EXT-X-STREAM-INF / #EXT-X-TARGETDURATION).
 */
object M3uParser {

    private val attrRegex = Regex("""([a-zA-Z0-9-]+)="([^"]*)"""")

    fun parse(content: String, fallbackTitle: String, localFilePath: String? = null): ParsedPlaylist {
        val cleaned = content.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val looksLikeHlsManifest = lines.any {
            it.startsWith("#EXT-X-STREAM-INF", ignoreCase = true) ||
                it.startsWith("#EXT-X-TARGETDURATION", ignoreCase = true) ||
                it.startsWith("#EXT-X-MEDIA-SEQUENCE", ignoreCase = true)
        }

        if (looksLikeHlsManifest && localFilePath != null) {
            val streamUri = if (localFilePath.startsWith("file://") ||
                localFilePath.startsWith("http://") ||
                localFilePath.startsWith("https://")
            ) {
                localFilePath
            } else {
                "file://$localFilePath"
            }
            return ParsedPlaylist(
                channels = listOf(
                    ParsedChannel(
                        name = fallbackTitle,
                        url = streamUri,
                        groupTitle = "Stream directo"
                    )
                ),
                isDirectStream = true
            )
        }

        val channels = mutableListOf<ParsedChannel>()
        var pendingName: String? = null
        var pendingGroup: String = ParsedChannel.DEFAULT_GROUP
        var pendingLogo: String? = null
        var pendingTvgId: String? = null

        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }
                    val commaIdx = line.lastIndexOf(',')
                    val titleAfterComma = if (commaIdx >= 0 && commaIdx < line.lastIndex) {
                        line.substring(commaIdx + 1).trim()
                    } else {
                        ""
                    }
                    pendingName = titleAfterComma
                        .ifEmpty { attrs["tvg-name"].orEmpty() }
                        .ifEmpty { "Canal ${channels.size + 1}" }
                    pendingGroup = attrs["group-title"]?.takeIf { it.isNotBlank() }
                        ?: ParsedChannel.DEFAULT_GROUP
                    pendingLogo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                    pendingTvgId = attrs["tvg-id"]?.takeIf { it.isNotBlank() }
                }

                line.startsWith("#") -> {
                    // Ignorar otras directivas (#EXTM3U, #EXTGRP, #EXTVLCOPT, etc.)
                    if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                        val grp = line.substringAfter(':').trim()
                        if (grp.isNotEmpty()) pendingGroup = grp
                    }
                }

                else -> {
                    val name = pendingName ?: "Canal ${channels.size + 1}"
                    channels.add(
                        ParsedChannel(
                            name = name,
                            url = line,
                            groupTitle = pendingGroup,
                            logoUrl = pendingLogo,
                            tvgId = pendingTvgId
                        )
                    )
                    pendingName = null
                    pendingGroup = ParsedChannel.DEFAULT_GROUP
                    pendingLogo = null
                    pendingTvgId = null
                }
            }
        }

        return ParsedPlaylist(
            channels = channels,
            isDirectStream = false
        )
    }
}
