package com.yalazas.app.repositorio

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.yalazas.app.BuildConfig

/** Punto único de acceso a las instancias administradas por los SDK de Firebase. */
object ServiciosFirebase {
    // Nombre distinto: la sesión de prueba no reutiliza la sesión guardada del Firebase real.
    private val appPruebas: FirebaseApp by lazy {
        val principal = FirebaseApp.getInstance()
        FirebaseApp.getApps(principal.applicationContext).firstOrNull { it.name == "yalazas-pruebas" }
            ?: FirebaseApp.initializeApp(principal.applicationContext, principal.options, "yalazas-pruebas")
    }

    val auth: FirebaseAuth by lazy {
        if (BuildConfig.USE_FIREBASE_EMULATORS) {
            FirebaseAuth.getInstance(appPruebas).apply { useEmulator("127.0.0.1", 9099) }
        } else FirebaseAuth.getInstance()
    }
    val firestore: FirebaseFirestore by lazy {
        if (BuildConfig.USE_FIREBASE_EMULATORS) {
            FirebaseFirestore.getInstance(appPruebas).apply { useEmulator("127.0.0.1", 8080) }
        } else FirebaseFirestore.getInstance()
    }
    val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }
}
