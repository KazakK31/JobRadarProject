package com.example.jobradar.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        VacancyEntity::class,
        SearchEntity::class,
        SearchResultEntity::class,
        ApplicationEntity::class,
        RateEntity::class,
        AccountEntity::class,
        SearchHistoryEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class JobDatabase : RoomDatabase() {
    abstract fun vacancyDao(): VacancyDao
    abstract fun applicationDao(): ApplicationDao
    abstract fun rateDao(): RateDao
    abstract fun accountDao(): AccountDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        fun create(context: Context): JobDatabase =
            Room.databaseBuilder(context, JobDatabase::class.java, "jobradar.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}

/** Миграции меняют старую базу, не удаляя отклики и заметки пользователя. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) = MIGRATION_1_2_SQL.forEach(db::execSQL)
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) = MIGRATION_2_3_SQL.forEach(db::execSQL)
}

internal val MIGRATION_1_2_SQL = listOf(
    "ALTER TABLE vacancies ADD COLUMN logoUrl TEXT",
    "ALTER TABLE vacancies ADD COLUMN isRemote INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE vacancies ADD COLUMN forKazakhstan INTEGER NOT NULL DEFAULT 0",
    "CREATE TABLE IF NOT EXISTS rates (currency TEXT NOT NULL, tengePerUnit REAL NOT NULL, " +
        "updatedAt INTEGER NOT NULL, PRIMARY KEY(currency))",
    // Раньше суммы хранились в долларах. Пересчитываем по примерному курсу.
    "UPDATE vacancies SET salaryFrom = salaryFrom * 460, salaryTo = salaryTo * 460, " +
        "currency = 'KZT' WHERE currency = 'USD'",
)

internal val MIGRATION_2_3_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
        "name TEXT NOT NULL, email TEXT NOT NULL, salt TEXT NOT NULL, " +
        "passwordHash TEXT NOT NULL, desiredJob TEXT NOT NULL, createdAt INTEGER NOT NULL)",
    "CREATE UNIQUE INDEX IF NOT EXISTS index_accounts_email ON accounts (email)",
    "CREATE TABLE IF NOT EXISTS search_history (accountId INTEGER NOT NULL, " +
        "text TEXT NOT NULL, searchedAt INTEGER NOT NULL, PRIMARY KEY(accountId, text))",
    // SQLite не умеет менять первичный ключ, поэтому создаём новую таблицу и копируем данные.
    // Старые отклики становятся гостевыми (accountId = 0) и перейдут в первый аккаунт.
    "CREATE TABLE applications_new (accountId INTEGER NOT NULL, vacancyId TEXT NOT NULL, " +
        "status TEXT NOT NULL, note TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
        "PRIMARY KEY(accountId, vacancyId), FOREIGN KEY(vacancyId) REFERENCES vacancies(id) " +
        "ON UPDATE NO ACTION ON DELETE NO ACTION)",
    "INSERT INTO applications_new SELECT 0, vacancyId, status, note, updatedAt FROM applications",
    "DROP TABLE applications",
    "ALTER TABLE applications_new RENAME TO applications",
    "CREATE INDEX IF NOT EXISTS index_applications_vacancyId ON applications (vacancyId)",
)
