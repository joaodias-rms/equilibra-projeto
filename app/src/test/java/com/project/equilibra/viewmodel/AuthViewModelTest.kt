package com.project.equilibra.viewmodel

import com.project.equilibra.auth.data.AuthRepository
import com.project.equilibra.auth.domain.AuthUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeAuthRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeAuthRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun signInAuthenticatesUser() = runTest(dispatcher) {
        val viewModel = AuthViewModel(repository)

        viewModel.onEmailChange("aluno@exemplo.com")
        viewModel.onPasswordChange("123456")
        viewModel.signIn()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAuthenticated)
        assertEquals("aluno@exemplo.com", viewModel.uiState.value.user?.email)
    }

    @Test
    fun signUpCreatesUser() = runTest(dispatcher) {
        val viewModel = AuthViewModel(repository)

        viewModel.onEmailChange("novo@exemplo.com")
        viewModel.onPasswordChange("123456")
        viewModel.signUp()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAuthenticated)
        assertEquals("novo@exemplo.com", repository.currentUser()?.email)
    }

    @Test
    fun signOutClearsSession() = runTest(dispatcher) {
        repository.currentUser = AuthUser("1", "aluno@exemplo.com", null)
        val viewModel = AuthViewModel(repository)

        viewModel.signOut()

        assertFalse(viewModel.uiState.value.isAuthenticated)
        assertEquals(null, repository.currentUser())
    }

    @Test
    fun invalidInputDoesNotCallRepository() = runTest(dispatcher) {
        val viewModel = AuthViewModel(repository)

        viewModel.onEmailChange("")
        viewModel.onPasswordChange("123")
        viewModel.signIn()
        advanceUntilIdle()

        assertEquals(0, repository.signInCalls)
        assertEquals("Informe e-mail e senha com pelo menos 6 caracteres.", viewModel.uiState.value.errorMessage)
    }
}

private class FakeAuthRepository : AuthRepository {
    var currentUser: AuthUser? = null
    var signInCalls = 0

    override fun currentUser(): AuthUser? = currentUser

    override suspend fun signIn(email: String, password: String): AuthUser {
        signInCalls += 1
        return AuthUser(id = "uid-$email", email = email, displayName = null)
            .also { currentUser = it }
    }

    override suspend fun signUp(email: String, password: String): AuthUser =
        AuthUser(id = "uid-$email", email = email, displayName = null)
            .also { currentUser = it }

    override fun signOut() {
        currentUser = null
    }
}
