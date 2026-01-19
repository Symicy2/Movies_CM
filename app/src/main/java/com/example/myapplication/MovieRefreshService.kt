package com.example.myapplication

import android.app.Service
import android.content.Intent
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MovieRefreshService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val apiKey = BuildConfig.TMDB_API_KEY
        if (apiKey.isBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            runCatching {
                MovieRepository.instance.getPopular(apiKey)
            }.onSuccess { movies ->
                MovieCache.movies = movies
                sendBroadcast(Intent(ACTION_MOVIES_UPDATED))
            }.onFailure {
                sendBroadcast(Intent(ACTION_MOVIES_UPDATED).putExtra(EXTRA_ERROR, true))
            }
            stopSelf()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_MOVIES_UPDATED = "com.example.myapplication.ACTION_MOVIES_UPDATED"
        const val EXTRA_ERROR = "extra_error"
    }
}
