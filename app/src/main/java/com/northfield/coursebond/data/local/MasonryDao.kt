package com.northfield.coursebond.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MasonryDao {
    @Query("SELECT * FROM project_walls ORDER BY updatedAtEpochMs DESC")
    fun observeWalls(): Flow<List<ProjectWallEntity>>

    @Query("SELECT * FROM project_walls WHERE id = :id LIMIT 1")
    suspend fun getWallById(id: String): ProjectWallEntity?

    @Upsert
    suspend fun upsertWall(wall: ProjectWallEntity)

    @Query("DELETE FROM project_walls WHERE id = :id")
    suspend fun deleteWall(id: String)

    @Query("SELECT * FROM custom_unit_presets ORDER BY updatedAtEpochMs DESC")
    fun observePresets(): Flow<List<CustomPresetEntity>>

    @Upsert
    suspend fun upsertPreset(preset: CustomPresetEntity)

    @Query("DELETE FROM custom_unit_presets WHERE id = :id")
    suspend fun deletePreset(id: String)

    @Query("SELECT * FROM ai_inspections ORDER BY createdAtEpochMs DESC LIMIT 30")
    fun observeInspections(): Flow<List<AiInspectionEntity>>

    @Upsert
    suspend fun upsertInspection(inspection: AiInspectionEntity)

    @Query("DELETE FROM ai_inspections WHERE id = :id")
    suspend fun deleteInspection(id: String)
}
