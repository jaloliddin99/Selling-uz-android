package uz.promo.selling.data.remote.models.getPublicProducts

data class Content(
    val createdDate: String,
    val id: Int,
    // Nullable: posts with no images (e.g. some OLX imports) send null here.
    val image: Image? = null,
    val likes: Int,
    // True when the current (authenticated) user has liked this post.
    val isLiked: Boolean? = null,
    // Nullable in practice: some posts (e.g. OLX imports) omit price/address.
    // Non-null would make the generated hashCode/equals NPE on those rows.
    val price: String? = null,
    /** Seller wants offers; [price] is then null and the label is shown instead. */
    val negotiable: Boolean = false,
    val priceUnit: String? = null,
    val addressName: String? = null,
    val addressDescription: String? = null,
    // Coordinates for the search map (nullable — older/imported posts may lack them).
    val latitude: Double? = null,
    val longitude: Double? = null,
    // True when the seller is a premium member — drives the premium badge on cards.
    val sellerIsPremium: Boolean = false,
    val title: String,
    val status: Int,
    val condition: String?=null,
    val isPrioritized: Boolean,
    val viewCount: Int = 0
)
