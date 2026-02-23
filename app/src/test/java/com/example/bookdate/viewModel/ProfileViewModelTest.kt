package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.R
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserDao
import com.example.bookdate.data.local.UserProfile
import com.example.bookdate.network.ViaCepResponse
import com.example.bookdate.network.ViaCepService
import com.example.bookdate.testutils.MainDispatcherRule
import com.example.bookdate.testutils.getOrAwaitValue
import com.google.android.gms.tasks.Task
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.intArrayOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ProfileViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var userDao: UserDao
    private lateinit var viaCep: ViaCepService
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private val userLive = MutableLiveData(UserProfile(name = "", email = ""))

    @Before
    fun setUp() {
        userDao = mockk(relaxed = true)
        every { userDao.getUser() } returns userLive

        db = mockk(relaxed = true)
        every { db.userDao() } returns userDao
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns db

        viaCep = mockk(relaxed = true)
        mockkObject(ViaCepService.Companion)
        every { ViaCepService.create() } returns viaCep

        auth = mockk(relaxed = true)
        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns auth

        firestore = mockk(relaxed = true)
        mockkStatic(FirebaseFirestore::class)
        every { FirebaseFirestore.getInstance() } returns firestore
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun buscarCep_success_emitsFormattedAddress() {
        val call = mockk<Call<ViaCepResponse>>()
        every { viaCep.getAddress("01001000") } returns call
        every { call.enqueue(any()) } answers {
            val cb = firstArg<Callback<ViaCepResponse>>()
            val body = ViaCepResponse(
                logradouro = "Praça da Sé",
                bairro = "Sé",
                localidade = "São Paulo",
                uf = "SP",
                erro = false
            )
            cb.onResponse(call, Response.success(body))
        }

        val vm = ProfileViewModel(ApplicationProvider.getApplicationContext())
        vm.buscarCep("01001000")

        val address = vm.addressResult.getOrAwaitValue()
        assertThat(address).contains("Praça da Sé")
        assertThat(vm.isLoading.getOrAwaitValue()).isFalse()
    }

    @Test
    fun buscarCep_whenApiReturnsErro_emitsCepErrorMessage() {
        val call = mockk<Call<ViaCepResponse>>()
        every { viaCep.getAddress("00000000") } returns call
        every { call.enqueue(any()) } answers {
            val cb = firstArg<Callback<ViaCepResponse>>()
            val body = ViaCepResponse(null, null, null, null, erro = true)
            cb.onResponse(call, Response.success(body))
        }

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val expected = app.getString(R.string.cep_n_o_encontrado)

        val vm = ProfileViewModel(app)
        vm.buscarCep("00000000")

        val error = vm.cepError.getOrAwaitValue()
        assertThat(error).isEqualTo(expected)
        assertThat(vm.isLoading.getOrAwaitValue()).isFalse()
    }

    @Test
    fun buscarCep_onFailure_emitsConnectionErrorMessage() {
        val call = mockk<Call<ViaCepResponse>>()
        every { viaCep.getAddress("01001000") } returns call
        every { call.enqueue(any()) } answers {
            val cb = firstArg<Callback<ViaCepResponse>>()
            cb.onFailure(call, RuntimeException("boom"))
        }

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val expected = app.getString(R.string.erro_na_conex_o_tente_novamente)

        val vm = ProfileViewModel(app)
        vm.buscarCep("01001000")

        val error = vm.cepError.getOrAwaitValue()
        assertThat(error).isEqualTo(expected)
        assertThat(vm.isLoading.getOrAwaitValue()).isFalse()
    }

    @Test
    fun saveProfile_savesToRoom_andFirestoreWhenLoggedIn() {
        val firebaseUser = mockk<FirebaseUser>(relaxed = true)
        every { firebaseUser.uid } returns "uid"
        every { auth.currentUser } returns firebaseUser

        // Firestore chain users/{uid}.set(map)
        val usersCollection = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val task = mockk<Task<Void>>(relaxed = true)
        every { firestore.collection("users") } returns usersCollection
        every { usersCollection.document("uid") } returns userDoc
        every { userDoc.set(any()) } returns task

        val vm = ProfileViewModel(ApplicationProvider.getApplicationContext())
        val user = UserProfile(
            name = "Ana",
            email = "ana@email.com",
            bio = "bio",
            photoUri = "content://photo",
            gender = "Feminino",
            sexualPreference = "Masculino",
            cep = "01001000",
            address = "Rua X",
            maxDistance = 20
        )

        vm.saveProfile(user)

        coVerify(timeout = 1_500) { userDao.saveUser(user) }
        verify(timeout = 1_500) { userDoc.set(any()) }
    }
}
