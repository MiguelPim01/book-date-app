package com.example.bookdate.viewModel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.MutableLiveData
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.data.local.AppDatabase
import com.example.bookdate.data.local.BookDao
import com.example.bookdate.data.local.FavoriteBook
import com.example.bookdate.model.BookItem
import com.example.bookdate.model.GoogleBooksResponse
import com.example.bookdate.model.ImageLinks
import com.example.bookdate.model.VolumeInfo
import com.example.bookdate.network.GoogleBooksService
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
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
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
class BookViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var service: GoogleBooksService
    private lateinit var db: AppDatabase
    private lateinit var bookDao: BookDao
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private val favoritesLiveData = MutableLiveData<List<FavoriteBook>>(emptyList())

    @Before
    fun setUp() {
        service = mockk(relaxed = true)
        mockkObject(GoogleBooksService.Companion)
        every { GoogleBooksService.create() } returns service

        bookDao = mockk(relaxed = true)
        every { bookDao.getAllFavorites() } returns favoritesLiveData

        db = mockk(relaxed = true)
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
    fun searchBooks_success_updatesSearchResults() {
        val call = mockk<Call<GoogleBooksResponse>>()
        val book = book("id1", "Livro 1")
        every { service.searchBooks(any(), any(), any(), any()) } returns call
        every { call.enqueue(any()) } answers {
            val cb = firstArg<Callback<GoogleBooksResponse>>()
            cb.onResponse(call, Response.success(GoogleBooksResponse(listOf(book))))
        }

        val vm = BookViewModel(ApplicationProvider.getApplicationContext())
        vm.searchBooks("harry")

        val results = vm.searchResults.getOrAwaitValue()
        assertThat(results).hasSize(1)
        assertThat(results.first().id).isEqualTo("id1")
    }

    @Test
    fun loadNextPage_mergesAndDeduplicatesById() {
        val call1 = mockk<Call<GoogleBooksResponse>>()
        val call2 = mockk<Call<GoogleBooksResponse>>()
        val book1 = book("id1", "Livro 1")
        val book2 = book("id2", "Livro 2")

        every { service.searchBooks(eq("q"), any(), any(), any()) } answers {
            val startIndex = thirdArg<Int>()
            if (startIndex == 0) call1 else call2
        }

        every { call1.enqueue(any()) } answers {
            val cb = firstArg<Callback<GoogleBooksResponse>>()
            cb.onResponse(call1, Response.success(GoogleBooksResponse(listOf(book1))))
        }

        every { call2.enqueue(any()) } answers {
            val cb = firstArg<Callback<GoogleBooksResponse>>()
            // inclui duplicata do book1 e um novo livro
            cb.onResponse(call2, Response.success(GoogleBooksResponse(listOf(book1, book2))))
        }

        val vm = BookViewModel(ApplicationProvider.getApplicationContext())
        vm.searchBooks("q")
        vm.searchResults.getOrAwaitValue()

        vm.loadNextPage()
        val results2 = vm.searchResults.getOrAwaitValue()

        assertThat(results2.map { it.id }).containsExactly("id1", "id2")
    }

    @Test
    fun searchBooks_httpError_emitsErrorMessage() {
        val call = mockk<Call<GoogleBooksResponse>>()
        every { service.searchBooks(any(), any(), any(), any()) } returns call
        every { call.enqueue(any()) } answers {
            val cb = firstArg<Callback<GoogleBooksResponse>>()
            val body = "{}".toResponseBody("application/json".toMediaType())
            cb.onResponse(call, Response.error(500, body))
        }

        val vm = BookViewModel(ApplicationProvider.getApplicationContext())
        vm.searchBooks("x")

        val error = vm.error.getOrAwaitValue()
        assertThat(error).isNotEmpty()
    }

    @Test
    fun saveToFavorites_savesInRoom_andFirestoreWhenLoggedIn() {
        val user = mockk<FirebaseUser>(relaxed = true)
        every { user.uid } returns "uid"
        every { auth.currentUser } returns user

        // Firestore chain users/{uid}/favorites/{bookId}.set(...)
        val usersCollection = mockk<CollectionReference>(relaxed = true)
        val userDoc = mockk<DocumentReference>(relaxed = true)
        val favCollection = mockk<CollectionReference>(relaxed = true)
        val favDoc = mockk<DocumentReference>(relaxed = true)
        val task = mockk<Task<Void>>(relaxed = true)
        every { firestore.collection("users") } returns usersCollection
        every { usersCollection.document("uid") } returns userDoc
        every { userDoc.collection("favorites") } returns favCollection
        every { favCollection.document("id1") } returns favDoc
        every { favDoc.set(any()) } returns task

        val vm = BookViewModel(ApplicationProvider.getApplicationContext())
        vm.saveToFavorites(book("id1", "Livro 1"))

        val slotFav = slot<FavoriteBook>()
        coVerify(timeout = 1_500) { bookDao.saveBook(capture(slotFav)) }
        assertThat(slotFav.captured.id).isEqualTo("id1")
        verify(timeout = 1_500) { favDoc.set(any()) }
    }

    @Test
    fun removeFavoriteById_deletesFromRoom_whenPresentInLiveData() {
        val fav = FavoriteBook(
            id = "id1",
            title = "Livro 1",
            author = "Autor",
            genres = "Geral",
            thumbnail = null,
            description = null
        )
        favoritesLiveData.value = listOf(fav)

        val vm = BookViewModel(ApplicationProvider.getApplicationContext())
        vm.removeFavoriteById("id1")

        coVerify(timeout = 1_500) { bookDao.deleteBook(fav) }
    }

    private fun book(id: String, title: String): BookItem {
        return BookItem(
            id = id,
            volumeInfo = VolumeInfo(
                title = title,
                authors = listOf("Autor"),
                description = "Desc",
                categories = listOf("Fiction"),
                publishedDate = "2020-01-01",
                pageCount = 100,
                imageLinks = ImageLinks(thumbnail = "http://img", smallThumbnail = null)
            )
        )
    }
}
