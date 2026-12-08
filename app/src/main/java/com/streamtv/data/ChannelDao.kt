package com.streamtv.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface ChannelDao {
    /** The cached playlist in its own order (rows are written in that order), read once:
     *  observing it kept a second copy of every channel alive. */
    @Query("SELECT * FROM channels ORDER BY rowid")
    suspend fun getAll(): List<ChannelEntity>
    /** Only the live channels of the cached playlist, in its order: read first at start so the screen opens in
     *  seconds, while the films and series (most of a big playlist) are read after (owner, 8 Dec). The same tests as
     *  [kind], in SQL; the whole list read next settles any it gets wrong. */
    @Query("""SELECT * FROM channels WHERE onDemand = 0 AND url NOT LIKE 'stv-show:%' AND url NOT LIKE '%/movie/%'
        AND url NOT LIKE '%/movies/%' AND url NOT LIKE '%/series/%' AND url NOT LIKE '%.mp4%' AND url NOT LIKE '%.mkv%'
        AND url NOT LIKE '%.avi%' AND url NOT LIKE '%.mov%' AND url NOT LIKE '%.m4v%' AND url NOT LIKE '%.wmv%'
        AND url NOT LIKE '%.flv%' ORDER BY rowid""")
    suspend fun getLive(): List<ChannelEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChannelEntity>)
    @Query("DELETE FROM channels")
    suspend fun clear()
    /** Replace the cached playlist atomically, so observers never see a half-written list. */
    @Transaction
    suspend fun replaceAll(items: List<Channel>) {
        clear()
        // In slices: one entity copy of a 50 000-entry playlist at once ran small TVs out of memory.
        for (slice in items.chunked(1000)) insertAll(slice.map { ChannelEntity.from(it) })
    }
}
