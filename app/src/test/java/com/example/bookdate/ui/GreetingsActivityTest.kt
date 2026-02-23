package com.example.bookdate.ui

import com.example.bookdate.R
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class GreetingsActivityTest {

    @Test
    fun clickingButton_opensLoginAndFinishes() {
        val activity = Robolectric.buildActivity(GreetingsActivity::class.java)
            .create()
            .start()
            .resume()
            .get()

        activity.findViewById<android.view.View>(R.id.greetings_button).performClick()

        val next = shadowOf(activity).nextStartedActivity
        assertThat(next.component?.className).isEqualTo(LoginActivity::class.java.name)
        assertThat(activity.isFinishing).isTrue()
    }
}
