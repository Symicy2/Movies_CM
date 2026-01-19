package com.example.myapplication

data class Movie(
    val id: Int = 0,
    val title: String = "",
    val overview: String = "",
    val adult: Boolean? = null,
    val original_title: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val release_date: String? = null,
    val runtime: Int? = null,
    val status: String? = null,
    val tagline: String? = null,
    val vote_average: Double? = null,
    val vote_count: Int? = null,
    val popularity: Double? = null,
    val original_language: String? = null,
    val genres: List<Genre> = emptyList()
) {
    fun posterUrl(): String? = poster_path?.let { "https://image.tmdb.org/t/p/w500$it" }
}

data class Genre(
    val id: Int = 0,
    val name: String = ""
)
