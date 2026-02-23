package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.UserDao
import com.example.bookdate.data.local.UserProfile
import com.example.bookdate.testutils.getOrAwaitValue
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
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
import kotlin.intArrayOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class MainViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var auth: FirebaseAuth
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        auth = mockk(relaxed = true)
        mockkStatic(FirebaseAuth::class)
        every { FirebaseAuth.getInstance() } returns auth

        db = mockk(relaxed = true)
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns db
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun getUser_returnsLiveDataFromDao() {
        val userDao = mockk<UserDao>()
        val live = MutableLiveData(UserProfile(name = "Ana", email = "ana@email.com"))
        every { db.userDao() } returns userDao
        every { userDao.getUser() } returns live

        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        val loaded = vm.getUser().getOrAwaitValue()

        assertThat(loaded.name).isEqualTo("Ana")
    }

    @Test
    fun logout_callsSignOut_andClearsDatabase() {
        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        vm.logout()

        verify { auth.signOut() }
        // clearAllTables acontece em coroutine IO
        verify(timeout = 1_500) { db.clearAllTables() }
    }
}
