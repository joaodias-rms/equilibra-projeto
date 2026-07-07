package com.project.equilibra.auth.data

import com.project.equilibra.auth.domain.AuthUser

interface AuthRepository {
    fun currentUser(): AuthUser?
    suspend fun signIn(email: String, password: String): AuthUser
    suspend fun signUp(email: String, password: String): AuthUser
    fun signOut()
}
