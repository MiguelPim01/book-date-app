package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.BookDao
import com.example.bookdate.data.local.MatchDao
import com.example.bookdate.data.local.MatchedUser
import com.example.bookdate.data.local.SwipedUser
import com.example.bookdate.data.local.UserProfile
import com.example.bookdate.model.PotentialMatch
import com.example.bookdate.testutils.MainDispatcherRule
import com.google.android.gms.tasks.Task
import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import io.mockk.coVerify
import io.mockk.coEvery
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.intArrayOf

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FindMatchesViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: AppDatabase
    private lateinit var matchDao: MatchDao
    private lateinit var bookDao: BookDao
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    @Before
    fun setUp() {
        matchDao = mockk(relaxed = true)
        bookDao = mockk(relaxed = true)

        db = mockk(relaxed = true)
        every { db.matchDao() } returns matchDao
        every { db.bookDao() } returns bookDao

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
    fun verifyLockState_whenProfileIncomplete_setsLockedState() {
        val vm = FindMatchesViewModel(ApplicationProvider.getApplicationContext())
        val incomplete = UserProfile(name = "Ana", email = "a@a.com") // bio/foto/etc ausentes

        vm.verifyLockState(incomplete, bookCount = 3)

        val state = awaitScreenState(vm) { it == FindMatchesViewModel.ScreenState.LOCKED_PROFILE_INCOMPLETE }
        assertThat(state).isEqualTo(FindMatchesViewModel.ScreenState.LOCKED_PROFILE_INCOMPLETE)
    }

    @Test
    fun verifyLockState_whenUnlocked_filtersOutSwipedUsers() {
        coEvery { matchDao.getAllSwipedUserIds() } returns listOf("1")
        coEvery { bookDao.getAllFavoritesList() } returns emptyList()

        val vm = FindMatchesViewModel(ApplicationProvider.getApplicationContext())
        val user = completeUser(gender = "Masculino", pref = "Feminino", maxDistance = 50)

        vm.verifyLockState(user, bookCount = 3)

        // Aguarda a tela liberar
        awaitScreenState(vm) { it == FindMatchesViewModel.ScreenState.SHOW_CARDS }

        val matches = awaitMatchesList(vm)
        // ID 1 (Ana Clara) passaria nos filtros, então deve sumir apenas por estar "swipado"
        assertThat(matches.map { it.id }).doesNotContain("1")
    }

    @Test
    fun verifyLockState_whenAllCandidatesSwiped_setsEmptyState() {
        coEvery { matchDao.getAllSwipedUserIds() } returns (1..52).map { it.toString() }
        coEvery { bookDao.getAllFavoritesList() } returns emptyList()

        val vm = FindMatchesViewModel(ApplicationProvider.getApplicationContext())
        val user = completeUser(gender = "Masculino", pref = "Feminino", maxDistance = 50)

        vm.verifyLockState(user, bookCount = 3)

        val state = awaitScreenState(vm) { it == FindMatchesViewModel.ScreenState.EMPTY }
        assertThat(state).isEqualTo(FindMatchesViewModel.ScreenState.EMPTY)
    }

    @Test
    fun onCardSwiped_likeWithReciprocity_emitsMatchEvent_andPersists() {
        // usuário logado
        val firebaseUser = mockk<FirebaseUser>(relaxed = true)
        every { firebaseUser.uid } returns "uid"
        every { auth.currentUser } returns firebaseUser

        // Firestore swipes/matches chain
        val usersCollection = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val swipesCollection = mockk<CollectionReference>(relaxed = true)
        val swipeDoc = mockk<DocumentReference>(relaxed = true)
        val matchesCollection = mockk<CollectionReference>(relaxed = true)
        val matchDoc = mockk<DocumentReference>(relaxed = true)
        val task = mockk<Task<Void>>(relaxed = true)

        every { firestore.collection("users") } returns usersCollection
        every { usersCollection.document("uid") } returns userDoc
        every { userDoc.collection("swipes") } returns swipesCollection
        every { swipesCollection.document("2") } returns swipeDoc
        every { swipeDoc.set(any()) } returns task

        every { userDoc.collection("matches") } returns matchesCollection
        every { matchesCollection.document("2") } returns matchDoc
        every { matchDoc.set(any()) } returns task

        val vm = FindMatchesViewModel(ApplicationProvider.getApplicationContext())

        val candidate = PotentialMatch(
            id = "2",
            name = "Pedro",
            age = 24,
            genres = "Ficção",
            photoUrl = "",
            distanceKm = 10,
            gender = "Masculino",
            interestedIn = "Feminino"
        )

        vm.onCardSwiped(candidate, directionRight = true)

        val matched = awaitMatchEvent(vm)
        assertThat(matched?.id).isEqualTo("2")

        coVerify(timeout = 1_500) { matchDao.saveSwipedUser(SwipedUser("2")) }
        coVerify(timeout = 1_500) { matchDao.saveMatch(any<MatchedUser>()) }
        verify(timeout = 1_500) { swipeDoc.set(any()) }
        verify(timeout = 1_500) { matchDoc.set(any()) }
    }

    private fun completeUser(gender: String, pref: String, maxDistance: Int): UserProfile {
        return UserProfile(
            name = "Meu Nome",
            email = "meu@email.com",
            bio = "bio",
            photoUri = "content://photo",
            gender = gender,
            sexualPreference = pref,
            cep = "01001000",
            address = "Rua X",
            maxDistance = maxDistance
        )
    }

    private fun awaitScreenState(
        vm: FindMatchesViewModel,
        predicate: (FindMatchesViewModel.ScreenState) -> Boolean
    ): FindMatchesViewModel.ScreenState {
        val latch = CountDownLatch(1)
        var last: FindMatchesViewModel.ScreenState? = null
        val obs = androidx.lifecycle.Observer<FindMatchesViewModel.ScreenState> {
            last = it
            if (it != null && predicate(it)) latch.countDown()
        }
        vm.screenState.observeForever(obs)
        try {
            if (!latch.await(3, TimeUnit.SECONDS)) {
                throw AssertionError("ScreenState never reached expected value. Last=$last")
            }
            return last!!
        } finally {
            vm.screenState.removeObserver(obs)
        }
    }

    private fun awaitMatchesList(vm: FindMatchesViewModel): List<PotentialMatch> {
        val latch = CountDownLatch(1)
        var last: List<PotentialMatch> = emptyList()
        val obs = androidx.lifecycle.Observer<List<PotentialMatch>> {
            last = it ?: emptyList()
            if (last.isNotEmpty()) latch.countDown()
        }
        vm.matchesList.observeForever(obs)
        try {
            latch.await(3, TimeUnit.SECONDS)
            return last
        } finally {
            vm.matchesList.removeObserver(obs)
        }
    }

    private fun awaitMatchEvent(vm: FindMatchesViewModel): PotentialMatch? {
        val latch = CountDownLatch(1)
        var last: PotentialMatch? = null
        val obs = androidx.lifecycle.Observer<PotentialMatch?> {
            if (it != null) {
                last = it
                latch.countDown()
            }
        }
        vm.matchEvent.observeForever(obs)
        try {
            if (!latch.await(3, TimeUnit.SECONDS)) {
                throw AssertionError("MatchEvent was not emitted")
            }
            return last
        } finally {
            vm.matchEvent.removeObserver(obs)
        }
    }
}
