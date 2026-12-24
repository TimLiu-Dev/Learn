package ex23

import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

/**
 * Exercise 23. The code under test: production/src/main/kotlin/ex23/PriceCache.kt
 *
 * "It passes on my machine." These tests are flaky: run :kotlin-starter:repeatEx23 and see.
 * TODO: make them pass in any order, every time. Change only this file. Look for
 *  - state that the tests share (when does JUnit make a new instance of the class?)
 *  - the real clock: PriceCache takes a Clock, and ex04 has a TestClock you can import
 *  - Thread.sleep: use runTest, and wait for the Job that preload returns
 *  Keep what each test checks. Do not add retries, @Order or longer sleeps.
 */
class Ex23PriceCacheTest {

    companion object {
        private val sharedCache = PriceCache(timeToLive = Duration.ofMinutes(5)) { 450 }
    }

    private var loadCount = 0
    private val cache = PriceCache(timeToLive = Duration.ofMillis(60)) { sku ->
        loadCount++
        delay(30) // a slow server
        if (sku == "tea") 450 else 1200
    }

    @Test
    fun `starts empty`() {
        assertThat(sharedCache.size).isEqualTo(0)
    }

    @Test
    fun `the first read loads the price`() = runBlocking<Unit> {
        assertThat(sharedCache.price("tea")).isEqualTo(450)
        assertThat(sharedCache.size).isEqualTo(1)
    }

    @Test
    fun `a second read uses the cache`() = runBlocking<Unit> {
        cache.price("tea")
        Thread.sleep(45)

        assertThat(cache.price("tea")).isEqualTo(450)
        assertThat(loadCount).isEqualTo(1)
    }

    @Test
    fun `an expired price is loaded again`() = runBlocking<Unit> {
        cache.price("tea")
        Thread.sleep(60)

        cache.price("tea")

        assertThat(loadCount).isEqualTo(2)
    }

    @Test
    fun `preload fills the cache in the background`() = runBlocking<Unit> {
        cache.preload(CoroutineScope(Dispatchers.Default), "cup")
        Thread.sleep(45)

        assertThat(cache.size).isEqualTo(1)
        assertThat(cache.price("cup")).isEqualTo(1200)
    }
}
