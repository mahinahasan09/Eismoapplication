package com.example.eismoapplication.di

import android.content.Context
import androidx.room.Room
import com.example.eismoapplication.data.auth.AuthRepository
import com.example.eismoapplication.data.auth.FirebaseAuthRepository
import com.example.eismoapplication.data.local.EismoDatabase
import com.example.eismoapplication.data.remote.EismoApiFactory
import com.example.eismoapplication.data.remote.EismoApiService
import com.example.eismoapplication.data.repository.AndroidNetworkChecker
import com.example.eismoapplication.data.repository.DefaultStationRepository
import com.example.eismoapplication.data.repository.NetworkChecker
import com.example.eismoapplication.data.repository.StationRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

interface AppContainer {
    val authRepository: AuthRepository
    val stationRepository: StationRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val database: EismoDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            EismoDatabase::class.java,
            DATABASE_NAME
        ).build()
    }

    private val networkChecker: NetworkChecker by lazy {
        AndroidNetworkChecker(appContext)
    }

    override val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(
            firebaseAuth = FirebaseAuth.getInstance(),
            appScope = appScope,
            onBeforeSignOut = { database.stationDao().clearCache() }
        )
    }

    private val apiService: EismoApiService by lazy {
        val client = EismoApiFactory.createOkHttpClient(
            isUserSignedIn = { authRepository.isSignedIn() }
        )
        EismoApiFactory.createService(client)
    }

    override val stationRepository: StationRepository by lazy {
        DefaultStationRepository(
            apiService = apiService,
            stationDao = database.stationDao(),
            authRepository = authRepository,
            networkChecker = networkChecker
        )
    }

    private companion object {
        const val DATABASE_NAME = "eismo_database.db"
    }
}
