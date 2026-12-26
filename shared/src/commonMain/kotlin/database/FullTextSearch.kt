package database

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.FtsOptions

// The indexes read their text from the content entity, so nothing is stored twice.
// Room generates the triggers that keep them in sync. The tokenizer ignores case and accents.

@Fts4(
    contentEntity = CoffeeEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
    tokenizerArgs = ["remove_diacritics=2"],
)
@Entity(tableName = CoffeeDatabase.COFFEE_FTS_TABLE_NAME)
data class CoffeeFtsEntity(val title: String)

@Fts4(
    contentEntity = RoasterEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
    tokenizerArgs = ["remove_diacritics=2"],
)
@Entity(tableName = CoffeeDatabase.ROASTER_FTS_TABLE_NAME)
data class RoasterFtsEntity(val name: String)

@Fts4(
    contentEntity = CountryEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
    tokenizerArgs = ["remove_diacritics=2"],
)
@Entity(tableName = CoffeeDatabase.COUNTRY_FTS_TABLE_NAME)
data class CountryFtsEntity(val name: String)

private val separators = Regex("[\\s\"*^]+")

/**
 * Splits [text] into MATCH expressions, one for each word, that find the words starting with it.
 * The quotes keep the user's text from being read as search operators. A word with punctuation
 * inside, such as "Jean-Paul", becomes a phrase. Text without letters or digits gives no words.
 */
internal fun searchWords(text: String): List<String> =
    text.split(separators)
        // The * marks a prefix only right after a letter or digit
        .map { word -> word.trim { !it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
        .map { "\"$it*\"" }
