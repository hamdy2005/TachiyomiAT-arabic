package tachiyomi.domain.translation

/**
 * How aggressively text blocks that belong to the same speech bubble are merged.
 *
 * The values are percentages of the page size, so the merge behaves the same on a 800px scan and
 * on a 2400px one. They used to be absolute pixels (50/30/30), which broke on any page size other
 * than the one they were tuned for.
 */
enum class MergeSensitivity(
    val label: String,
    val widthPercent: Float,
    val xPercent: Float,
    val yGapPercent: Float,
) {
    TIGHT("Tight", 4f, 2.5f, 2f),
    NORMAL("Normal", 5f, 3f, 2.5f),
    LOOSE("Loose", 7f, 4.5f, 3.5f),
}
