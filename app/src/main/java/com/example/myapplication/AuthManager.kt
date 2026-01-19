package com.example.myapplication

import com.google.firebase.auth.FirebaseAuth

class AuthManager(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {
    fun currentUserId(): String? = auth.currentUser?.uid

    fun isAuthenticated(): Boolean = auth.currentUser != null

    fun signOut() {
        auth.signOut()
    }
}
