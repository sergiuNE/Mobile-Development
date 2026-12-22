package be.ap.nowaste.ui.discover

import be.ap.nowaste.data.store.StoreCategory
import be.ap.nowaste.data.location.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Test

class BagFiltersTest {

    private fun bag(
        id: String,
        storeId: String = "bakery",
        distanceInKm: Double = 0.5,
        title: String = "Bag",
        storeName: String = "Store",
        price: Double = 3.99,
        pickupStart: Long = 0,
    ) = BagListItem(
        id = id,
        storeId = storeId,
        storeName = storeName,
        storeLocation = Coordinates(51.2172, 4.4127),
        title = title,
        price = "€3.99",
        originalValue = "€12.00",
        pickupStart = "17:00",
        pickupEnd = "18:00",
        quantityLeft = 2,
        distanceInKm = distanceInKm,
        photo = null,
        priceValue = price,
        pickupStartMillis = pickupStart,
    )

    private val categories = mapOf("bakery" to StoreCategory.BAKERY, "other" to StoreCategory.OTHER)

    @Test
    fun sliderAtTheEndMeansAnyDistance() {
        assertEquals(1, distanceFilterFromSlider(1))
        assertEquals(19, distanceFilterFromSlider(19))
        assertEquals(null, distanceFilterFromSlider(MAX_DISTANCE_KM))
        // Out of range is clamped: below the minimum is 1 km, above the maximum is any distance
        assertEquals(1, distanceFilterFromSlider(0))
        assertEquals(null, distanceFilterFromSlider(25))
    }

    @Test
    fun maxDistanceLeavesOutBagsFurtherAway() {
        val bags = listOf(bag("near", distanceInKm = 0.1), bag("3km", distanceInKm = 3.0), bag("9km", distanceInKm = 9.0))

        assertEquals(listOf("near"), bags.inFilters(categories, null, 1).map { it.id })
        assertEquals(listOf("near", "3km"), bags.inFilters(categories, null, 3).map { it.id })
        assertEquals(3, bags.inFilters(categories, null, null).size)
    }

    @Test
    fun categoryLeavesOutBagsOfOtherStores() {
        val bags = listOf(bag("bread", storeId = "bakery"), bag("rest", storeId = "other"), bag("unknown", storeId = "missing"))

        assertEquals(listOf("bread"), bags.inFilters(categories, StoreCategory.BAKERY, null).map { it.id })
    }

    private val searchBags = listOf(
        bag("croissants", title = "Croissants", storeName = "Bakkerij Jan"),
        bag("veggies", title = "Vegetable box", storeName = "Green Corner"),
        bag("sushi", title = "Sushi bag", storeName = "Tokyo Bakery Bar"),
    )

    @Test
    fun searchMatchesTitleOrStoreNameIgnoringCase() {
        assertEquals(listOf("croissants"), searchBags.inFilters(categories, null, null, "CROISS").map { it.id })
        assertEquals(listOf("veggies"), searchBags.inFilters(categories, null, null, "green").map { it.id })
        assertEquals(listOf("sushi"), searchBags.inFilters(categories, null, null, "bakery").map { it.id })
        assertEquals(emptyList<String>(), searchBags.inFilters(categories, null, null, "pizza").map { it.id })
    }

    @Test
    fun blankSearchShowsEverythingAndSpacesAroundAreIgnored() {
        assertEquals(3, searchBags.inFilters(categories, null, null, "   ").size)
        assertEquals(listOf("veggies"), searchBags.inFilters(categories, null, null, "  box ").map { it.id })
    }

    @Test
    fun searchWorksTogetherWithOtherFilters() {
        val bags = listOf(bag("near", title = "Bread", distanceInKm = 0.5), bag("far", title = "Bread", distanceInKm = 8.0))
        assertEquals(listOf("near"), bags.inFilters(categories, null, 1, "bread").map { it.id })
    }

    private val sortBags = listOf(
        bag("a", distanceInKm = 0.5, price = 6.0, pickupStart = 3_000),
        bag("b", distanceInKm = 2.0, price = 3.0, pickupStart = 1_000),
        bag("c", distanceInKm = 1.0, price = 4.5, pickupStart = 2_000),
    )

    @Test
    fun sortsByDistancePriceOrPickupTime() {
        assertEquals(listOf("a", "c", "b"), sortBags.sortedFor(BagSort.DISTANCE).map { it.id })
        assertEquals(listOf("b", "c", "a"), sortBags.sortedFor(BagSort.PRICE).map { it.id })
        assertEquals(listOf("b", "c", "a"), sortBags.sortedFor(BagSort.PICKUP_TIME).map { it.id })
    }

    @Test
    fun sameValueKeepsTheDistanceOrder() {
        val bags = listOf(bag("near", distanceInKm = 0.2, price = 4.0), bag("far", distanceInKm = 5.0, price = 4.0))
        assertEquals(listOf("near", "far"), bags.sortedFor(BagSort.PRICE).map { it.id })
    }
}
