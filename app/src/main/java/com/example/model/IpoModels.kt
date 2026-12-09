package com.example.model

enum class IpoBoard(val label: String) {
    MAINBOARD("Mainboard"),
    SME("SME")
}

enum class IpoStatus(val label: String, val sortOrder: Int) {
    OPEN("Open", 0),
    UPCOMING("Upcoming", 1),
    CLOSED("Allotment / Closed", 2),
    LISTED("Listed", 3)
}

data class IpoItem(
    val id: String,
    val name: String,
    val board: IpoBoard,
    val status: IpoStatus,
    val priceMin: Double?,
    val priceMax: Double,
    val lotSize: Int,
    val gmp: Double,
    val gmpPercent: Double,
    val estimatedListingPrice: Double,
    val subscriptionTotal: Double?,
    val issueSizeLabel: String?,
    val openDate: String?,
    val closeDate: String?,
    val allotmentDate: String?,
    val listingDate: String?,
    val gmpRangeLabel: String?,
    val confidenceLabel: String?,
    val ratingScore: Int,
    val lastUpdatedLabel: String?,
    val sourceName: String
) {
    val minLotInvestment: Double
        get() = priceMax * lotSize

    val singleLotEstimatedProfit: Double
        get() = gmp * lotSize

    val priceBandLabel: String
        get() = when {
            priceMax <= 0.0 -> "TBA"
            priceMin != null && priceMin > 0.0 && priceMin != priceMax ->
                "₹${formatCompactNumber(priceMin)}–₹${formatCompactNumber(priceMax)}"
            else -> "₹${formatCompactNumber(priceMax)}"
        }
}

data class IpoFeedSnapshot(
    val ipos: List<IpoItem>,
    val fetchedAtMillis: Long,
    val sourceName: String,
    val isFromCache: Boolean,
    val totalTrackedCount: Int = ipos.size
)

enum class IpoFilter(val label: String) {
    ALL("All IPOs"),
    OPEN("Open Now"),
    UPCOMING("Upcoming"),
    PENDING_LISTING("Allotment"),
    LISTED("Listed"),
    MAINBOARD("Mainboard"),
    SME("SME"),
    HIGH_GMP("GMP ≥ 20%")
}

enum class IpoSortOption(val label: String) {
    STATUS_THEN_GMP("Active & Top GMP"),
    GMP_PERCENT_DESC("Highest GMP %"),
    GMP_AMOUNT_DESC("Highest GMP ₹"),
    SUBSCRIPTION_DESC("Most Subscribed"),
    NAME_ASC("Name (A–Z)")
}

fun formatCompactNumber(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value)
    }
}
