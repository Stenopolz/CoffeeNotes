package database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import data.Coffee
import data.Recipe
import domain.CoffeeRepository
import domain.CoffeeRepositoryImpl
import kotlinx.coroutines.test.runTest
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.files.SystemTemporaryDirectory
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CoffeeDatabaseTest {
    private val path = Path(SystemTemporaryDirectory, "coffee_test_${Random.nextLong()}.db").toString()

    @AfterTest
    fun tearDown() {
        listOf("", "-wal", "-shm", ".lck").forEach { SystemFileSystem.delete(Path(path + it), mustExist = false) }
    }

    @Test
    fun migrationKeepsCoffeesAndRecipes() = runTest {
        createVersion1 {
            insertCoffee(id = 3, title = "First", origin = "Kenya", roaster = "Drop")
            insertCoffee(id = 7, title = "Second", origin = "", roaster = " ")
            execSQL("INSERT INTO recipes VALUES (1, 3, 90, 120, 10, '200', '15', 'Good', 8)")
        }
        withRepository {
            assertEquals(
                listOf(
                    Coffee(id = 3, title = "First", origin = "Kenya", roaster = "Drop", rating = 5),
                    Coffee(id = 7, title = "Second", origin = "", roaster = "", rating = 5),
                ),
                getCoffeeList(),
            )
            assertEquals(
                listOf(Recipe(1, 3, 90, 120, 10, "200", "15", "Good", 8)),
                getRecipes(3),
            )
            // The ids of deleted coffees are still not reused
            addCoffee(coffee("Third"))
            assertEquals(listOf(3, 7, 8), getCoffeeList().map { it.id })
        }
    }

    @Test
    fun migrationStoresEachNameOnceWithTheMostUsedSpelling() = runTest {
        createVersion1 {
            insertCoffee(id = 1, title = "A", origin = "ethiopia", roaster = "КАВА")
            insertCoffee(id = 2, title = "B", origin = "Ethiopia", roaster = "Кава")
            insertCoffee(id = 3, title = "C", origin = "Ethiopia", roaster = "Кава")
            insertCoffee(id = 4, title = "D", origin = " Ethiopia ", roaster = "Coffee's \"Lab\"")
        }
        withRepository {
            assertEquals(List(4) { "Ethiopia" }, getCoffeeList().map { it.origin })
            assertEquals(listOf("Кава", "Кава", "Кава", "Coffee's \"Lab\""), getCoffeeList().map { it.roaster })
        }
        assertEquals(listOf("Ethiopia"), storedNames("countries"))
        assertEquals(listOf("Coffee's \"Lab\"", "Кава"), storedNames("roasters"))
    }

    @Test
    fun sameNamesAreStoredOnce() = runTest {
        withRepository {
            addCoffee(coffee("A", origin = "Kenya", roaster = "Drop"))
            addCoffee(coffee("B", origin = "kenya", roaster = " drop "))
            addCoffee(coffee("C"))
            assertEquals(listOf("Kenya", "Kenya", ""), getCoffeeList().map { it.origin })
            assertEquals(listOf("Drop", "Drop", ""), getCoffeeList().map { it.roaster })
        }
        assertEquals(listOf("Kenya"), storedNames("countries"))
        assertEquals(listOf("Drop"), storedNames("roasters"))
    }

    @Test
    fun editingTheCaseOfANameCorrectsItEverywhere() = runTest {
        withRepository {
            addCoffee(coffee("A", roaster = "drop"))
            addCoffee(coffee("B", roaster = "drop"))
            updateCoffee(getCoffeeList().first().copy(roaster = "Drop"))
            assertEquals(listOf("Drop", "Drop"), getCoffeeList().map { it.roaster })
        }
    }

    @Test
    fun changingARoasterAffectsOnlyTheEditedCoffee() = runTest {
        withRepository {
            addCoffee(coffee("A", roaster = "Drop"))
            addCoffee(coffee("B", roaster = "Drop"))
            updateCoffee(getCoffeeList().first().copy(roaster = "Koppi"))
            assertEquals(listOf("Koppi", "Drop"), getCoffeeList().map { it.roaster })
        }
    }

    @Test
    fun unusedNamesAreDeleted() = runTest {
        withRepository {
            addCoffee(coffee("A", origin = "Kenya", roaster = "Drpo"))
            addCoffee(coffee("B", origin = "Brazil", roaster = "Koppi"))
            updateCoffee(getCoffeeList().first().copy(roaster = "Drop"))
            assertEquals(listOf("Drop"), suggestRoasters("dr"))
            assertEquals(listOf("Koppi"), suggestRoasters("ko"))
            removeCoffee(getCoffeeList().last())
            assertEquals(emptyList(), suggestRoasters("ko"))
            assertNull(getCoffee(2))
        }
        assertEquals(listOf("Kenya"), storedNames("countries"))
        assertEquals(listOf("Drop"), storedNames("roasters"))
    }

    @Test
    fun suggestionsMatchTheStartOfWordsIgnoringCaseAndAccents() = runTest {
        withRepository {
            listOf("Кава", "Café Lomi", "Koppi").forEach { addCoffee(coffee("A", roaster = it)) }
            assertEquals(listOf("Кава"), suggestRoasters("кав"))
            assertEquals(listOf("Café Lomi"), suggestRoasters(" cafe"))
            assertEquals(listOf("Café Lomi"), suggestRoasters("lom ca"))
            listOf("", "  ", "&", "ppi", "xyz").forEach { assertEquals(emptyList(), suggestRoasters(it), it) }
        }
    }

    @Test
    fun suggestionsStartingWithTheTextComeFirstThenTheMostUsed() = runTest {
        withRepository {
            listOf("Drop Coffee", "Drop Coffee", "Drop Coffee", "Coffee Lab", "Coffee Collective", "Coffee Collective", "")
                .forEach { addCoffee(coffee("A", roaster = it)) }
            assertEquals(listOf("Coffee Collective", "Coffee Lab", "Drop Coffee"), suggestRoasters("coffee"))
        }
    }

    @Test
    fun countriesAreSuggestedFromSavedCoffees() = runTest {
        withRepository {
            listOf("Costa Rica", "Colombia", "Colombia", "Kenya").forEach { addCoffee(coffee("A", origin = it, roaster = "Corvus")) }
            assertEquals(listOf("Colombia", "Costa Rica"), suggestCountries("co"))
            assertEquals(listOf("Costa Rica"), suggestCountries("ri"))
            removeCoffee(getCoffeeList().first())
            assertEquals(emptyList(), suggestCountries("ri"))
        }
    }

    @Test
    fun suggestionsAreLimitedAfterSorting() = runTest {
        withRepository {
            (1..6).forEach { addCoffee(coffee("A", roaster = "$it Bar")) }
            addCoffee(coffee("A", roaster = "Bar"))
            assertEquals(listOf("Bar", "1 Bar", "2 Bar", "3 Bar", "4 Bar"), suggestRoasters("ba"))
        }
    }

    @Test
    fun onlySuggestionIsHiddenOnceTypedExactly() = runTest {
        withRepository {
            addCoffee(coffee("A", roaster = "Drop"))
            assertEquals(emptyList(), suggestRoasters("Drop"))
            assertEquals(listOf("Drop"), suggestRoasters("drop"))
            addCoffee(coffee("B", roaster = "Drop Coffee"))
            assertEquals(listOf("Drop", "Drop Coffee"), suggestRoasters("Drop"))
        }
    }

    @Test
    fun searchLooksAtTitleCountryAndRoaster() = runTest {
        withRepository {
            addCoffee(coffee("Morning", origin = "Kenya", roaster = "Drop"))
            addCoffee(coffee("Evening", origin = "Brazil", roaster = "Koppi"))
            addCoffee(coffee("Plain"))
            assertEquals(listOf("Morning"), searchCoffee("morn").map { it.title })
            assertEquals(listOf("Evening"), searchCoffee("braz").map { it.title })
            assertEquals(listOf("Evening"), searchCoffee("kop").map { it.title })
            assertEquals(emptyList(), searchCoffee("tea"))
        }
    }

    @Test
    fun searchFindsAllWordsInAnyFieldAndOrder() = runTest {
        withRepository {
            addCoffee(coffee("Red Honey", origin = "Costa Rica", roaster = "Drop Coffee"))
            addCoffee(coffee("Red Cherry", origin = "Kenya", roaster = "Drop Coffee"))
            assertEquals(listOf("Red Honey", "Red Cherry"), searchCoffee("drop red").map { it.title })
            assertEquals(listOf("Red Honey"), searchCoffee(" ric  dro hon ").map { it.title })
            assertEquals(emptyList(), searchCoffee("honey kenya"))
        }
    }

    @Test
    fun searchIgnoresCaseAndAccents() = runTest {
        withRepository {
            addCoffee(coffee("Café Tím", roaster = "Кава"))
            assertEquals(1, searchCoffee("cafe").size)
            assertEquals(1, searchCoffee("CAFÉ").size)
            assertEquals(1, searchCoffee("cafe\u0301").size)
            assertEquals(1, searchCoffee("кАВ").size)
        }
    }

    @Test
    fun searchTreatsOperatorsAndPunctuationAsText() = runTest {
        withRepository {
            addCoffee(coffee("Jean-Paul's No. 5", roaster = "Beans & Co."))
            addCoffee(coffee("Paul Jean"))
            assertEquals(listOf(1), searchCoffee("jean-pau").map { it.id })
            assertEquals(listOf(1), searchCoffee("beans & co.").map { it.id })
            assertEquals(listOf(1), searchCoffee("(no.").map { it.id })
            assertEquals(listOf(1, 2), searchCoffee("\"paul\"").map { it.id })
            listOf("NOT paul", "paul OR xyz", "title:paul", "NEAR/2").forEach { query ->
                assertEquals(emptyList(), searchCoffee(query), query)
            }
            listOf("\"", "*", "-", "&", "^", "()", "'").forEach { query ->
                assertEquals(emptyList(), searchCoffee(query), query)
            }
        }
    }

    @Test
    fun searchFollowsChanges() = runTest {
        withRepository {
            addCoffee(coffee("A", origin = "Kenya", roaster = "drop"))
            addCoffee(coffee("B", origin = "Kenya", roaster = "drop"))
            updateCoffee(getCoffeeList().first().copy(title = "Aroma", origin = "Peru", roaster = "Dröp"))
            assertEquals(listOf(1), searchCoffee("aroma peru").map { it.id })
            assertEquals(listOf(2), searchCoffee("kenya").map { it.id })
            removeCoffee(getCoffeeList().last())
            assertEquals(emptyList(), searchCoffee("kenya"))
            addCoffee(coffee("C", origin = "Kenya"))
            assertEquals(listOf("C"), searchCoffee("kenya").map { it.title })
        }
    }

    @Test
    fun existingCoffeesAreSearchableAfterMigration() = runTest {
        createVersion1 {
            insertCoffee(id = 3, title = "Morning", origin = "Kenya", roaster = "Кава")
            insertCoffee(id = 7, title = "Evening", origin = "Kenya", roaster = "Drop")
        }
        withRepository {
            assertEquals(listOf(3), searchCoffee("morn кава").map { it.id })
            assertEquals(listOf(3, 7), searchCoffee("kenya").map { it.id })
            // The indexes follow changes in a migrated database too
            updateCoffee(getCoffeeList().last().copy(origin = "Peru"))
            assertEquals(listOf(7), searchCoffee("peru drop").map { it.id })
            assertEquals(listOf(3), searchCoffee("kenya").map { it.id })
        }
    }

    @Test
    fun photosAreStoredReplacedAndDeletedWithTheirCoffee() = runTest {
        val first = byteArrayOf(1, 2)
        val second = byteArrayOf(3)
        withRepository {
            addCoffee(coffee("A"), first)
            addCoffee(coffee("B"))
            val (a, b) = getCoffeeList()
            assertContentEquals(first, getPhotoJpeg(assertNotNull(a.photoId)))
            assertNull(b.photoId)

            updateCoffee(a.copy(title = "Edited"))
            assertEquals(a.photoId, getCoffee(a.id)?.photoId)

            updateCoffee(a, second)
            val newPhotoId = assertNotNull(getCoffee(a.id)?.photoId)
            assertNotEquals(a.photoId, newPhotoId)
            assertContentEquals(second, getPhotoJpeg(newPhotoId))
            assertNull(getPhotoJpeg(a.photoId))

            updateCoffee(b, first)
            assertContentEquals(first, getPhotoJpeg(assertNotNull(getCoffee(b.id)?.photoId)))
            removeCoffee(a)
            assertNull(getPhotoJpeg(newPhotoId))
        }
    }

    @Test
    fun removedPhotoIsDeletedAndTheCoffeeIsKept() = runTest {
        withRepository {
            addCoffee(coffee("A"), byteArrayOf(1))
            addCoffee(coffee("B"), byteArrayOf(2))
            val (a, b) = getCoffeeList()
            updateCoffee(a.copy(photoId = null))
            assertEquals(listOf(a.copy(photoId = null), b), getCoffeeList())
            assertNull(getPhotoJpeg(assertNotNull(a.photoId)))
            assertContentEquals(byteArrayOf(2), getPhotoJpeg(assertNotNull(b.photoId)))
        }
    }

    @Test
    fun migratedCoffeesCanGetAPhoto() = runTest {
        createVersion1 { insertCoffee(id = 3, title = "First", origin = "Kenya", roaster = "Drop") }
        withRepository {
            val coffee = getCoffeeList().single()
            assertNull(coffee.photoId)
            updateCoffee(coffee, byteArrayOf(1))
            assertContentEquals(byteArrayOf(1), getPhotoJpeg(assertNotNull(getCoffee(3)?.photoId)))
            assertEquals(listOf(3), searchCoffee("kenya first").map { it.id })
        }
    }

    private fun coffee(title: String, origin: String = "", roaster: String = "") =
        Coffee(title = title, origin = origin, roaster = roaster, rating = 5)

    private suspend fun withRepository(block: suspend CoffeeRepository.() -> Unit) {
        val repository = CoffeeRepositoryImpl { CoffeeDatabase.getCoffeeDatabase(testDatabaseBuilder(path)) }
        try {
            repository.block()
        } finally {
            repository.close()
        }
    }

    private fun storedNames(table: String): List<String> = BundledSQLiteDriver().open(path).use { connection ->
        connection.prepare("SELECT name FROM $table ORDER BY name").use { statement ->
            buildList { while (statement.step()) add(statement.getText(0)) }
        }
    }

    /** Creates the tables of schemas/1.json. */
    private fun createVersion1(fill: SQLiteConnection.() -> Unit) = BundledSQLiteDriver().open(path).use { connection ->
        connection.execSQL("CREATE TABLE `coffee` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `origin` TEXT NOT NULL, `roaster` TEXT NOT NULL, `rating` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE `recipes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `coffeeId` INTEGER NOT NULL, `temperature` INTEGER NOT NULL, `totalTimeSeconds` INTEGER NOT NULL, `grindSize` INTEGER NOT NULL, `waterAmountGrams` TEXT NOT NULL, `weightGrams` TEXT NOT NULL, `notes` TEXT NOT NULL, `rating` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT INTO room_master_table VALUES (42, '65b717466b2e0ecae4c5c757a8b13fd4')")
        connection.execSQL("PRAGMA user_version = 1")
        connection.fill()
    }

    private fun SQLiteConnection.insertCoffee(id: Int, title: String, origin: String, roaster: String) =
        prepare("INSERT INTO coffee VALUES (?, ?, ?, ?, 5)").use { statement ->
            statement.bindInt(1, id)
            statement.bindText(2, title)
            statement.bindText(3, origin)
            statement.bindText(4, roaster)
            statement.step()
        }
}
