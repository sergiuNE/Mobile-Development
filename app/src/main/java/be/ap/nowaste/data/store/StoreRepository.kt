package be.ap.nowaste.data.store

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StoreRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val firestore: FirebaseFirestore = Firebase.firestore,
) {
    private val stores = firestore.collection("stores")

    // One store per merchant: the document id is the uid of the owner
    private val myStoreDocument get() = stores.document(requireNotNull(auth.currentUser).uid)

    suspend fun getMyStore(): Store? = myStoreDocument.get().await().toStore()

    /** Any store, e.g. for its address on the bag detail screen (K7). */
    suspend fun getStore(storeId: String): Store? = stores.document(storeId).get().await().toStore()

    /** Category per store id, updated in realtime. Bags do not have a category, so the filter (K6) looks it up here. */
    fun categoriesByStore(): Flow<Map<String, StoreCategory>> =
        stores.snapshots().map { snapshot ->
            snapshot.documents.associate { it.id to (StoreCategory.fromValue(it.getString("category")) ?: StoreCategory.OTHER) }
        }

    /** Also updates the name and location that were copied into the bags of this store, all in one batch. */
    suspend fun saveMyStore(
        name: String,
        category: StoreCategory,
        latitude: Double,
        longitude: Double,
        street: String,
        postcode: String,
        city: String,
    ) {
        val document = myStoreDocument
        val location = GeoPoint(latitude, longitude)
        val data = mapOf(
            "ownerId" to document.id,
            "name" to name,
            "category" to category.value,
            "location" to location,
            "address" to formatAddress(street, postcode, city),
            "city" to city,
            // Extra fields, so the merchant can edit street and postcode separately
            "street" to street,
            "postcode" to postcode,
        )
        // From the server: the cache may miss bags, and those would keep the old name and location
        val bags = firestore.collection("bags").whereEqualTo("storeId", document.id).get(Source.SERVER).await()
        firestore.runBatch { batch ->
            batch.set(document, data)
            bags.documents
                .filter { it.getString("storeName") != name || it.getGeoPoint("location") != location }
                .forEach { batch.update(it.reference, mapOf("storeName" to name, "location" to location)) }
        }.await()
    }

    private fun DocumentSnapshot.toStore(): Store? {
        if (!exists()) return null
        val location = getGeoPoint("location") ?: return null
        return Store(
            id = id,
            ownerId = getString("ownerId").orEmpty(),
            name = getString("name").orEmpty(),
            category = StoreCategory.fromValue(getString("category")) ?: StoreCategory.OTHER,
            latitude = location.latitude,
            longitude = location.longitude,
            street = getString("street").orEmpty(),
            postcode = getString("postcode").orEmpty(),
            city = getString("city").orEmpty(),
        )
    }
}
