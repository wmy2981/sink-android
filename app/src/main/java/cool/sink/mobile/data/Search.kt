package cool.sink.mobile.data

import cool.sink.mobile.util.decodeUrlForDisplay
import java.util.Locale

enum class TagMatchMode {
    ALL,
    ANY,
}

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
    val comparator = when (sortApiValue) {
        "oldest" -> compareBy<Link>({ it.createdAt ?: 0L }, { it.slug.lowercase(Locale.ROOT) })
        "az" -> compareBy<Link> { it.slug.lowercase(Locale.ROOT) }
        "za" -> compareByDescending<Link> { it.slug.lowercase(Locale.ROOT) }
        else -> compareByDescending<Link> { it.createdAt ?: 0L }.thenBy { it.slug.lowercase(Locale.ROOT) }
    }
    return filtered.distinctBy { it.slug }.sortedWith(comparator)
}
