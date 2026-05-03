package com.securesyncvault.test

import com.securesyncvault.data.repository.AuthRepository
import com.securesyncvault.domain.model.AuthState
import com.securesyncvault.domain.model.User
import com.securesyncvault.logs.ActivityLogManager
import com.securesyncvault.viewmodel.AuthViewModel
import io.mockk.*
import io.mockk.impl.annotations.MockK
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Date

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    @MockK lateinit var authRepository: AuthRepository
    @MockK lateinit var logManager: ActivityLogManager

    private lateinit var viewModel: AuthViewModel
    private val testDispatcher = UnconfinedTestDispatcher()

    private val fakeUser = User(
        id = "user_123",
        email = "test@example.com",
        displayName = "Test User",
        createdAt = Date(),
        lastLoginAt = Date()
    )

    @Before
    fun setUp() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        Dispatchers.setMain(testDispatcher)
        coEvery { authRepository.isLoggedIn() } returns false
        coEvery { authRepository.isBiometricEnabled() } returns false
        viewModel = AuthViewModel(authRepository, logManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ─── Initial state ────────────────────────────────────────────────────

    @Test
    fun `initial state is Unauthenticated when not logged in`() = runTest {
        val state = viewModel.authState.first()
        assertTrue(state is AuthState.Unauthenticated)
    }

    @Test
    fun `initial state is BiometricRequired when logged in with biometric enabled`() = runTest {
        coEvery { authRepository.isLoggedIn() } returns true
        coEvery { authRepository.isBiometricEnabled() } returns true
        viewModel = AuthViewModel(authRepository, logManager)
        val state = viewModel.authState.first()
        assertTrue(state is AuthState.BiometricRequired)
    }

    // ─── Login ────────────────────────────────────────────────────────────

    @Test
    fun `login success transitions to Authenticated`() = runTest {
        coEvery { authRepository.login("test@example.com", "password") } returns Result.success(fakeUser)
        viewModel.login("test@example.com", "password")
        val state = viewModel.authState.first()
        assertTrue(state is AuthState.Authenticated)
        assertEquals("test@example.com", (state as AuthState.Authenticated).user.email)
    }

    @Test
    fun `login failure sets error message`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.failure(Exception("Invalid credentials"))
        viewModel.login("wrong@email.com", "badpass")
        val error = viewModel.errorMessage.first()
        assertEquals("Invalid credentials", error)
    }

    @Test
    fun `login sets isLoading true then false`() = runTest {
        coEvery { authRepository.login(any(), any()) } coAnswers {
            Result.success(fakeUser)
        }
        viewModel.login("test@example.com", "password")
        assertFalse(viewModel.isLoading.first())
    }

    // ─── Register ─────────────────────────────────────────────────────────

    @Test
    fun `register success transitions to Authenticated`() = runTest {
        coEvery { authRepository.register(any(), any(), any()) } returns Result.success(fakeUser)
        viewModel.register("test@example.com", "P@ssword1!", "Test User")
        assertTrue(viewModel.authState.first() is AuthState.Authenticated)
    }

    @Test
    fun `register failure sets error message`() = runTest {
        coEvery { authRepository.register(any(), any(), any()) } returns Result.failure(Exception("Email taken"))
        viewModel.register("taken@email.com", "P@ssword1!", "User")
        assertEquals("Email taken", viewModel.errorMessage.first())
    }

    // ─── Biometric ────────────────────────────────────────────────────────

    @Test
    fun `onBiometricSuccess transitions to Authenticated`() = runTest {
        viewModel.onBiometricSuccess()
        val state = viewModel.authState.first()
        assertTrue(state is AuthState.Authenticated)
    }

    @Test
    fun `onBiometricFailure sets error message and stays on BiometricRequired`() = runTest {
        coEvery { authRepository.isLoggedIn() } returns true
        coEvery { authRepository.isBiometricEnabled() } returns true
        viewModel = AuthViewModel(authRepository, logManager)
        assertTrue(viewModel.authState.first() is AuthState.BiometricRequired)
        viewModel.onBiometricFailure("Biometric error")
        assertTrue(viewModel.authState.first() is AuthState.BiometricRequired)
        assertEquals("Biometric error", viewModel.errorMessage.first())
    }

    // ─── Master password ──────────────────────────────────────────────────

    @Test
    fun `verifyMasterPassword success transitions to Authenticated`() = runTest {
        coEvery { authRepository.verifyMasterPassword("correct") } returns true
        viewModel.verifyMasterPassword("correct")
        assertTrue(viewModel.authState.first() is AuthState.Authenticated)
    }

    @Test
    fun `verifyMasterPassword failure sets error`() = runTest {
        coEvery { authRepository.verifyMasterPassword("wrong") } returns false
        viewModel.verifyMasterPassword("wrong")
        assertEquals("Invalid master password", viewModel.errorMessage.first())
    }

    // ─── Logout ───────────────────────────────────────────────────────────

    @Test
    fun `logout transitions to Unauthenticated`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.success(fakeUser)
        viewModel.login("test@example.com", "password")
        coEvery { authRepository.logout() } just Runs
        viewModel.logout()
        assertTrue(viewModel.authState.first() is AuthState.Unauthenticated)
    }

    // ─── clearError ───────────────────────────────────────────────────────

    @Test
    fun `clearError resets errorMessage to null`() = runTest {
        coEvery { authRepository.login(any(), any()) } returns Result.failure(Exception("error"))
        viewModel.login("x", "y")
        viewModel.clearError()
        assertNull(viewModel.errorMessage.first())
    }
}
