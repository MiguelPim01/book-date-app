package com.example.bookdate.data.local

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bookdate.testutils.getOrAwaitValue
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppDatabaseDaoTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private lateinit var db: AppDatabase
    private lateinit var userDao: UserDao
    private lateinit var bookDao: BookDao
    private lateinit var matchDao: MatchDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        userDao = db.userDao()
        bookDao = db.bookDao()
        matchDao = db.matchDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun userDao_saveAndGetUser_returnsSavedUser() = runBlocking {
        val user = UserProfile(
            name = "Ana",
            email = "ana@email.com",
            bio = "Oi",
            photoUri = "content://photo",
            gender = "Feminino",
            sexualPreference = "Masculino",
            cep = "01001000",
            address = "Rua X",
            maxDistance = 30
        )
        userDao.saveUser(user)

        val loaded = userDao.getUser().getOrAwaitValue()
        assertThat(loaded.name).isEqualTo("Ana")
        assertThat(loaded.maxDistance).isEqualTo(30)
        assertThat(loaded.id).isEqualTo(1)
    }

    @Test
    fun userDao_replaceUser_overwritesExistingRow() = runBlocking {
        userDao.saveUser(UserProfile(name = "A", email = "a@a.com"))
        userDao.saveUser(UserProfile(name = "B", email = "b@b.com"))

        val loaded = userDao.getUser().getOrAwaitValue()
        assertThat(loaded.name).isEqualTo("B")
        assertThat(loaded.email).isEqualTo("b@b.com")
    }

    @Test
    fun bookDao_saveDeleteAndIsFavorite_behavesCorrectly() = runBlocking {
        val fav = FavoriteBook(
            id = "book1",
            title = "Livro 1",
            author = "Autor",
            genres = "Ficção",
            thumbnail = "https://img",
            description = "Desc"
        )
        bookDao.saveBook(fav)

        val list = bookDao.getAllFavoritesList()
        assertThat(list).hasSize(1)
        assertThat(list.first().id).isEqualTo("book1")
        assertThat(bookDao.isFavorite("book1")).isTrue()

        bookDao.deleteBook(fav)
        assertThat(bookDao.getAllFavoritesList()).isEmpty()
        assertThat(bookDao.isFavorite("book1")).isFalse()
    }

    @Test
    fun matchDao_saveSwipes_ignoresDuplicatesAndReturnsIds() {
        runBlocking {
            matchDao.saveSwipedUser(SwipedUser("1"))
            matchDao.saveSwipedUser(SwipedUser("1"))
            matchDao.saveSwipedUser(SwipedUser("2"))

            val ids = matchDao.getAllSwipedUserIds()
            assertThat(ids).containsExactly("1", "2")
        }
    }

    @Test
    fun matchDao_saveAndDeleteMatch_updatesTable() = runBlocking {
        val match = MatchedUser(id = "u1", name = "João", age = 20, genres = "Ação")
        matchDao.saveMatch(match)

        val list1 = matchDao.getAllMatches().getOrAwaitValue()
        assertThat(list1).hasSize(1)

        matchDao.deleteMatch(match)
        val list2 = matchDao.getAllMatches().getOrAwaitValue()
        assertThat(list2).isEmpty()
    }
}
