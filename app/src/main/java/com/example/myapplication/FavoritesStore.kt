package com.example.myapplication

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FavoritesStore(private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private fun favoritesCollection(uid: String) =
        firestore.collection("users").document(uid).collection("favorites")

    suspend fun saveFavorite(uid: String, movie: Movie) {
        favoritesCollection(uid).document(movie.id.toString()).set(movie).await()
    }

    suspend fun removeFavorite(uid: String, movieId: Int) {
        favoritesCollection(uid).document(movieId.toString()).delete().await()
    }

    suspend fun getFavorites(uid: String): List<Movie> {
        val snapshot = favoritesCollection(uid).get().await()
        return snapshot.documents.mapNotNull { it.toObject(Movie::class.java) }
    }

    suspend fun isFavorite(uid: String, movieId: Int): Boolean {
        val doc = favoritesCollection(uid).document(movieId.toString()).get().await()
        return doc.exists()
    }
}
