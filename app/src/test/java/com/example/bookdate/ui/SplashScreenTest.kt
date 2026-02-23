package com.example.bookdate.ui

import com.google.common.truth.Truth.assertThat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class SplashScreenTest {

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
    fun whenUserNotLoggedIn_navigatesToGreetingsAfterDelay() {
        every { auth.currentUser } returns null

        val activity = Robolectric.buildActivity(SplashScreen::class.java)
            .create()
            .start()
            .resume()
            .get()

        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)

        val next = shadowOf(activity).nextStartedActivity
        assertThat(next.component?.className).isEqualTo(GreetingsActivity::class.java.name)
        assertThat(activity.isFinishing).isTrue()
    }

    @Test
    fun whenUserLoggedIn_navigatesToMainAfterDelay() {
        val user = mockk<FirebaseUser>(relaxed = true)
        every { auth.currentUser } returns user

        val activity = Robolectric.buildActivity(SplashScreen::class.java)
            .create()
            .start()
            .resume()
            .get()

        ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)

        val next = shadowOf(activity).nextStartedActivity
        assertThat(next.component?.className).isEqualTo(MainActivity::class.java.name)
        assertThat(activity.isFinishing).isTrue()
    }
}
