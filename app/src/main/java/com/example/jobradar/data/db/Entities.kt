package com.example.jobradar.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Сама вакансия. Даты хранятся в миллисекундах, перечисления хранятся строками. */
@Entity(tableName = "vacancies")
data class VacancyEntity(
    @PrimaryKey val id: String,
    val source: String,
    val title: String,
    val company: String,
    val logoUrl: String?,
    /** Страны или город через «|». Переводятся уже на экране, потому что язык может смениться. */
    val location: String,
    val description: String,
    val salaryFrom: Int?,
    val salaryTo: Int?,
    val currency: String?,
    val level: String?,
    @ColumnInfo(defaultValue = "0") val isRemote: Boolean,
    @ColumnInfo(defaultValue = "0") val forKazakhstan: Boolean,
    val url: String,
    val publishedAt: Long?,
    val expiresAt: Long?,
)

/** Поисковый запрос: когда обновлялся и какую страницу загружать дальше. */
@Entity(tableName = "searches")
data class SearchEntity(
    @PrimaryKey val queryKey: String,
    val updatedAt: Long,
    val nextPage: Int?,
)

/** Связь «многие ко многим»: какие вакансии нашлись по какому запросу и в каком порядке. */
@Entity(
    tableName = "search_results",
    primaryKeys = ["queryKey", "vacancyId"],
    foreignKeys = [
        ForeignKey(
            entity = SearchEntity::class,
            parentColumns = ["queryKey"],
            childColumns = ["queryKey"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = VacancyEntity::class,
            parentColumns = ["id"],
            childColumns = ["vacancyId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("vacancyId")],
)
data class SearchResultEntity(
    val queryKey: String,
    val vacancyId: String,
    val position: Int,
)

/** Аккаунт. Вместо пароля хранятся соль и хеш. Почта уникальна: второй такой аккаунт не создать. */
@Entity(tableName = "accounts", indices = [Index("email", unique = true)])
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val salt: String,
    val passwordHash: String,
    val desiredJob: String,
    val createdAt: Long,
)

/** Недавний поиск. Повторный такой же поиск не создаёт новую строку, а обновляет время. */
@Entity(tableName = "search_history", primaryKeys = ["accountId", "text"])
data class SearchHistoryEntity(
    val accountId: Long,
    val text: String,
    val searchedAt: Long,
)

/**
 * Отклик с заметкой. У каждого аккаунта на одну вакансию может быть один отклик.
 * Внешний ключ без CASCADE: базе запрещено удалить вакансию, на которую есть отклик.
 */
@Entity(
    tableName = "applications",
    primaryKeys = ["accountId", "vacancyId"],
    foreignKeys = [
        ForeignKey(
            entity = VacancyEntity::class,
            parentColumns = ["id"],
            childColumns = ["vacancyId"],
        ),
    ],
    indices = [Index("vacancyId")],
)
data class ApplicationEntity(
    val accountId: Long,
    val vacancyId: String,
    val status: String,
    val note: String,
    val updatedAt: Long,
)

/** Курс валюты: сколько тенге стоит одна единица. */
@Entity(tableName = "rates")
data class RateEntity(
    @PrimaryKey val currency: String,
    val tengePerUnit: Double,
    val updatedAt: Long,
)
