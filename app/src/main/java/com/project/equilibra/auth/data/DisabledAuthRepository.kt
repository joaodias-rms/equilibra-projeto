package com.project.equilibra.auth.data

import com.project.equilibra.auth.domain.AuthUser

class DisabledAuthRepository : AuthRepository {
    override fun currentUser(): AuthUser? = null

    override suspend fun signIn(email: String, password: String): AuthUser =
        throw IllegalStateException(FIREBASE_NOT_CONFIGURED_MESSAGE)

    override suspend fun signUp(email: String, password: String): AuthUser =
        throw IllegalStateException(FIREBASE_NOT_CONFIGURED_MESSAGE)

    override fun signOut() = Unit

    private companion object {
        const val FIREBASE_NOT_CONFIGURED_MESSAGE =
            "Firebase não configurado. Adicione app/google-services.json e aplique o plugin Google Services."
    }
}
