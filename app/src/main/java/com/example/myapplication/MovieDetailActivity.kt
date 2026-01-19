package com.example.myapplication

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.palette.graphics.Palette
import coil.load
import androidx.core.graphics.drawable.toBitmap
import androidx.core.content.ContextCompat
import android.graphics.drawable.GradientDrawable
import android.widget.LinearLayout
import kotlinx.coroutines.launch

class MovieDetailActivity : AppCompatActivity() {

    private lateinit var poster: ImageView
    private lateinit var title: TextView
    private lateinit var overview: TextView
    private lateinit var releaseDate: TextView
    private lateinit var rating: TextView
    private lateinit var favoriteButton: ImageButton
    private lateinit var progressBar: ProgressBar
    private lateinit var offlineMessage: TextView
    private lateinit var overviewContainer: LinearLayout

    private val repository = MovieRepository.instance
    private val favoritesStore = FavoritesStore()
    private val authManager = AuthManager()

    private var movieId: Int = -1
    private var currentMovie: Movie? = null
    private var favoriteChanged = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_movie_detail)

        poster = findViewById(R.id.detail_poster)
        title = findViewById(R.id.detail_title)
        overview = findViewById(R.id.detail_overview)
        releaseDate = findViewById(R.id.detail_release)
        rating = findViewById(R.id.detail_rating)
        favoriteButton = findViewById(R.id.button_favorite_detail)
        progressBar = findViewById(R.id.progress_detail)
        offlineMessage = findViewById(R.id.text_offline_detail)
        overviewContainer = findViewById(R.id.detail_overview_container)

        movieId = intent.getIntExtra(EXTRA_MOVIE_ID, -1)
        if (movieId == -1) {
            finish()
            return
        }

        favoriteButton.setOnClickListener { toggleFavorite() }
        loadDetails()
    }

    override fun onPause() {
        if (favoriteChanged) {
            setResult(RESULT_OK)
        }
        super.onPause()
    }

    private fun loadDetails() {
        if (!NetworkUtil.isOnline(this)) {
            showOfflineMessage(getString(R.string.error_offline))
            return
        }
        setLoading(true)
        lifecycleScope.launch {
            runCatching { repository.getDetails(BuildConfig.TMDB_API_KEY, movieId) }
                .onSuccess { movie ->
                    currentMovie = movie
                    bindMovie(movie)
                    clearOfflineMessage()
                    setLoading(false)
                    updateFavoriteState()
                }
                .onFailure {
                    showOfflineMessage(getString(R.string.error_fetch_movies))
                    setLoading(false)
                }
        }
    }

    private fun bindMovie(movie: Movie) {
        poster.load(movie.posterUrl()) {
            listener(onSuccess = { _, result ->
                val bitmap = result.drawable.toBitmap()
                Palette.from(bitmap).generate { palette ->
                    val fallback = ContextCompat.getColor(this@MovieDetailActivity, android.R.color.darker_gray)
                    val dominant = palette?.getDominantColor(fallback) ?: fallback
                    val endColor = ContextCompat.getColor(this@MovieDetailActivity, android.R.color.background_light)
                    val gradient = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(dominant, endColor)
                    )
                    overviewContainer.background = gradient
                }
            })
        }
        title.text = movie.title
        overview.text = movie.overview
        releaseDate.text = getString(R.string.label_release_date, movie.release_date ?: "-")
        rating.text = getString(R.string.label_rating, movie.vote_average ?: 0.0)
    }

    private fun updateFavoriteState() {
        val uid = authManager.currentUserId() ?: return
        lifecycleScope.launch {
            val isFavorite = favoritesStore.isFavorite(uid, movieId)
            val icon = if (isFavorite) {
                android.R.drawable.btn_star_big_on
            } else {
                android.R.drawable.btn_star_big_off
            }
            favoriteButton.setImageResource(icon)
        }
    }

    private fun toggleFavorite() {
        val uid = authManager.currentUserId()
        val movie = currentMovie
        if (uid == null || movie == null) {
            showOfflineMessage(getString(R.string.error_auth_required))
            return
        }
        lifecycleScope.launch {
            val isFavorite = favoritesStore.isFavorite(uid, movieId)
            if (isFavorite) {
                favoritesStore.removeFavorite(uid, movieId)
            } else {
                favoritesStore.saveFavorite(uid, movie)
            }
            favoriteChanged = true
            updateFavoriteState()
        }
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

    companion object {
        const val EXTRA_MOVIE_ID = "extra_movie_id"
    }
}
