package com.example.jobradar.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE id = :id")
    fun observe(id: Long): Flow<AccountEntity?>

    @Query("SELECT * FROM accounts WHERE email = :email")
    suspend fun findByEmail(email: String): AccountEntity?

    /** Возвращает номер нового аккаунта. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: AccountEntity): Long

    @Query("UPDATE accounts SET name = :name, desiredJob = :desiredJob WHERE id = :id")
    suspend fun update(id: Long, name: String, desiredJob: String)

    @Query("SELECT text FROM search_history WHERE accountId = :id ORDER BY searchedAt DESC LIMIT 1")
    suspend fun lastSearch(id: Long): String?

    /** OR IGNORE: если такой отклик в аккаунте уже есть, он главнее гостевого. */
    @Query("UPDATE OR IGNORE applications SET accountId = :id WHERE accountId = 0")
    suspend fun moveGuestApplications(id: Long)

    @Query("UPDATE OR IGNORE search_history SET accountId = :id WHERE accountId = 0")
    suspend fun moveGuestHistory(id: Long)

    @Query("DELETE FROM applications WHERE accountId = :id")
    suspend fun deleteApplications(id: Long)

    @Query("DELETE FROM search_history WHERE accountId = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: Long)

    @Transaction
    suspend fun moveGuestData(id: Long) {
        moveGuestApplications(id)
        moveGuestHistory(id)
        deleteApplications(0)
        deleteHistory(0)
    }

    @Transaction
    suspend fun deleteWithData(id: Long) {
        deleteApplications(id)
        deleteHistory(id)
        delete(id)
    }
}

@Dao
interface SearchHistoryDao {
    @Query(
        "SELECT text FROM search_history WHERE accountId = :accountId " +
            "ORDER BY searchedAt DESC LIMIT :limit",
    )
    fun observeRecent(accountId: Long, limit: Int): Flow<List<String>>

    @Upsert
    suspend fun upsert(search: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE accountId = :accountId")
    suspend fun clear(accountId: Long)
}
