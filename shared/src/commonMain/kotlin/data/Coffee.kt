package data

/** [photoId] is null for a coffee without a photo. */
data class Coffee(
    val id: Int = 0,
    val title: String,
    val origin: String,
    val roaster: String,
    val rating: Int,
    val photoId: Int? = null,
)
