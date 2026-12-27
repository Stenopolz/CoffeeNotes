package database

import androidx.room.DatabaseView

/** A coffee with the names of its country and roaster, empty when they are not set. */
@DatabaseView(
    viewName = CoffeeDatabase.COFFEE_DETAILS_VIEW_NAME,
    value = "SELECT coffee.id AS id, coffee.title AS title, IFNULL(countries.name, '') AS country, " +
        "IFNULL(roasters.name, '') AS roaster, coffee.rating AS rating, coffee.photoId AS photoId FROM coffee " +
        "LEFT JOIN countries ON countries.id = coffee.countryId " +
        "LEFT JOIN roasters ON roasters.id = coffee.roasterId",
)
data class CoffeeDetailsView(
    val id: Int,
    val title: String,
    val country: String,
    val roaster: String,
    val rating: Int,
    val photoId: Int?,
)
