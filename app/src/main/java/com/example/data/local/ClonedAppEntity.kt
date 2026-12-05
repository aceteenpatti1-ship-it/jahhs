package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CloneMode {
    WORK_PROFILE,
    WEB_SANDBOX
}

@Entity(tableName = "cloned_apps")
data class ClonedAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val displayName: String,
    val cloneLabel: String,
    val mode: CloneMode,
    val webUrl: String = "",
    val profileId: String,
    val badgeColorHex: Long = 0xFF00D2FF,
    val desktopMode: Boolean = false,
    val isFrozen: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
