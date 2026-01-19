package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load

class MovieAdapter(
    private val onMovieClick: (Movie) -> Unit,
    private val onFavoriteClick: (Movie) -> Unit
) : RecyclerView.Adapter<MovieAdapter.MovieViewHolder>() {

    private val items = mutableListOf<Movie>()
    private val favoriteIds = mutableSetOf<Int>()

    fun submitList(movies: List<Movie>) {
        items.clear()
        items.addAll(movies)
        notifyDataSetChanged()
    }

    fun updateFavorites(ids: Set<Int>) {
        favoriteIds.clear()
        favoriteIds.addAll(ids)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MovieViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_movie, parent, false)
        return MovieViewHolder(view)
    }

    override fun onBindViewHolder(holder: MovieViewHolder, position: Int) {
        val movie = items[position]
        holder.bind(movie, favoriteIds.contains(movie.id), onMovieClick, onFavoriteClick)
    }

    override fun getItemCount(): Int = items.size

    class MovieViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val poster: ImageView = itemView.findViewById(R.id.image_poster)
        private val title: TextView = itemView.findViewById(R.id.text_title)
        private val overview: TextView = itemView.findViewById(R.id.text_overview)
        private val favoriteButton: ImageButton = itemView.findViewById(R.id.button_favorite)

        fun bind(
            movie: Movie,
            isFavorite: Boolean,
            onMovieClick: (Movie) -> Unit,
            onFavoriteClick: (Movie) -> Unit
        ) {
            title.text = movie.title
            overview.text = movie.overview
            poster.load(movie.posterUrl())

            val favoriteIcon = if (isFavorite) {
                android.R.drawable.btn_star_big_on
            } else {
                android.R.drawable.btn_star_big_off
            }
            favoriteButton.setImageResource(favoriteIcon)

            itemView.setOnClickListener { onMovieClick(movie) }
            favoriteButton.setOnClickListener { onFavoriteClick(movie) }
        }
    }
}
