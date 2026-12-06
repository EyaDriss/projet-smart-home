package com.example.maisonintelligente.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    // Une session « anonyme » ne compte pas : l'utilisateur doit se connecter avec son e-mail.
    var connecte by mutableStateOf(auth.currentUser?.isAnonymous == false)
        private set
    var chargement by mutableStateOf(false)
        private set
    var erreur by mutableStateOf<String?>(null)
        private set

    val email: String get() = auth.currentUser?.email ?: ""
    val uid: String get() = auth.currentUser?.uid ?: "aucun"

    fun connexion(email: String, mdp: String) {
        chargement = true
        erreur = null
        auth.signInWithEmailAndPassword(email.trim(), mdp)
            .addOnCompleteListener { tache ->
                chargement = false
                if (tache.isSuccessful) connecte = true
                else erreur = traduire(tache.exception)
            }
    }

    fun inscription(email: String, mdp: String) {
        chargement = true
        erreur = null
        auth.createUserWithEmailAndPassword(email.trim(), mdp)
            .addOnCompleteListener { tache ->
                chargement = false
                if (tache.isSuccessful) connecte = true
                else erreur = traduire(tache.exception)
            }
    }

    fun deconnexion() {
        auth.signOut()
        connecte = false
    }

    fun effacerErreur() {
        erreur = null
    }

    private fun traduire(e: Exception?): String {
        if (e is FirebaseNetworkException) return "Pas de connexion Internet."
        val code = (e as? FirebaseAuthException)?.errorCode
        return when (code) {
            "ERROR_INVALID_EMAIL" -> "Adresse e-mail invalide."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" ->
                "E-mail ou mot de passe incorrect."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Cet e-mail a déjà un compte. Connecte-toi."
            "ERROR_WEAK_PASSWORD" -> "Mot de passe trop faible (6 caractères minimum)."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Active « E-mail/Mot de passe » dans Firebase > Authentication."
            "ERROR_TOO_MANY_REQUESTS" -> "Trop d'essais. Réessaie dans un moment."
            else -> e?.localizedMessage ?: "Une erreur est survenue."
        }
    }
}
