package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.MatchDao
import com.example.bookdate.data.local.MatchedUser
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
import kotlin.intArrayOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UserMatchesViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var db: AppDatabase
    private lateinit var matchDao: MatchDao
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private val matchesLive = MutableLiveData<List<MatchedUser>>(emptyList())

    @Before
    fun setUp() {
        matchDao = mockk(relaxed = true)
        every { matchDao.getAllMatches() } returns matchesLive

        db = mockk(relaxed = true)
        every { db.matchDao() } returns matchDao
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getDatabase(any()) } returns db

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
    fun getMatchedUsers_exposesDaoLiveData() {
        val vm = UserMatchesViewModel(ApplicationProvider.getApplicationContext())
        matchesLive.value = listOf(MatchedUser("1", "Ana", 20, "Romance"))

        val result = vm.getMatchedUsers().getOrAwaitValue()
        assertThat(result).hasSize(1)
    }

    @Test
    fun deleteMatch_deletesLocallyAndInCloud_whenUserLoggedIn() {
        val firebaseUser = mockk<FirebaseUser>(relaxed = true)
        every { firebaseUser.uid } returns "uid"
        every { auth.currentUser } returns firebaseUser

        // Firestore chain users/{uid}/matches/{matchId}.delete()
        val usersCollection = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val matchesCollection = mockk<CollectionReference>(relaxed = true)
        val matchDoc = mockk<DocumentReference>(relaxed = true)
        val task = mockk<Task<Void>>(relaxed = true)

        every { firestore.collection("users") } returns usersCollection
        every { usersCollection.document("uid") } returns userDoc
        every { userDoc.collection("matches") } returns matchesCollection
        every { matchesCollection.document("m1") } returns matchDoc
        every { matchDoc.delete() } returns task

        val vm = UserMatchesViewModel(ApplicationProvider.getApplicationContext())
        val match = MatchedUser("m1", "Ana", 20, "Romance")
        vm.deleteMatch(match)

        coVerify(timeout = 1_500) { matchDao.deleteMatch(match) }
        verify { matchDoc.delete() }
    }

    @Test
    fun fetchMatchesAndSwipesFromCloud_whenNotLoggedIn_doesNothing() {
        every { auth.currentUser } returns null
        val vm = UserMatchesViewModel(ApplicationProvider.getApplicationContext())

        vm.fetchMatchesAndSwipesFromCloud()

        verify(exactly = 0) { firestore.collection(any()) }
    }
}
