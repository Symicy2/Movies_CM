package com.example.myapplication

class MovieRepository(private val api: TmdbApi) {
    suspend fun getPopular(apiKey: String): List<Movie> = api.getPopular(apiKey).results

    suspend fun search(apiKey: String, query: String): List<Movie> =
        api.searchMovies(apiKey, query).results

    suspend fun getDetails(apiKey: String, id: Int): Movie = api.getMovieDetails(id, apiKey)

    companion object {
        val instance: MovieRepository by lazy { MovieRepository(RetrofitClient.api) }
    }
}
