package com.example.healthconnect

import android.content.Context
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController

class HealthConnectManager(private val context: Context) {

    private val healthConnectClient by lazy {
        HealthConnectClient.getOrCreate(context)
    }

    suspend fun hasAllPermissions(permissions: Set<String>): Boolean {
        return healthConnectClient.permissionController
            .getGrantedPermissions()
            .containsAll(permissions)
    }

    fun requestPermissionsActivityContract():
            ActivityResultContract<Set<String>, Set<String>> {

        return PermissionController
            .createRequestPermissionResultContract()
    }

    fun getClient(): HealthConnectClient {
        return healthConnectClient
    }
}