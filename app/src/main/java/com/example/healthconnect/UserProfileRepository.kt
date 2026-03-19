package com.example.healthconnect

import android.content.Context
import kotlinx.coroutines.flow.Flow

class UserProfileRepository(context: Context) {

    private val database = AppDatabase.getDatabase(context)
    private val userProfileDao = database.userProfileDao()

    val profileFlow: Flow<UserProfile?> = userProfileDao.getProfile()

    suspend fun getProfile(): UserProfile? {
        return userProfileDao.getProfileSync()
    }

    suspend fun saveProfile(userProfile: UserProfile) {
        userProfileDao.insertProfile(userProfile)
    }

    suspend fun updateProfile(userProfile: UserProfile) {
        userProfileDao.updateProfile(userProfile)
    }

    suspend fun deleteProfile() {
        userProfileDao.deleteProfile()
    }
}
