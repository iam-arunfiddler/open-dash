package com.opendash.browser.data

import com.opendash.browser.data.db.AppDatabase
import com.opendash.browser.data.db.BookmarkEntity
import com.opendash.browser.data.db.HistoryEntity
import com.opendash.browser.data.db.QuickLinkEntity
import com.opendash.browser.data.db.SiteOverrideEntity
import com.opendash.browser.data.db.TabEntity
import com.opendash.browser.data.db.VideoProgressEntity
import com.opendash.browser.model.DefaultQuickLinks
import com.opendash.browser.model.START_PAGE_URL
import kotlinx.coroutines.flow.Flow

class BrowserRepository(private val db: AppDatabase) {
    val quickLinks: Flow<List<QuickLinkEntity>> = db.quickLinkDao().observeAll()
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeRecent(200)
    val siteOverrides: Flow<List<SiteOverrideEntity>> = db.siteOverrideDao().observeAll()
    val videoProgress: Flow<List<VideoProgressEntity>> = db.videoProgressDao().observeAll()

    suspend fun ensureDefaultsSeeded() {
        if (db.quickLinkDao().count() == 0) {
            db.quickLinkDao().insertAll(
                DefaultQuickLinks.seeds.mapIndexed { idx, seed ->
                    QuickLinkEntity(
                        title = seed.title,
                        url = seed.url,
                        accentHex = seed.accentHex,
                        position = idx
                    )
                }
            )
        }
    }

    suspend fun addQuickLink(title: String, url: String, accentHex: String = "#38BDF8") {
        val current = db.quickLinkDao().getAll()
        db.quickLinkDao().insert(
            QuickLinkEntity(
                title = title.trim(),
                url = url.trim(),
                accentHex = accentHex,
                position = current.size
            )
        )
    }

    suspend fun updateQuickLink(item: QuickLinkEntity) {
        db.quickLinkDao().update(item)
    }

    suspend fun deleteQuickLink(item: QuickLinkEntity) {
        db.quickLinkDao().delete(item)
        reindexQuickLinks()
    }

    suspend fun moveQuickLink(fromIndex: Int, toIndex: Int) {
        val items = db.quickLinkDao().getAll().toMutableList()
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return
        val moved = items.removeAt(fromIndex)
        items.add(toIndex, moved)
        db.quickLinkDao().updateAll(items.mapIndexed { idx, item -> item.copy(position = idx) })
    }

    private suspend fun reindexQuickLinks() {
        val items = db.quickLinkDao().getAll()
        db.quickLinkDao().updateAll(items.mapIndexed { idx, item -> item.copy(position = idx) })
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        if (url == START_PAGE_URL) return false
        val existing = db.bookmarkDao().findByUrl(url)
        return if (existing != null) {
            db.bookmarkDao().delete(existing)
            false
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(title = title.ifBlank { url }, url = url)
            )
            true
        }
    }

    suspend fun deleteBookmark(bookmark: BookmarkEntity) {
        db.bookmarkDao().delete(bookmark)
    }

    suspend fun recordHistory(title: String, url: String) {
        if (url == START_PAGE_URL || !url.startsWith("http")) return
        db.historyDao().insert(
            HistoryEntity(title = title.ifBlank { url }, url = url)
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        db.historyDao().deleteById(id)
    }

    suspend fun clearHistory() {
        db.historyDao().clearAll()
    }

    suspend fun clearBookmarks() {
        db.bookmarkDao().clearAll()
    }

    suspend fun loadTabs(): List<TabEntity> = db.tabDao().getAll()

    suspend fun insertTab(tab: TabEntity): Long = db.tabDao().insert(tab)

    suspend fun updateTab(tab: TabEntity) = db.tabDao().update(tab)

    suspend fun setActiveTab(tabId: Long) {
        db.tabDao().clearActiveFlag()
        db.tabDao().markActive(tabId)
    }

    suspend fun deleteTab(tabId: Long) = db.tabDao().deleteById(tabId)

    suspend fun getSiteOverride(host: String): SiteOverrideEntity? =
        db.siteOverrideDao().getByHost(host.lowercase().removePrefix("www."))

    suspend fun upsertSiteOverride(override: SiteOverrideEntity) =
        db.siteOverrideDao().upsert(override.copy(host = override.host.lowercase().removePrefix("www.")))

    suspend fun deleteSiteOverride(host: String) =
        db.siteOverrideDao().deleteByHost(host)

    suspend fun clearSiteOverrides() = db.siteOverrideDao().clearAll()

    suspend fun getVideoProgress(uriString: String): VideoProgressEntity? =
        db.videoProgressDao().getByUri(uriString)

    suspend fun saveVideoProgress(uriString: String, title: String, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        val clamped = positionMs.coerceIn(0L, durationMs)
        // Clear progress if finished (>= 97%)
        if (clamped >= (durationMs * 0.97).toLong()) {
            db.videoProgressDao().deleteByUri(uriString)
        } else {
            db.videoProgressDao().upsert(
                VideoProgressEntity(
                    uriString = uriString,
                    title = title,
                    positionMs = clamped,
                    durationMs = durationMs
                )
            )
        }
    }
}
