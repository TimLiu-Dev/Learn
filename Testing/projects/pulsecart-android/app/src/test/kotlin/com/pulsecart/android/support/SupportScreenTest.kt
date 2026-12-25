package com.pulsecart.android.support

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pulsecart.android.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Worked example: Espresso on an old XML screen (lesson 0016). Find a view, do something with it, check a view.
 * Robolectric runs it on your computer. The same file also runs on a device, see "Espresso" in README.md.
 */
@RunWith(AndroidJUnit4::class)
class SupportScreenTest {
    /** Opens the screen before each test and closes it after. */
    @get:Rule val screen = ActivityScenarioRule(SupportActivity::class.java)

    @Test
    fun shortMessageIsRefused() {
        onView(withText("Delivery")).perform(click()) // the first topic, so no scrolling is needed
        // replaceText sets the text in one step. typeText presses key by key and opens the keyboard.
        onView(withId(R.id.support_order)).perform(replaceText("demo-1"))
        onView(withId(R.id.support_message)).perform(replaceText("Help"))
        onView(withId(R.id.support_send)).perform(scrollTo(), click()) // on a small screen the button is further down

        onView(withId(R.id.support_error)).perform(scrollTo()).check(matches(withText("Write at least 10 characters.")))
        onView(withId(R.id.support_topic)).perform(scrollTo()).check(matches(isDisplayed()))
    }
}
