package com.project.equilibra.auth.data

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.project.equilibra.auth.domain.AuthUser
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth,
) : AuthRepository {
    override fun currentUser(): AuthUser? = firebaseAuth.currentUser?.toAuthUser()

    override suspend fun signIn(email: String, password: String): AuthUser {
        val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        return result.user?.toAuthUser() ?: error("Usuário autenticado não retornado pelo Firebase.")
    }

    override suspend fun signUp(email: String, password: String): AuthUser {
        val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        return result.user?.toAuthUser() ?: error("Usuário criado não retornado pelo Firebase.")
    }

    override fun signOut() {
        firebaseAuth.signOut()
    }

    private fun FirebaseUser.toAuthUser(): AuthUser =
        AuthUser(
            id = uid,
            email = email,
            displayName = displayName,
        )
}

private suspend fun <T> Task<T>.await(): T =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            when {
                task.isSuccessful -> continuation.resume(task.result)
                else -> continuation.resumeWithException(
                    task.exception ?: IllegalStateException("Operação Firebase cancelada."),
                )
            }
        }
    }
