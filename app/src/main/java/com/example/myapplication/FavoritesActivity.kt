package com.example.myapplication

import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class FavoritesActivity : AppCompatActivity() {

    private lateinit var authMessage: TextView
    private lateinit var offlineMessage: TextView
    private lateinit var loginButton: Button
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var topAppBar: MaterialToolbar
    private lateinit var logoutButton: TextView

    private val authManager = AuthManager()
    private val favoritesStore = FavoritesStore()
    private val adapter = MovieAdapter(
        onMovieClick = { openDetails(it) },
        onFavoriteClick = { toggleFavorite(it) }
    )

    private val favoriteIds = mutableSetOf<Int>()
    private var currentFavorites: List<Movie> = emptyList()

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var shakeDetector: ShakeDetector? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorites)

        authMessage = findViewById(R.id.text_auth_required)
        offlineMessage = findViewById(R.id.text_offline)
        loginButton = findViewById(R.id.button_login_again)
        recyclerView = findViewById(R.id.recycler_movies)
        progressBar = findViewById(R.id.progress_loading)
        swipeRefresh = findViewById(R.id.swipe_refresh)
        bottomNav = findViewById(R.id.bottom_nav)
        topAppBar = findViewById(R.id.top_app_bar)
        logoutButton = findViewById(R.id.button_logout)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loginButton.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.menu_all) {
                startActivity(Intent(this, MainActivity::class.java))
                false
            } else {
                true
            }
        }
        bottomNav.selectedItemId = R.id.menu_favorites

        swipeRefresh.setOnRefreshListener { loadFavorites() }

        setupSensors()
        setupTopBar()

        if (!authManager.isAuthenticated()) {
            showAuthRequired(true)
            return
        }

        showAuthRequired(false)
        loadFavorites()
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let { sensorManager.registerListener(shakeDetector, it, SensorManager.SENSOR_DELAY_NORMAL) }
        if (authManager.isAuthenticated()) {
            loadFavorites()
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(shakeDetector)
        super.onPause()
    }

    private fun setupSensors() {
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        shakeDetector = ShakeDetector { loadFavorites() }
    }

    private fun setupTopBar() {
        setSupportActionBar(topAppBar)
        logoutButton.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun loadFavorites() {
        val uid = authManager.currentUserId()
        if (uid == null) {
            showOfflineMessage(getString(R.string.error_auth_required))
            swipeRefresh.isRefreshing = false
            return
        }
        setLoading(true)
        lifecycleScope.launch {
            runCatching { favoritesStore.getFavorites(uid) }
                .onSuccess { favorites ->
                    currentFavorites = favorites
                    favoriteIds.clear()
                    favoriteIds.addAll(favorites.map { it.id })
                    adapter.submitList(currentFavorites)
                    adapter.updateFavorites(favoriteIds)
                    clearOfflineMessage()
                    setLoading(false)
                }
                .onFailure {
                    showOfflineMessage(getString(R.string.error_fetch_movies))
                    setLoading(false)
                }
            swipeRefresh.isRefreshing = false
        }
    }

    private fun toggleFavorite(movie: Movie) {
        val uid = authManager.currentUserId()
        if (uid == null) {
            showOfflineMessage(getString(R.string.error_auth_required))
            return
        }
        val isFavorite = favoriteIds.contains(movie.id)
        if (isFavorite) {
            favoriteIds.remove(movie.id)
            currentFavorites = currentFavorites.filter { it.id != movie.id }
        } else {
            favoriteIds.add(movie.id)
            currentFavorites = currentFavorites + movie
        }
        adapter.submitList(currentFavorites)
        adapter.updateFavorites(favoriteIds)

        lifecycleScope.launch {
            if (isFavorite) {
                favoritesStore.removeFavorite(uid, movie.id)
            } else {
                favoritesStore.saveFavorite(uid, movie)
            }
        }
    }

    private fun openDetails(movie: Movie) {
        val intent = Intent(this, MovieDetailActivity::class.java)
        intent.putExtra(MovieDetailActivity.EXTRA_MOVIE_ID, movie.id)
        startActivity(intent)
    }

    private fun showAuthRequired(required: Boolean) {
        val visibility = if (required) View.VISIBLE else View.GONE
        authMessage.visibility = visibility
        loginButton.visibility = visibility
        bottomNav.visibility = if (required) View.GONE else View.VISIBLE
        recyclerView.visibility = if (required) View.GONE else View.VISIBLE
    }

    private fun showOfflineMessage(message: String) {
        offlineMessage.text = message
        offlineMessage.visibility = View.VISIBLE
    }

    private fun clearOfflineMessage() {
        offlineMessage.visibility = View.GONE
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }
}
