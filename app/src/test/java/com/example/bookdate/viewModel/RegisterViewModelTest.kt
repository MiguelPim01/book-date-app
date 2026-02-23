package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.testutils.getOrAwaitValue
import com.example.bookdate.utils.AuthError
import com.example.bookdate.utils.RegisterResult
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.common.truth.Truth.assertThat
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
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
class RegisterViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    @Before
    fun setUp() {
        auth = mockk(relaxed = true)
        firestore = mockk(relaxed = true)

        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns auth

        mockkStatic(FirebaseFirestore::class)
        every { FirebaseFirestore.getInstance() } returns firestore
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun registerUser_success_emitsSuccess_afterFirestoreSet() {
        val user = mockk<FirebaseUser>(relaxed = true)
        every { user.uid } returns "uid123"

        val authResult = mockk<com.google.firebase.auth.AuthResult>(relaxed = true)
        every { authResult.user } returns user

        val authTask = mockk<Task<com.google.firebase.auth.AuthResult>>(relaxed = true)
        every { authTask.addOnSuccessListener(any()) } answers {
            val listener = firstArg<OnSuccessListener<in com.google.firebase.auth.AuthResult>>()
            listener.onSuccess(authResult)
            authTask
        }
        every { authTask.addOnFailureListener(any()) } returns authTask
        every { auth.createUserWithEmailAndPassword(any(), any()) } returns authTask

        // Firestore chain: users/{uid}.set(map)
        val usersCollection = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val setTask = mockk<Task<Void>>(relaxed = true)
        every { firestore.collection("users") } returns usersCollection
        every { usersCollection.document("uid123") } returns userDoc
        // "set" possui overloads; usamos any() para evitar mismatch de generics
        every { userDoc.set(any()) } returns setTask
        every { setTask.addOnSuccessListener(any()) } answers {
            val listener = firstArg<OnSuccessListener<in Void>>()
            listener.onSuccess(null)
            setTask
        }
        every { setTask.addOnFailureListener(any()) } returns setTask

        val vm = RegisterViewModel(ApplicationProvider.getApplicationContext())
        vm.registerUser("Ana", "ana@email.com", "123456")

        val result = vm.getRegisterResult().getOrAwaitValue()
        assertThat(result).isEqualTo(RegisterResult.Success)
    }

    @Test
    fun registerUser_weakPassword_mapsToWeakPassword() {
        val ex = mockk<FirebaseAuthWeakPasswordException>()
        val task = failingAuthCreateTask(ex)
        every { auth.createUserWithEmailAndPassword(any(), any()) } returns task

        val vm = RegisterViewModel(ApplicationProvider.getApplicationContext())
        vm.registerUser("Ana", "ana@email.com", "123")

        val result = vm.getRegisterResult().getOrAwaitValue()
        assertThat(result).isEqualTo(RegisterResult.Error(AuthError.WEAK_PASSWORD))
    }

    @Test
    fun registerUser_userCollision_mapsToUserCollision() {
        val ex = mockk<FirebaseAuthUserCollisionException>()
        val task = failingAuthCreateTask(ex)
        every { auth.createUserWithEmailAndPassword(any(), any()) } returns task

        val vm = RegisterViewModel(ApplicationProvider.getApplicationContext())
        vm.registerUser("Ana", "ana@email.com", "123")

        val result = vm.getRegisterResult().getOrAwaitValue()
        assertThat(result).isEqualTo(RegisterResult.Error(AuthError.USER_COLLISION))
    }

    @Test
    fun registerUser_networkError_mapsToNetworkError() {
        val ex = mockk<FirebaseNetworkException>()
        val task = failingAuthCreateTask(ex)
        every { auth.createUserWithEmailAndPassword(any(), any()) } returns task

        val vm = RegisterViewModel(ApplicationProvider.getApplicationContext())
        vm.registerUser("Ana", "ana@email.com", "123")

        val result = vm.getRegisterResult().getOrAwaitValue()
        assertThat(result).isEqualTo(RegisterResult.Error(AuthError.NETWORK_ERROR))
    }

    @Test
    fun registerUser_invalidCredentials_mapsToInvalidCredentials() {
        val ex = mockk<FirebaseAuthInvalidCredentialsException>()
        val task = failingAuthCreateTask(ex)
        every { auth.createUserWithEmailAndPassword(any(), any()) } returns task

        val vm = RegisterViewModel(ApplicationProvider.getApplicationContext())
        vm.registerUser("Ana", "bademail", "123")

        val result = vm.getRegisterResult().getOrAwaitValue()
        assertThat(result).isEqualTo(RegisterResult.Error(AuthError.INVALID_CREDENTIALS))
    }

    private fun failingAuthCreateTask(ex: Exception): Task<com.google.firebase.auth.AuthResult> {
        val task = mockk<Task<com.google.firebase.auth.AuthResult>>(relaxed = true)
        every { task.addOnSuccessListener(any()) } returns task
        every { task.addOnFailureListener(any()) } answers {
            val listener = firstArg<OnFailureListener>()
            listener.onFailure(ex)
            task
        }
        return task
    }
}
