package com.example.myapplication

object MovieCache {
    @Volatile
    var movies: List<Movie> = emptyList()
}
