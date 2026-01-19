package com.example.myapplication

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.appbar.MaterialToolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var authMessage: TextView
    private lateinit var offlineMessage: TextView
    private lateinit var loginButton: Button
    private lateinit var searchView: SearchView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var topAppBar: MaterialToolbar
    private lateinit var logoutButton: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var swipeRefresh: SwipeRefreshLayout

    private val authManager = AuthManager()
    private val favoritesStore = FavoritesStore()
    private val repository = MovieRepository.instance
    private val adapter = MovieAdapter(
        onMovieClick = { openDetails(it) },
        onFavoriteClick = { toggleFavorite(it) }
    )

    private val detailsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (authManager.isAuthenticated()) {
            loadFavorites()
        }
    }

    private val favoriteIds = mutableSetOf<Int>()
    private var currentMovies: List<Movie> = emptyList()

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var shakeDetector: ShakeDetector? = null

    private val moviesReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val error = intent.getBooleanExtra(MovieRefreshService.EXTRA_ERROR, false)
            if (error) {
                showOfflineMessage(getString(R.string.error_fetch_movies))
                setLoading(false)
                return
            }
            val cached = MovieCache.movies
            if (cached.isNotEmpty()) {
                currentMovies = cached
                adapter.submitList(currentMovies)
            }
            clearOfflineMessage()
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        authMessage = findViewById(R.id.text_auth_required)
        offlineMessage = findViewById(R.id.text_offline)
        loginButton = findViewById(R.id.button_login_again)
        searchView = findViewById(R.id.search_movies)
        bottomNav = findViewById(R.id.bottom_nav)
        topAppBar = findViewById(R.id.top_app_bar)
        logoutButton = findViewById(R.id.button_logout)
        recyclerView = findViewById(R.id.recycler_movies)
        progressBar = findViewById(R.id.progress_loading)
        swipeRefresh = findViewById(R.id.swipe_refresh)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        loginButton.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.menu_favorites) {
                startActivity(Intent(this, FavoritesActivity::class.java))
                false
            } else {
                true
            }
        }
        bottomNav.selectedItemId = R.id.menu_all

        swipeRefresh.setOnRefreshListener { refreshPopular() }

        setupSearch()
        setupSensors()
        setupTopBar()

        if (!authManager.isAuthenticated()) {
            showAuthRequired(true)
            return
        }

        showAuthRequired(false)
        loadFavorites()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            moviesReceiver,
            IntentFilter(MovieRefreshService.ACTION_MOVIES_UPDATED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (authManager.isAuthenticated()) {
            if (MovieCache.movies.isNotEmpty()) {
                currentMovies = MovieCache.movies
                adapter.submitList(currentMovies)
                setLoading(false)
            } else {
                refreshPopular()
            }
            startService(Intent(this, MovieRefreshService::class.java))
        }
    }

    override fun onStop() {
        unregisterReceiver(moviesReceiver)
        super.onStop()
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

    private fun setupSearch() {
        searchView.setOnClickListener {
            searchView.isIconified = false
            searchView.requestFocusFromTouch()
        }
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                if (query.isNullOrBlank()) {
                    refreshPopular()
                } else {
                    searchMovies(query)
                }
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean = false
        })
    }

    private fun setupTopBar() {
        setSupportActionBar(topAppBar)
        logoutButton.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun setupSensors() {
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        shakeDetector = ShakeDetector { refreshPopular() }
    }

    private fun refreshPopular() {
        if (!NetworkUtil.isOnline(this)) {
            showOfflineMessage(getString(R.string.error_offline))
            swipeRefresh.isRefreshing = false
            return
        }
        clearOfflineMessage()
        setLoading(true)
        lifecycleScope.launch {
            runCatching {
                repository.getPopular(BuildConfig.TMDB_API_KEY)
            }.onSuccess { movies ->
                currentMovies = movies
                adapter.submitList(currentMovies)
                MovieCache.movies = movies
                loadFavorites()
                setLoading(false)
            }.onFailure {
                showOfflineMessage(getString(R.string.error_fetch_movies))
                setLoading(false)
            }
            swipeRefresh.isRefreshing = false
        }
    }

    private fun searchMovies(query: String) {
        if (!NetworkUtil.isOnline(this)) {
            showOfflineMessage(getString(R.string.error_offline))
            return
        }
        clearOfflineMessage()
        setLoading(true)
        lifecycleScope.launch {
            runCatching { repository.search(BuildConfig.TMDB_API_KEY, query) }
                .onSuccess { movies ->
                    currentMovies = movies
                    adapter.submitList(currentMovies)
                    setLoading(false)
                }
                .onFailure {
                    showOfflineMessage(getString(R.string.error_fetch_movies))
                    setLoading(false)
                }
        }
    }

    private fun loadFavorites() {
        val uid = authManager.currentUserId() ?: return
        lifecycleScope.launch {
            runCatching { favoritesStore.getFavorites(uid) }
                .onSuccess { favorites ->
                    favoriteIds.clear()
                    favoriteIds.addAll(favorites.map { it.id })
                    adapter.updateFavorites(favoriteIds)
                }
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
        } else {
            favoriteIds.add(movie.id)
        }
        adapter.updateFavorites(favoriteIds)

        lifecycleScope.launch {
            if (isFavorite) {
                favoritesStore.removeFavorite(uid, movie.id)
            } else {
                val fullMovie = runCatching {
                    repository.getDetails(BuildConfig.TMDB_API_KEY, movie.id)
                }.getOrDefault(movie)
                favoritesStore.saveFavorite(uid, fullMovie)
            }
        }
    }

    private fun openDetails(movie: Movie) {
        val intent = Intent(this, MovieDetailActivity::class.java)
        intent.putExtra(MovieDetailActivity.EXTRA_MOVIE_ID, movie.id)
        detailsLauncher.launch(intent)
    }

    private fun showAuthRequired(required: Boolean) {
        val visibility = if (required) View.VISIBLE else View.GONE
        authMessage.visibility = visibility
        loginButton.visibility = visibility
        searchView.visibility = if (required) View.GONE else View.VISIBLE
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
