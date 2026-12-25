package com.pulsecart.android.support

import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions.actionOnItem
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.pulsecart.android.R
import org.hamcrest.Matchers.not
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelSupportScreenTest {
    @get:Rule val screen = ActivityScenarioRule(SupportActivity::class.java)

    // Small helpers keep the ids in one place, like a page object.

    private fun choose(topic: String) {
        // Scrolls the list until the row exists, then clicks it.
        onView(withId(R.id.support_topics)).perform(actionOnItem<RecyclerView.ViewHolder>(withText(topic), click()))
    }

    private fun send(order: String, message: String) {
        onView(withId(R.id.support_order)).perform(replaceText(order))
        onView(withId(R.id.support_message)).perform(replaceText(message))
        onView(withId(R.id.support_send)).perform(scrollTo(), click())
    }

    private fun checkText(id: Int, text: String) {
        onView(withId(id)).check(matches(withText(text)))
    }

    @Test
    fun topicAndOrderNumberAreNeeded() {
        send("demo-1", "Where is my order?")
        checkText(R.id.support_error, "Choose a topic first.")

        choose("Delivery")
        send("  ", "Where is my order?")
        checkText(R.id.support_error, "Enter your order number.")
        checkText(R.id.support_sent, "")
    }

    @Test
    fun lastTopicCanBeChosenAndSent() {
        choose("Something else")
        send("demo-1", "Ten chars!") // exactly 10, the shortest message that is allowed
        checkText(R.id.support_sent, "Thank you. We will answer you about: Something else.")
    }

    @Test
    fun errorGoesAwayWhenTheMessageIsFixed() {
        choose("Payment")
        send("demo-1", "Nine char")
        checkText(R.id.support_error, "Write at least 10 characters.")

        send("demo-1", "I paid twice for one order.")
        onView(withId(R.id.support_error)).check(matches(not(isDisplayed())))
        checkText(R.id.support_sent, "Thank you. We will answer you about: Payment.")
    }

    @Test
    fun formSurvivesTurningThePhone() {
        choose("Payment")
        onView(withId(R.id.support_message)).perform(replaceText("I paid twice."))

        screen.scenario.recreate() // Android does the same when the phone is turned

        checkText(R.id.support_topic, "Topic: Payment")
        checkText(R.id.support_message, "I paid twice.")
    }
}
