package database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * Moves the roasters and countries out of the coffee table into their own tables.
 * Names that differ only in case or surrounding spaces become one, with the most used spelling.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        // The SQL has to match the schema that Room exports to schemas/2.json
        connection.execSQL("CREATE TABLE IF NOT EXISTS `roasters` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_roasters_name` ON `roasters` (`name`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `countries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL)")
        connection.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_countries_name` ON `countries` (`name`)")

        connection.execSQL("ALTER TABLE `coffee` ADD COLUMN `countryId` INTEGER REFERENCES `countries`(`id`)")
        connection.execSQL("ALTER TABLE `coffee` ADD COLUMN `roasterId` INTEGER REFERENCES `roasters`(`id`)")
        connection.moveNames(fromColumn = "origin", toTable = "countries", idColumn = "countryId")
        connection.moveNames(fromColumn = "roaster", toTable = "roasters", idColumn = "roasterId")
        connection.execSQL("ALTER TABLE `coffee` DROP COLUMN `origin`")
        connection.execSQL("ALTER TABLE `coffee` DROP COLUMN `roaster`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_coffee_countryId` ON `coffee` (`countryId`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_coffee_roasterId` ON `coffee` (`roasterId`)")

        connection.execSQL(
            "CREATE VIEW `coffee_details` AS SELECT coffee.id AS id, coffee.title AS title, IFNULL(countries.name, '') AS country, " +
                "IFNULL(roasters.name, '') AS roaster, coffee.rating AS rating FROM coffee " +
                "LEFT JOIN countries ON countries.id = coffee.countryId " +
                "LEFT JOIN roasters ON roasters.id = coffee.roasterId"
        )
    }

    private fun SQLiteConnection.moveNames(fromColumn: String, toTable: String, idColumn: String) {
        val spellings = prepare(
            "SELECT `$fromColumn` FROM `coffee` GROUP BY `$fromColumn` ORDER BY COUNT(*) DESC, `$fromColumn`"
        ).use { statement ->
            buildList { while (statement.step()) add(statement.getText(0)) }
        }

        val names = mutableListOf<NameRow>()
        for (spelling in spellings) {
            val name = spelling.trim()
            if (name.isEmpty()) continue

            val id = names.findByName(name)?.id ?: (names.size + 1).also { newId ->
                names += NameRow(newId, name)
                prepare("INSERT INTO `$toTable` (`id`, `name`) VALUES (?, ?)").use { statement ->
                    statement.bindInt(1, newId)
                    statement.bindText(2, name)
                    statement.step()
                }
            }
            prepare("UPDATE `coffee` SET `$idColumn` = ? WHERE `$fromColumn` = ?").use { statement ->
                statement.bindInt(1, id)
                statement.bindText(2, spelling)
                statement.step()
            }
        }
    }
}

/** Adds the full text search indexes and fills them from the existing rows. */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        // The SQL has to match the schema that Room exports to schemas/3.json.
        // Room itself creates the triggers that keep the indexes in sync, after the migration.
        connection.createIndex(name = "coffee_fts", column = "title", contentTable = "coffee")
        connection.createIndex(name = "roasters_fts", column = "name", contentTable = "roasters")
        connection.createIndex(name = "countries_fts", column = "name", contentTable = "countries")
    }

    private fun SQLiteConnection.createIndex(name: String, column: String, contentTable: String) {
        execSQL(
            "CREATE VIRTUAL TABLE IF NOT EXISTS `$name` USING FTS4(`$column` TEXT NOT NULL, " +
                "tokenize=unicode61 `remove_diacritics=2`, content=`$contentTable`)"
        )
        execSQL("INSERT INTO `$name`(`$name`) VALUES ('rebuild')")
    }
}

/** Adds the table with the coffee photos. */
internal val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        // The SQL has to match the schema that Room exports to schemas/4.json
        connection.execSQL("CREATE TABLE IF NOT EXISTS `photos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `jpeg` BLOB NOT NULL)")
        connection.execSQL("ALTER TABLE `coffee` ADD COLUMN `photoId` INTEGER REFERENCES `photos`(`id`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_coffee_photoId` ON `coffee` (`photoId`)")

        connection.execSQL("DROP VIEW `coffee_details`")
        connection.execSQL(
            "CREATE VIEW `coffee_details` AS SELECT coffee.id AS id, coffee.title AS title, IFNULL(countries.name, '') AS country, " +
                "IFNULL(roasters.name, '') AS roaster, coffee.rating AS rating, coffee.photoId AS photoId FROM coffee " +
                "LEFT JOIN countries ON countries.id = coffee.countryId " +
                "LEFT JOIN roasters ON roasters.id = coffee.roasterId"
        )
    }
}
