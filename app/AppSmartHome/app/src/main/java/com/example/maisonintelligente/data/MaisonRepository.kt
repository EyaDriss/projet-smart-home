package com.example.maisonintelligente.data

import com.google.android.gms.tasks.Task
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MaisonRepository {

    companion object {
        // URL obligatoire : la base est en europe-west1 (pas aux USA)
        const val DB_URL =
            "https://maison-intelligente-38439-default-rtdb.europe-west1.firebasedatabase.app/"
    }

    private val db = FirebaseDatabase.getInstance(DB_URL)
    private val etatRef = db.getReference("maison/etat")
    private val commandesRef = db.getReference("maison/commandes")

    /** Flux temps réel de /maison/etat */
    fun etatFlow(): Flow<EtatMaison> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.versEtat())
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        etatRef.addValueEventListener(listener)
        awaitClose { etatRef.removeEventListener(listener) }
    }

    /** Écrit une commande dans /maison/commandes/<cle> */
    fun envoyer(cle: String, valeur: Any): Task<Void> =
        commandesRef.child(cle).setValue(valeur)
}
