package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DigestDao {
    // Digest cached data
    @Query("SELECT * FROM saved_digests ORDER BY timestamp DESC")
    fun getAllDigests(): Flow<List<SavedDigestEntity>>

    @Query("SELECT * FROM saved_digests WHERE date = :date LIMIT 1")
    suspend fun getDigestForDate(date: String): SavedDigestEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDigest(digest: SavedDigestEntity)

    @Query("DELETE FROM saved_digests WHERE date = :date")
    suspend fun deleteDigestForDate(date: String)

    @Query("DELETE FROM saved_digests")
    suspend fun clearAllDigests()

    // Generated LinkedIn posts
    @Query("SELECT * FROM saved_posts ORDER BY timestamp DESC")
    fun getAllPosts(): Flow<List<SavedPostEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: SavedPostEntity)

    @Update
    suspend fun updatePost(post: SavedPostEntity)

    @Query("DELETE FROM saved_posts WHERE id = :id")
    suspend fun deletePostById(id: Int)
}
