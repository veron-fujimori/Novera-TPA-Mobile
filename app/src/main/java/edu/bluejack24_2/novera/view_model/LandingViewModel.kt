package edu.bluejack24_2.novera.view_model

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth

class LandingViewModel : ViewModel() {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    fun checkLoginStatus(): Boolean {
        val currentUser = auth.currentUser
        return currentUser != null
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    fun logout() {
        auth.signOut()
    }
}
