package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings

object FirestoreProvider {

    @Volatile
    private var configuredDb: FirebaseFirestore? = null

    fun getInstance(context: Context): FirebaseFirestore {
        configuredDb?.let { return it }
        return synchronized(this) {
            configuredDb?.let { return it }
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            try {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            } catch (e: IllegalStateException) {
                Log.w("FirestoreProvider", "Firestore settings already initialized: ${e.message}")
            }
            configuredDb = db
            db
        }
    }
}
