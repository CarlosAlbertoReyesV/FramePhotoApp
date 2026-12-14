package com.example.myapplication.model

sealed interface UserSession {
    data object SignedOut : UserSession

    data class SignedIn(
        val email: String,
        val displayName: String,
        val isDemo: Boolean = false,
    ) : UserSession
}
