package cool.sink.mobile.data

import cool.sink.mobile.util.decodeUrlForDisplay
import java.util.Locale

enum class TagMatchMode {
    ALL,
    ANY,
}

data class TagStreamState(
    val cursor: String? = null,
    val complete: Boolean = false,
    val buffer: List<Link> = emptyList(),
)

sealed interface MultiTagPageState {
    data class AllTags(
        val pivotTag: String,
        val cursor: String? = null,
        val complete: Boolean = false,
        val seenSlugs: Set<String> = emptySet(),
    ) : MultiTagPageState

    data class AnyTags(
        val streams: Map<String, TagStreamState>,
        val seenSlugs: Set<String> = emptySet(),
    ) : MultiTagPageState
}

data class MultiTagPageResult(
    val links: List<Link>,
    val nextState: MultiTagPageState,
    val listComplete: Boolean,
)

/**
 * Local matching used for queries the Sink API cannot evaluate on the server, such as
 * Chinese text inside percent-encoded target URLs. Mirrors the server's search fields.
 */
fun Link.matchesQuery(query: String): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) return false
    return slug.lowercase().contains(needle) ||
        decodeUrlForDisplay(url).lowercase().contains(needle) ||
        comment.orEmpty().lowercase().contains(needle) ||
        tags.any { it.lowercase().contains(needle) }
}

fun linkComparator(sortApiValue: String): Comparator<Link> = when (sortApiValue) {
    "oldest" -> compareBy<Link>({ it.createdAt ?: 0L }, { it.slug.lowercase(Locale.ROOT) })
    "az" -> compareBy<Link> { it.slug.lowercase(Locale.ROOT) }
    "za" -> compareByDescending<Link> { it.slug.lowercase(Locale.ROOT) }
    else -> compareByDescending<Link> { it.createdAt ?: 0L }.thenBy { it.slug.lowercase(Locale.ROOT) }
}

fun Link.matchesAllNormalizedTags(normalizedTags: Set<String>): Boolean {
    if (normalizedTags.isEmpty()) return true
    val linkTags = tags.map { it.trim().lowercase(Locale.ROOT) }.toSet()
    return normalizedTags.all { it in linkTags }
}

fun filterAndSortLinksByTags(
    links: List<Link>,
    selectedTags: Set<String>,
    matchMode: TagMatchMode,
    sortApiValue: String,
): List<Link> {
    val normalizedTags = selectedTags.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
    val filtered = if (normalizedTags.isEmpty()) {
        links
    } else {
        links.filter { link ->
            val linkTags = link.tags.map { it.trim().lowercase(Locale.ROOT) }.toSet()
            when (matchMode) {
                TagMatchMode.ALL -> normalizedTags.all { it in linkTags }
                TagMatchMode.ANY -> normalizedTags.any { it in linkTags }
            }
        }
    }
    return filtered.distinctBy { it.slug }.sortedWith(linkComparator(sortApiValue))
}

/**
 * Incrementally k-way merges buffered tag streams into at most [pageSize] deduplicated links,
 * preserving global sort order by pausing if an unfinished stream's buffer runs dry.
 */
fun mergeAnyTagStreams(
    streams: Map<String, TagStreamState>,
    seenSlugs: Set<String>,
    sortApiValue: String,
    pageSize: Int,
): Triple<List<Link>, Map<String, TagStreamState>, Set<String>> {
    val comparator = linkComparator(sortApiValue)
    val queues = streams.mapValues { (_, state) -> state.buffer.toMutableList() }
    val seen = seenSlugs.toMutableSet()
    val emitted = mutableListOf<Link>()

    while (emitted.size < pageSize) {
        for (queue in queues.values) {
            while (queue.isNotEmpty() && queue.first().slug in seen) {
                queue.removeAt(0)
            }
        }
        val unfinishedEmpty = queues.any { (tag, queue) ->
            queue.isEmpty() && !(streams[tag]?.complete ?: true)
        }
        if (unfinishedEmpty) break

        var bestTag: String? = null
        var bestLink: Link? = null
        for ((tag, queue) in queues) {
            val candidate = queue.firstOrNull() ?: continue
            if (bestLink == null || comparator.compare(candidate, bestLink) < 0) {
                bestLink = candidate
                bestTag = tag
            }
        }
        if (bestTag == null || bestLink == null) break
        queues[bestTag]?.removeAt(0)
        if (seen.add(bestLink.slug)) {
            emitted.add(bestLink)
        }
    }

    val nextStreams = streams.mapValues { (tag, state) ->
        val remaining = queues[tag]?.filterNot { it.slug in seen }.orEmpty()
        state.copy(buffer = remaining)
    }
    return Triple(emitted, nextStreams, seen)
}
