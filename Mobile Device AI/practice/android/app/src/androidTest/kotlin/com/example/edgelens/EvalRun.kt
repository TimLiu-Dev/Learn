package com.example.edgelens

import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

/** Lesson L08. Runs every line of assets/cases.jsonl and logs one JSON line for each result. */
@RunWith(AndroidJUnit4::class)
class EvalRun {
    @Test fun runAllCases() {
        val model = ApplicationProvider.getApplicationContext<EdgeLensApp>().textModel
        val cases = InstrumentationRegistry.getInstrumentation().context.assets
            .open("cases.jsonl").bufferedReader().readLines().filter { it.isNotBlank() }.map(::JSONObject)
        // Gemini Nano works only while the app is visible, so keep a screen open.
        ActivityScenario.launch(MainActivity::class.java).use {
            for (case in cases) {
                val start = System.nanoTime()
                val answer = runBlocking { model.answer(case.getString("input")).toList().joinToString("") }
                val words = case.getJSONArray("must_contain")
                val passed = (0 until words.length()).all { answer.contains(words.getString(it), ignoreCase = true) }
                val result = JSONObject()
                    .put("id", case.getString("id"))
                    .put("passed", passed)
                    .put("critical", case.getBoolean("critical"))
                    .put("ms", (System.nanoTime() - start) / 1_000_000)
                    .put("answer", answer) // your own test text, so logging it is fine here
                Log.i("EVAL", result.toString())
            }
        }
    }
}
