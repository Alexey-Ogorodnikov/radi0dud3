package com.radi0dud3.core.resolver

import com.radi0dud3.core.datastore.CustomStationsStore
import com.radi0dud3.core.model.Candidate
import com.radi0dud3.core.model.ResolveResult
import com.radi0dud3.core.model.Station
import com.radi0dud3.core.network.HttpClient
import com.radi0dud3.core.network.RadioBrowserApi
import com.radi0dud3.core.network.RecordApi
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class StreamResolverTest {
    private val http = mockk<HttpClient>(relaxed = true)
    private val radioBrowser = mockk<RadioBrowserApi>(relaxed = true)
    private val customStationsStore = mockk<CustomStationsStore>()
    private val recordApi = mockk<RecordApi>()
    private val resolver = StreamResolver(http, radioBrowser, customStationsStore, recordApi)

    @Test
    fun `Radio Record station page stays a choice`() = runTest {
        coEvery { recordApi.fetchStationByPrefix("rus") } returns Station(
            id = "537",
            prefix = "rus",
            title = "Russian Mix",
            icon = "https://img/rus.png",
            stream = "https://radiorecord.hostingradio.ru/rus96.aacp",
            page = "https://radiorecord.ru/station/rus",
        )

        val result = resolver.resolveInput("https://radiorecord.ru/station/rus")

        val choices = result as ResolveResult.Candidates
        assertEquals(1, choices.items.size)
        assertEquals("Russian Mix", choices.items.single().title)
        assertEquals("https://radiorecord.hostingradio.ru/rus96.aacp", choices.items.single().stream)
        assertEquals("https://img/rus.png", choices.items.single().icon)
        coVerify(exactly = 0) { http.fetchBytes(any(), any(), any()) }
        coVerify(exactly = 0) { customStationsStore.addCustomStation(any()) }
    }

    @Test
    fun `unknown Radio Record prefix does not scrape HTML`() = runTest {
        coEvery { recordApi.fetchStationByPrefix("missing") } returns null

        val err = assertThrows<ResolveError> {
            resolver.resolveInput("https://www.radiorecord.ru/station/missing/")
        }
        assertTrue(err.message!!.contains("Radio Record station not found"))
        coVerify(exactly = 0) { http.fetchBytes(any(), any(), any()) }
        coVerify(exactly = 0) { customStationsStore.addCustomStation(any()) }
    }

    @Test
    fun `single name search stays a choice`() = runTest {
        coEvery { radioBrowser.radioBrowserSearch("solo fm") } returns listOf(
            Candidate(title = "Solo FM", stream = "https://stream.example/solo"),
        )

        val result = resolver.resolveInput("solo fm")

        val choices = result as ResolveResult.Candidates
        assertEquals(1, choices.items.size)
        assertEquals("Solo FM", choices.items.single().title)
        coVerify(exactly = 0) { customStationsStore.addCustomStation(any()) }
    }

    @Test
    fun `exact name among several stays a choice`() = runTest {
        coEvery { radioBrowser.radioBrowserSearch("radio record") } returns listOf(
            Candidate(title = "Radio Record", stream = "https://stream.example/a"),
            Candidate(title = "Radio Record Hardstyle", stream = "https://stream.example/b"),
        )

        val result = resolver.resolveInput("radio record")

        val choices = result as ResolveResult.Candidates
        assertEquals(2, choices.items.size)
        coVerify(exactly = 0) { customStationsStore.addCustomStation(any()) }
    }
}
