package com.henriquesebastiao.downtify.core.data.db

import androidx.room.Room
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflinePauseMigrationTest {
    @Test
    fun existingDownloadsStayActiveAndPausingSurvivesReopeningForOneAccount() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val name = "offline-pause-migration.db"
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        createFromSchema(file, schema = 5) { old ->
            old.execSQL("INSERT INTO offline_collections VALUES ('one', 'Playlist', 'Mix', 42)")
            old.execSQL("INSERT INTO offline_collections VALUES ('two', 'Playlist', 'Mix', 43)")
            old.execSQL("INSERT INTO offline_files VALUES ('song', 'song.flac', 300, 40)")
        }
        suspend fun withDatabase(block: suspend (OfflineDao) -> Unit) {
            val db = Room.databaseBuilder(context, DowntifyDatabase::class.java, name).build()
            try {
                block(db.offline())
            } finally {
                db.close()
            }
        }
        try {
            withDatabase { offline ->
                assertEquals(listOf(false, false), offline.observeCollections().first().map { it.paused })
                offline.setPaused("one", true)
            }
            withDatabase { offline ->
                val rows = offline.observeCollections().first()
                assertEquals(listOf(true, false), rows.map { it.toModel()?.paused })
                assertEquals(42L, rows.first().addedAt)
                assertEquals("song.flac", offline.files().single().fileName)
                offline.setPaused("one", false)
                assertEquals(false, offline.observeCollections().first().first().paused)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
