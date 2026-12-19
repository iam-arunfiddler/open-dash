package com.opendash.browser.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickLinkDao {
    @Query("SELECT * FROM quick_links ORDER BY position ASC, id ASC")
    fun observeAll(): Flow<List<QuickLinkEntity>>

    @Query("SELECT * FROM quick_links ORDER BY position ASC, id ASC")
    suspend fun getAll(): List<QuickLinkEntity>

    @Query("SELECT COUNT(*) FROM quick_links")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<QuickLinkEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: QuickLinkEntity): Long

    @Update
    suspend fun update(item: QuickLinkEntity)

    @Update
    suspend fun updateAll(items: List<QuickLinkEntity>)

    @Delete
    suspend fun delete(item: QuickLinkEntity)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM bookmarks")
    suspend fun clearAll()
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY visitedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<HistoryEntity>>

    @Insert
    suspend fun insert(entry: HistoryEntity)

    @Query("DELETE FROM history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history")
    suspend fun clearAll()
}

@Dao
interface TabDao {
    @Query("SELECT * FROM tabs ORDER BY position ASC, id ASC")
    suspend fun getAll(): List<TabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tab: TabEntity): Long

    @Update
    suspend fun update(tab: TabEntity)

    @Query("UPDATE tabs SET isActive = 0")
    suspend fun clearActiveFlag()

    @Query("UPDATE tabs SET isActive = 1 WHERE id = :tabId")
    suspend fun markActive(tabId: Long)

    @Query("DELETE FROM tabs WHERE id = :tabId")
    suspend fun deleteById(tabId: Long)

    @Query("DELETE FROM tabs")
    suspend fun clearAll()
}

@Dao
interface SiteOverrideDao {
    @Query("SELECT * FROM site_overrides ORDER BY host ASC")
    fun observeAll(): Flow<List<SiteOverrideEntity>>

    @Query("SELECT * FROM site_overrides WHERE host = :host LIMIT 1")
    suspend fun getByHost(host: String): SiteOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: SiteOverrideEntity)

    @Query("DELETE FROM site_overrides WHERE host = :host")
    suspend fun deleteByHost(host: String)

    @Query("DELETE FROM site_overrides")
    suspend fun clearAll()
}

@Dao
interface VideoProgressDao {
    @Query("SELECT * FROM video_progress")
    fun observeAll(): Flow<List<VideoProgressEntity>>

    @Query("SELECT * FROM video_progress WHERE uriString = :uriString LIMIT 1")
    suspend fun getByUri(uriString: String): VideoProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VideoProgressEntity)

    @Query("DELETE FROM video_progress WHERE uriString = :uriString")
    suspend fun deleteByUri(uriString: String)
}
