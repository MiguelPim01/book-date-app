package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.testutils.MainDispatcherRule
import com.example.bookdate.testutils.getOrAwaitValue
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.AuthResult
import com.example.bookdate.utils.ResetEmailResult
import com.google.common.truth.Truth.assertThat
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.intArrayOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LoginViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var auth: FirebaseAuth

    @Before
    fun setUp() {
        auth = mockk(relaxed = true)
        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns auth
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun login_success_emitsAuthResultSuccess() {
        val task = mockSuccessfulAuthTask()
        every { auth.signInWithEmailAndPassword(any(), any()) } returns task

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.login("  email@test.com  ", " 123 ")

        val result = vm.getAuthResult().getOrAwaitValue()
        assertThat(result).isEqualTo(AuthResult.Success)
    }

    @Test
    fun login_userNotFound_mapsToUserNotFound() {
        val ex = mockk<FirebaseAuthInvalidUserException>()
        val task = mockFailingAuthTask(ex)
        every { auth.signInWithEmailAndPassword(any(), any()) } returns task

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.login("email@test.com", "123")

        val result = vm.getAuthResult().getOrAwaitValue()
        assertThat(result).isEqualTo(AuthResult.Error(AuthError.USER_NOT_FOUND))
    }

    @Test
    fun login_invalidCredentials_mapsToInvalidCredentials() {
        val ex = mockk<FirebaseAuthInvalidCredentialsException>()
        val task = mockFailingAuthTask(ex)
        every { auth.signInWithEmailAndPassword(any(), any()) } returns task

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.login("email@test.com", "bad")

        val result = vm.getAuthResult().getOrAwaitValue()
        assertThat(result).isEqualTo(AuthResult.Error(AuthError.INVALID_CREDENTIALS))
    }

    @Test
    fun sendForgotPasswordEmail_success_emitsSuccess() {
        val task = mockSuccessfulVoidTask()
        every { auth.sendPasswordResetEmail(any()) } returns task

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.sendForgotPasswordEmail(" email@test.com ")

        val result = vm.getResetEmailResult().getOrAwaitValue()
        assertThat(result).isEqualTo(ResetEmailResult.Success)
    }

    @Test
    fun sendForgotPasswordEmail_networkError_mapsToNetworkError() {
        val ex = mockk<FirebaseNetworkException>()
        val task = mockFailingVoidTask(ex)
        every { auth.sendPasswordResetEmail(any()) } returns task

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.sendForgotPasswordEmail("email@test.com")

        val result = vm.getResetEmailResult().getOrAwaitValue()
        assertThat(result).isEqualTo(ResetEmailResult.Error(AuthError.NETWORK_ERROR))
    }

    @Test
    fun checkUserLoggedIn_whenUserExists_emitsSuccess() {
        val user = mockk<FirebaseUser>(relaxed = true)
        every { auth.currentUser } returns user

        val vm = LoginViewModel(ApplicationProvider.getApplicationContext())
        vm.checkUserLoggedIn()

        val result = vm.getAuthResult().getOrAwaitValue()
        assertThat(result).isEqualTo(AuthResult.Success)
    }

    private fun mockSuccessfulAuthTask(): Task<com.google.firebase.auth.AuthResult> {
        val task = mockk<Task<com.google.firebase.auth.AuthResult>>(relaxed = true)
        every { task.isSuccessful } returns true

        every { task.addOnCompleteListener(any()) } answers {
            val listener = firstArg<OnCompleteListener<com.google.firebase.auth.AuthResult>>()
            listener.onComplete(task)
            task
        }
        every { task.addOnFailureListener(any()) } returns task
        return task
    }

    private fun mockFailingAuthTask(ex: Exception): Task<com.google.firebase.auth.AuthResult> {
        val task = mockk<Task<com.google.firebase.auth.AuthResult>>(relaxed = true)
        every { task.isSuccessful } returns false

        every { task.addOnCompleteListener(any()) } answers {
            val listener = firstArg<OnCompleteListener<com.google.firebase.auth.AuthResult>>()
            listener.onComplete(task)
            task
        }
        every { task.addOnFailureListener(any()) } answers {
            val listener = firstArg<OnFailureListener>()
            listener.onFailure(ex)
            task
        }
        return task
    }

    private fun mockSuccessfulVoidTask(): Task<Void> {
        val task = mockk<Task<Void>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } answers {
            val listener = firstArg<OnSuccessListener<in Void>>()
            listener.onSuccess(null)
            task
        }
        every { task.addOnFailureListener(any()) } returns task
        return task
    }

    private fun mockFailingVoidTask(ex: Exception): Task<Void> {
        val task = mockk<Task<Void>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } returns task
        every { task.addOnFailureListener(any()) } answers {
            val listener = firstArg<OnFailureListener>()
            listener.onFailure(ex)
            task
        }
        return task
    }
}
