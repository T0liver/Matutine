package hu.toliver.matutine.edition

/**
 * Returns the trimmed, non-blank entries of [topics] that match [headline] or [text],
 * using the generator's [topicFit] rule so previews agree with generated editions.
 */
fun topicMatches(headline: String, text: String, topics: List<String>): List<String> {
    val item = FeedItem(sourceName = "", headline = headline, deck = text, sourceUrl = "")
    return topics
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .filter { topic -> topicFit(item, listOf(topic)) > 0 }
}
