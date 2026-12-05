package hu.toliver.matutine

import hu.toliver.matutine.edition.CalDavAccount
import hu.toliver.matutine.edition.CalendarSnapshot
import hu.toliver.matutine.edition.DEFAULT_NOTIFICATION_TIME
import hu.toliver.matutine.edition.Edition
import hu.toliver.matutine.edition.EditionRole
import hu.toliver.matutine.edition.EditionStore
import hu.toliver.matutine.edition.EditionStory
import hu.toliver.matutine.edition.EditionTranscript
import hu.toliver.matutine.edition.FEED_DIDNT_LOAD
import hu.toliver.matutine.edition.MORNING_EDITION_NOT_READY
import hu.toliver.matutine.edition.GEMINI_GENERATE_URL
import hu.toliver.matutine.edition.ReaderSettings
import hu.toliver.matutine.edition.SourceEntry
import hu.toliver.matutine.edition.SourceList
import hu.toliver.matutine.edition.SourceWeight
import hu.toliver.matutine.edition.StoryRank
import hu.toliver.matutine.edition.EditionRepository
import hu.toliver.matutine.edition.RemoteEditionRepository
import hu.toliver.matutine.edition.RemoteEditionTransport
import hu.toliver.matutine.edition.RemoteHttpResult
import hu.toliver.matutine.edition.ServerLink
import hu.toliver.matutine.edition.decodeEdition
import hu.toliver.matutine.edition.decodeEditionList
import hu.toliver.matutine.edition.decodeSourceList
import hu.toliver.matutine.edition.encodeEdition
import hu.toliver.matutine.edition.decodeReaderSettings
import hu.toliver.matutine.edition.parseNotificationTime
import hu.toliver.matutine.edition.todayLocalDate
import hu.toliver.matutine.edition.toDayKey
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import hu.toliver.matutine.edition.DEFAULT_AI_PROVIDER
import hu.toliver.matutine.edition.ServerProcessConfig
import hu.toliver.matutine.edition.encodeServerProcessConfig
import hu.toliver.matutine.edition.encodeSourceList
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

class ApplicationTest {

    @Test
    fun unsetMatutineToken_envPathBootsAndAcceptsDemoBearer() = testApplication {
        val root = Files.createTempDirectory("matutine-docker-env").toFile()
        application {
            attributes.put(UnsetMatutineTokenKey, Unit)
            installTestDataDirectory(DataDirectoryStore(root.absolutePath))
            module()
        }
        val rootPage = client.get("/")
        assertEquals(HttpStatusCode.OK, rootPage.status)
        val response = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(decodeEdition(response.bodyAsText()).isSample)
    }

    @Test
    fun unsetToken_acceptsTheDemoBearer() = testApplication {
        val root = Files.createTempDirectory("matutine-demo").toFile()
        application {
            installTestDocuments(resolveSharedToken(null), DataDirectoryStore(root.absolutePath))
            module()
        }
        val response = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(decodeEdition(response.bodyAsText()).isSample)
    }

    @Test
    fun blankToken_isTheDemoBearer() {
        assertEquals("matutine-demo", resolveSharedToken(null))
        assertEquals("matutine-demo", resolveSharedToken(""))
        assertEquals("matutine-demo", resolveSharedToken("   "))
        assertEquals("/data", resolveDataRoot(null))
        assertEquals("/data", resolveDataRoot(""))
    }

    @Test
    fun setToken_rejectsEveryOtherBearerBeforeReadingDocuments() = testApplication {
        val root = Files.createTempDirectory("matutine-auth").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        application {
            installTestDocuments(resolveSharedToken("lan-secret"), store)
            attributes.put(GenerationRawKey, "morning")
            module()
        }
        val missing = client.get("/editions/current")
        val wrongScheme = client.get("/editions/current") {
            header("Authorization", "Token lan-secret")
        }
        val wrongToken = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.Unauthorized, missing.status)
        assertEquals(HttpStatusCode.Unauthorized, wrongScheme.status)
        assertEquals(HttpStatusCode.Unauthorized, wrongToken.status)
        assertFalse(missing.bodyAsText().contains("isSample"))
        assertFalse(wrongToken.bodyAsText().contains("mastheadName"))
        assertFalse(root.resolve("sources.json").exists())
        assertFalse(File(root, "editions").exists())
    }

    @Test
    fun setToken_acceptsThatBearer() = testApplication {
        val root = Files.createTempDirectory("matutine-set-token").toFile()
        application {
            installTestDocuments(resolveSharedToken("lan-secret"), DataDirectoryStore(root.absolutePath))
            module()
        }
        val accepted = client.get("/editions/current") {
            header("Authorization", "Bearer lan-secret")
        }
        assertEquals(HttpStatusCode.OK, accepted.status)
        assertTrue(decodeEdition(accepted.bodyAsText()).isSample)
    }

    @Test
    fun absentSourceList_returnsTheServerSampleAndDoesNotWriteTheList() = testApplication {
        val root = Files.createTempDirectory("matutine-sample").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val response = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        val edition = decodeEdition(response.bodyAsText())
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(edition.isSample)
        assertTrue(EditionTranscript.render(edition).contains(EditionTranscript.SAMPLE))
        assertNull(store.readSourceList())
        assertFalse(root.resolve("sources.json").exists())
        assertTrue(root.resolve("editions/${edition.dayKey}-morning.json").exists())
        val again = decodeEdition(
            client.get("/editions/current") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )
        assertEquals(edition.id, again.id)
        assertEquals(edition.revision, again.revision)
    }

    @Test
    fun putEditionById_persistsLightEdit() = testApplication {
        val root = Files.createTempDirectory("matutine-put").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val day = todayLocalDate()
        val morning = Edition(
            id = "morning-${day.toDayKey()}",
            revision = 4,
            dayKey = day.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Kept date",
            isSample = false,
            briefing = "Kept by hand",
            stories = emptyList(),
            events = listOf(hu.toliver.matutine.edition.EditionEvent("Standup", "09:00")),
            tasks = emptyList(),
        )
        store.saveMorningEdition(morning)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val edited = morning.copy(
            events = listOf(hu.toliver.matutine.edition.EditionEvent("Daily sync", "09:00")),
        )
        val response = client.put("/editions/by-id") {
            header("Authorization", "Bearer matutine-demo")
            setBody(encodeEdition(edited))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val saved = decodeEdition(response.bodyAsText())
        assertEquals("Daily sync", saved.events.first().title)
        assertEquals(morning.revision + 1, saved.revision)
        assertEquals(morning.dayKey, saved.dayKey)
        val reloaded = decodeEdition(
            client.get("/editions/current") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )
        assertEquals("Daily sync", reloaded.events.first().title)
    }

    @Test
    fun webSavedLineIsWhatThePhoneRemoteRepositoryReturns() = testApplication {
        val root = Files.createTempDirectory("matutine-phone-load").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val day = todayLocalDate()
        val morning = Edition(
            id = "morning-${day.toDayKey()}",
            revision = 4,
            dayKey = day.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Kept date",
            isSample = false,
            briefing = "Kept by hand",
            stories = emptyList(),
            events = listOf(hu.toliver.matutine.edition.EditionEvent("Standup", "09:00")),
            tasks = emptyList(),
        )
        store.saveMorningEdition(morning)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val edited = morning.copy(
            events = listOf(hu.toliver.matutine.edition.EditionEvent("Daily sync", "09:00")),
        )
        val saved = client.put("/editions/by-id") {
            header("Authorization", "Bearer matutine-demo")
            setBody(encodeEdition(edited))
        }
        assertEquals(HttpStatusCode.OK, saved.status)
        val savedEdition = decodeEdition(saved.bodyAsText())

        val phoneStore = CountingEditionStore()
        val phoneLocal = CountingLocalRepository()
        val transport = RecordingTransport(client)
        val phone = RemoteEditionRepository(
            local = phoneLocal,
            store = phoneStore,
            link = ServerLink(baseUrl = "http://192.168.0.5:8080", token = "matutine-demo"),
            transport = transport,
            writesEditions = false,
        )

        val loaded = phone.loadCurrentMorningEdition().getOrThrow()

        assertEquals(savedEdition, loaded)
        assertEquals("Daily sync", loaded.events.first().title)
        assertEquals(morning.id, loaded.id)
        assertNull(phone.consumeLoadNotice())
        assertFalse(loaded.sourceNotes.any { it.contains("server") || it.contains("device") })
        assertEquals(0, phoneStore.morningWrites)
        assertEquals(0, phoneStore.sourceWrites)
        assertEquals(0, phoneStore.snapshotWrites)
        assertEquals(listOf("GET /editions/current"), transport.calls)
        assertEquals(0, phoneLocal.generateCalls)
        assertEquals(0, phoneLocal.extraCalls)
        assertEquals("", phone.savedGeminiKey())
    }

    @Test
    fun typewriterSaveIsWhatTheWebClientLoadsNext() = testApplication {
        val root = Files.createTempDirectory("matutine-web-load").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val day = todayLocalDate()
        val morning = Edition(
            id = "morning-${day.toDayKey()}",
            revision = 4,
            dayKey = day.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Kept date",
            isSample = false,
            briefing = "Kept by hand",
            stories = emptyList(),
            events = listOf(hu.toliver.matutine.edition.EditionEvent("Standup", "09:00")),
            tasks = emptyList(),
        )
        store.saveMorningEdition(morning)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }

        val desktopStore = CountingEditionStore()
        val desktopLocal = CountingLocalRepository()
        val transport = RecordingTransport(client)
        val desktop = RemoteEditionRepository(
            local = desktopLocal,
            store = desktopStore,
            link = ServerLink(baseUrl = "http://192.168.0.5:8080", token = "matutine-demo"),
            transport = transport,
            writesEditions = true,
        )
        val saved = desktop.updateMorningEdition(
            morning.copy(briefing = "Typed on the desktop."),
        ).getOrThrow()

        val loaded = decodeEdition(
            client.get("/editions/current") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )

        assertEquals(saved, loaded)
        assertEquals("Typed on the desktop.", loaded.briefing)
        assertEquals(morning.id, loaded.id)
        assertEquals(morning.revision + 1, loaded.revision)
        assertNull(desktop.consumeLoadNotice())
        assertFalse(loaded.sourceNotes.any { it.contains("server") || it.contains("device") })
        assertEquals(0, desktopStore.morningWrites)
        assertEquals(0, desktopStore.sourceWrites)
        assertEquals(0, desktopStore.snapshotWrites)
        assertEquals(listOf("PUT /editions/by-id"), transport.calls)
        assertEquals(0, desktopLocal.generateCalls)
        assertEquals(0, desktopLocal.extraCalls)
    }

    @Test
    fun putEdition_writesAnExtraWithoutReplacingTheMorning() = testApplication {
        val root = Files.createTempDirectory("matutine-extra-edit").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val day = todayLocalDate()
        val morning = Edition(
            id = "morning-${day.toDayKey()}",
            revision = 4,
            dayKey = day.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Kept date",
            isSample = false,
            briefing = "Morning stays",
            stories = emptyList(),
            events = emptyList(),
            tasks = emptyList(),
        )
        val extra = morning.copy(
            id = "extra-${day.toDayKey()}-1",
            revision = 1,
            role = EditionRole.extra,
            briefing = "Extra",
        )
        store.saveMorningEdition(morning)
        store.saveExtra(extra)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val response = client.put("/editions/by-id") {
            header("Authorization", "Bearer matutine-demo")
            setBody(encodeEdition(extra.copy(briefing = "Typed on the desktop")))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val saved = decodeEdition(response.bodyAsText())
        assertEquals(EditionRole.extra, saved.role)
        assertEquals("Typed on the desktop", saved.briefing)
        assertEquals(extra.revision + 1, saved.revision)
        val current = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals("Morning stays", decodeEdition(current.bodyAsText()).briefing)
        val listed = decodeEditionList(
            client.get("/editions") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )
        assertEquals("Typed on the desktop", listed.first { it.role == EditionRole.extra }.briefing)
    }

    @Test
    fun existingMorning_isReturnedUnchanged() = testApplication {
        val root = Files.createTempDirectory("matutine-kept").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val day = todayLocalDate()
        val morning = Edition(
            id = "morning-${day.toDayKey()}",
            revision = 4,
            dayKey = day.toDayKey(),
            role = EditionRole.morning,
            mastheadName = "Matutine",
            dateLine = "Kept date",
            isSample = false,
            briefing = "Kept by hand",
            stories = emptyList(),
            events = emptyList(),
            tasks = emptyList(),
        )
        store.saveMorningEdition(morning)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val response = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        val edition = decodeEdition(response.bodyAsText())
        assertEquals(morning, edition)
        assertEquals(morning, store.loadMorningEdition(day.toDayKey()))
    }

    @Test
    fun documents_areFilesUnderTheDataDirectory() {
        val root = Files.createTempDirectory("matutine-docs").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSettings(ReaderSettings())
        store.writeSourceList(SourceList(id = "sources", revision = 1))
        store.writeCalendarSnapshot(CalendarSnapshot())
        val day = todayLocalDate()
        store.saveMorningEdition(
            Edition(
                id = "morning-${day.toDayKey()}",
                revision = 1,
                dayKey = day.toDayKey(),
                role = EditionRole.morning,
                mastheadName = "Matutine",
                dateLine = "Date",
                isSample = false,
                briefing = "Brief",
                stories = emptyList(),
                events = emptyList(),
                tasks = emptyList(),
            ),
        )
        assertTrue(root.resolve("settings.json").isFile)
        assertTrue(root.resolve("sources.json").isFile)
        assertTrue(root.resolve("calendar-snapshot.json").isFile)
        assertTrue(root.resolve("editions/${day.toDayKey()}-morning.json").isFile)
    }

    @Test
    fun blankGenerationTime_isSevenInTheProcessZone() {
        assertEquals(parseNotificationTime(DEFAULT_NOTIFICATION_TIME), resolveGenerationTime(null))
        assertEquals(parseNotificationTime(DEFAULT_NOTIFICATION_TIME), resolveGenerationTime("  "))
        assertNull(resolveGenerationTime("morning"))
        assertEquals(TimeZone.of(KIRITIMATI), resolveServerTimeZone(KIRITIMATI))
        assertEquals(TimeZone.currentSystemDefault(), resolveServerTimeZone("  "))
    }

    @Test
    fun dueMinute_absentList_insertsTheGeneratorDayKey() = runBlocking {
        val root = Files.createTempDirectory("matutine-due").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val clock = morningClock(store, DUE)
        clock.tick()
        val edition = decodeEdition(morningFile(root).readText())
        val zone = resolveServerTimeZone(KIRITIMATI)
        assertEquals(DUE.toLocalDateTime(zone).date.toDayKey(), edition.dayKey)
        assertEquals("2026-11-11", edition.dayKey)
        assertEquals("sample-2026-11-11", edition.id)
        assertTrue(edition.isSample)
        assertNull(store.readSourceList())
    }

    @Test
    fun existingMorning_isNotReplacedWhenTheClockFires() = runBlocking {
        val root = Files.createTempDirectory("matutine-keep-clock").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        val dayKey = DUE.toLocalDateTime(resolveServerTimeZone(KIRITIMATI)).date.toDayKey()
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        store.saveMorningEdition(
            Edition(
                id = "morning-$dayKey",
                revision = 4,
                dayKey = dayKey,
                role = EditionRole.morning,
                mastheadName = "Matutine",
                dateLine = "Kept date",
                isSample = false,
                briefing = "Kept by hand",
                stories = emptyList(),
                events = emptyList(),
                tasks = emptyList(),
            ),
        )
        val before = morningFile(root).readText()
        var reads = 0
        val clock = morningClock(store, DUE, readFeed = {
            reads += 1
            PERSONAL_RSS
        })
        clock.tick()
        assertEquals(0, reads)
        assertEquals(before, morningFile(root).readText())
        assertEquals("Kept by hand", store.loadMorningEdition(dayKey)?.briefing)
    }

    @Test
    fun secondFire_doesNotWriteOrReadSources() = runBlocking {
        val root = Files.createTempDirectory("matutine-second").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        var reads = 0
        val clock = morningClock(store, DUE, readFeed = {
            reads += 1
            PERSONAL_RSS
        })
        clock.tick()
        val written = morningFile(root).readText()
        assertEquals(1, reads)
        clock.tick()
        assertEquals(1, reads)
        assertEquals(written, morningFile(root).readText())
    }

    @Test
    fun beforeTheMinute_doesNotInsert() = runBlocking {
        val root = Files.createTempDirectory("matutine-before").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        morningClock(store, BEFORE).tick()
        assertFalse(morningFile(root).exists())
    }

    @Test
    fun afterTheMinute_doesNotCatchUp() = runBlocking {
        val root = Files.createTempDirectory("matutine-after").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        morningClock(store, AFTER).tick()
        assertFalse(morningFile(root).exists())
    }

    @Test
    fun emptyOrUnreadableList_leavesTheStoreUnchanged() = runBlocking {
        listOf(SourceList(), SourceList(feeds = listOf("https://example.com/bad.xml"))).forEach { list ->
            val root = Files.createTempDirectory("matutine-bad-list").toFile()
            val store = DataDirectoryStore(root.absolutePath)
            store.writeSourceList(list)
            val before = root.resolve("sources.json").readText()
            morningClock(store, DUE, readFeed = { error(FEED_DIDNT_LOAD) }).tick()
            assertFalse(morningFile(root).exists())
            assertEquals(before, root.resolve("sources.json").readText())
        }
    }

    @Test
    fun geminiKey_isUsedInMemoryAndNotWritten() = runBlocking {
        val root = Files.createTempDirectory("matutine-key").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSettings(ReaderSettings(topics = listOf("ports")))
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        var seen = ""
        val clock = morningClock(
            store,
            DUE,
            geminiKey = "server-key",
            readFeed = { PERSONAL_RSS },
            summarize = { _, key ->
                seen = key
                "From the model."
            },
        )
        clock.tick()
        assertEquals("server-key", seen)
        assertEquals("From the model.", store.loadMorningEdition("2026-11-11")?.briefing)
        val settings = decodeReaderSettings(root.resolve("settings.json").readText())
        assertEquals("", settings.geminiKey)
        assertEquals(listOf("ports"), settings.topics)
        assertFalse(root.resolve("settings.json").readText().contains("server-key"))
        assertTrue(GEMINI_GENERATE_URL.contains("gemini-flash-lite-latest"))
    }

    @Test
    fun failedGeminiCall_keepsTheExtractiveBriefingOnTheServer() = runBlocking {
        val root = Files.createTempDirectory("matutine-key-fail").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        var calls = 0
        val clock = morningClock(
            store,
            DUE,
            geminiKey = "server-key",
            readFeed = { PERSONAL_RSS },
            summarize = { _, _ ->
                calls += 1
                error("summarizer_unavailable")
            },
        )
        clock.tick()
        val edition = requireNotNull(store.loadMorningEdition("2026-11-11"))
        assertEquals(1, calls)
        assertTrue(edition.briefing.endsWith("Summary assembled from headlines."))
    }

    @Test
    fun stoppedProcess_doesNotInsert() = runBlocking {
        val root = Files.createTempDirectory("matutine-stopped").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        morningClock(store, DUE)
        assertFalse(morningFile(root).exists())
    }

    @Test
    fun badFeed_keepsThePreviousSourceList() = testApplication {
        val root = Files.createTempDirectory("matutine-bad-feed").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/good.xml")))
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val before = root.resolve("sources.json").readText()
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(encodeSourceList(SourceList(feeds = listOf("https://example.com/bad.xml"))))
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(FEED_DIDNT_LOAD, response.bodyAsText())
        assertEquals(before, root.resolve("sources.json").readText())
    }

    @Test
    fun putSources_createsTheListWhenAbsent() = testApplication {
        val root = Files.createTempDirectory("matutine-create-list").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { DUE },
                readFeed = { PERSONAL_RSS },
            )
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(encodeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml"))))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(root.resolve("sources.json").exists())
    }

    @Test
    fun putSources_keepsEveryFeedTheCalendarAndTheCalDavAccount() = testApplication {
        val root = Files.createTempDirectory("matutine-two-feeds").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/old.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )
        store.writeCalDavAccount(CalDavAccount("https://cal.example/dav", "o", "secret"))
        val caldavBefore = root.resolve("caldav.json").readText()
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { BEFORE },
                readFeed = { url ->
                    if (url.endsWith("old.xml")) error("refetched")
                    PERSONAL_RSS
                },
            )
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                encodeSourceList(
                    SourceList(
                        feeds = listOf("https://example.com/old.xml", "https://example.com/rss.xml", "  "),
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val list = decodeSourceList(response.bodyAsText())
        assertEquals(listOf("https://example.com/old.xml", "https://example.com/rss.xml"), list.feeds)
        assertEquals(listOf("https://example.com/cal.ics"), list.calendars)
        assertEquals(caldavBefore, root.resolve("caldav.json").readText())
    }

    @Test
    fun putSources_badSecondFeedKeepsTheSavedList() = testApplication {
        val root = Files.createTempDirectory("matutine-bad-second").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/old.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )
        store.writeCalDavAccount(CalDavAccount("https://cal.example/dav", "o", "secret"))
        val sourcesBefore = root.resolve("sources.json").readText()
        val caldavBefore = root.resolve("caldav.json").readText()
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { BEFORE },
                readFeed = { url ->
                    if (url.contains("bad")) "<html></html>" else error("refetched")
                },
            )
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                encodeSourceList(
                    SourceList(feeds = listOf("https://example.com/old.xml", "https://example.com/bad.xml")),
                ),
            )
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(FEED_DIDNT_LOAD, response.bodyAsText())
        assertEquals(sourcesBefore, root.resolve("sources.json").readText())
        assertEquals(caldavBefore, root.resolve("caldav.json").readText())
    }

    @Test
    fun putSources_emptyFeedsStayEmptyAndDoNotSample() = testApplication {
        val root = Files.createTempDirectory("matutine-empty-feeds").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/old.xml"),
                calendars = listOf("https://example.com/cal.ics"),
            ),
        )
        store.writeCalDavAccount(CalDavAccount("https://cal.example/dav", "o", "secret"))
        val caldavBefore = root.resolve("caldav.json").readText()
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(encodeSourceList(SourceList(feeds = emptyList())))
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val list = decodeSourceList(response.bodyAsText())
        assertEquals(emptyList(), list.feeds)
        assertEquals(listOf("https://example.com/cal.ics"), list.calendars)
        val current = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.NotFound, current.status)
        assertEquals(MORNING_EDITION_NOT_READY, current.bodyAsText())
        assertFalse(root.resolve("editions").exists())
        assertEquals(caldavBefore, root.resolve("caldav.json").readText())
        assertEquals(emptyList(), store.readSourceList()?.feeds)
    }

    @Test
    fun getSources_readsAPlainListAndReturnsEntries() = testApplication {
        val root = Files.createTempDirectory("matutine-plain-get").toFile()
        val legacy = """{"id":"sources","revision":4,"feeds":["https://example.com/rss.xml"],"calendars":["https://example.com/cal.ics"]}"""
        root.resolve("sources.json").writeText(legacy)
        application {
            installTestDocuments("matutine-demo", DataDirectoryStore(root.absolutePath))
            module()
        }
        val response = client.get("/sources") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("\"address\""))
        val list = decodeSourceList(body)
        assertEquals(
            listOf(SourceEntry("https://example.com/rss.xml")),
            list.feedEntries,
        )
        assertEquals(
            listOf(SourceEntry("https://example.com/cal.ics")),
            list.calendarEntries,
        )
        assertEquals(SourceWeight.Normal, list.feedEntries.single().weight)
        assertTrue(list.feedEntries.single().on)
        assertEquals(legacy, root.resolve("sources.json").readText())
    }

    @Test
    fun putSources_plainListKeepsStoredFieldsAndWritesEntries() = testApplication {
        val root = Files.createTempDirectory("matutine-plain-put").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/rss.xml"),
                feedEntries = listOf(
                    SourceEntry(
                        address = "https://example.com/rss.xml",
                        name = "Wire",
                        weight = SourceWeight.Less,
                        on = false,
                    ),
                ),
                calendars = listOf("https://example.com/cal.ics"),
                calendarEntries = listOf(
                    SourceEntry(
                        address = "https://example.com/cal.ics",
                        name = "Desk",
                        weight = SourceWeight.More,
                        on = true,
                    ),
                ),
            ),
        )
        store.writeCalDavAccount(CalDavAccount("https://cal.example/dav", "o", "secret"))
        val caldavBefore = root.resolve("caldav.json").readText()
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { BEFORE },
                readFeed = { url ->
                    when {
                        url.endsWith("atom.xml") -> PERSONAL_RSS
                        url.endsWith("cal.ics") -> "BEGIN:VCALENDAR"
                        else -> error("refetched")
                    }
                },
            )
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                """{"feeds":["https://example.com/rss.xml","https://example.com/atom.xml"],"calendars":["https://example.com/cal.ics"]}""",
            )
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("\"address\""))
        val list = decodeSourceList(body)
        assertEquals(
            listOf(
                SourceEntry(
                    address = "https://example.com/rss.xml",
                    name = "Wire",
                    weight = SourceWeight.Less,
                    on = false,
                ),
                SourceEntry("https://example.com/atom.xml"),
            ),
            list.feedEntries,
        )
        assertEquals(
            SourceEntry(
                address = "https://example.com/cal.ics",
                name = "Desk",
                weight = SourceWeight.More,
                on = true,
            ),
            list.calendarEntries.single(),
        )
        assertEquals(list, decodeSourceList(root.resolve("sources.json").readText()))
        assertTrue(root.resolve("sources.json").readText().contains("\"address\""))
        assertEquals(caldavBefore, root.resolve("caldav.json").readText())
    }

    @Test
    fun putSources_writesNameWeightAndSwitch() = testApplication {
        val root = Files.createTempDirectory("matutine-entry-put").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/rss.xml"),
                feedEntries = listOf(SourceEntry("https://example.com/rss.xml", name = "Wire")),
                calendars = listOf("https://example.com/cal.ics"),
                calendarEntries = listOf(SourceEntry("https://example.com/cal.ics", name = "Desk")),
            ),
        )
        store.writeCalDavAccount(CalDavAccount("https://cal.example/dav", "o", "secret"))
        val caldavBefore = root.resolve("caldav.json").readText()
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { BEFORE },
                readFeed = { url ->
                    if (url.endsWith("cal.ics")) "BEGIN:VCALENDAR" else error("refetched")
                },
            )
            module()
        }
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                """{"feeds":[{"address":" https://example.com/rss.xml ","name":" Markets ","weight":"More","on":true}],"calendars":[{"address":"https://example.com/cal.ics","name":"Home","weight":"Less","on":false}]}""",
            )
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val list = decodeSourceList(response.bodyAsText())
        assertEquals(
            SourceEntry(
                address = "https://example.com/rss.xml",
                name = "Markets",
                weight = SourceWeight.More,
                on = true,
            ),
            list.feedEntries.single(),
        )
        assertEquals(
            SourceEntry(
                address = "https://example.com/cal.ics",
                name = "Home",
                weight = SourceWeight.Less,
                on = false,
            ),
            list.calendarEntries.single(),
        )
        assertEquals(3, list.revision)
        assertEquals(list, decodeSourceList(root.resolve("sources.json").readText()))
        assertEquals(caldavBefore, root.resolve("caldav.json").readText())
    }

    @Test
    fun putSources_badEntryKeepsStoredFields() = testApplication {
        val root = Files.createTempDirectory("matutine-bad-entry").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(
            SourceList(
                id = "sources",
                revision = 2,
                feeds = listOf("https://example.com/rss.xml"),
                feedEntries = listOf(
                    SourceEntry(
                        address = "https://example.com/rss.xml",
                        name = "Wire",
                        weight = SourceWeight.Less,
                        on = false,
                    ),
                ),
            ),
        )
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { BEFORE },
                readFeed = { "<html></html>" },
            )
            module()
        }
        val before = root.resolve("sources.json").readText()
        val response = client.put("/sources") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                encodeSourceList(
                    SourceList(
                        feeds = listOf("https://example.com/rss.xml", "https://example.com/bad.xml"),
                        feedEntries = listOf(
                            SourceEntry(
                                address = "https://example.com/rss.xml",
                                name = "Changed",
                                weight = SourceWeight.More,
                                on = true,
                            ),
                            SourceEntry("https://example.com/bad.xml", name = "Nope"),
                        ),
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(FEED_DIDNT_LOAD, response.bodyAsText())
        assertEquals(before, root.resolve("sources.json").readText())
    }

    @Test
    fun regenerateFromAdmin_buildsAPersonalEdition() = testApplication {
        val root = Files.createTempDirectory("matutine-regenerate").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        store.writeSettings(ReaderSettings(topics = listOf("Technology", "Markets")))
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { DUE },
                readFeed = { PERSONAL_RSS },
            )
            module()
        }
        val response = client.post("/editions/morning/regenerate") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val edition = decodeEdition(response.bodyAsText())
        assertFalse(edition.isSample)
        assertFalse(EditionTranscript.render(edition).contains(EditionTranscript.SAMPLE))
        assertTrue(edition.briefing.contains("Summary assembled from headlines."))
        assertEquals(StoryRank.lead, edition.stories.first().rank)
    }

    @Test
    fun postEditions_insertsAnExtraAndLeavesTheMorning() = testApplication {
        val root = Files.createTempDirectory("matutine-extra").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { DUE },
                readFeed = { PERSONAL_RSS },
            )
            module()
        }
        val morningResponse = client.post("/editions/morning/regenerate") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, morningResponse.status)
        val morning = decodeEdition(morningResponse.bodyAsText())
        val sourcesBefore = root.resolve("sources.json").readText()

        val extraResponse = client.post("/editions") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, extraResponse.status)
        val extra = decodeEdition(extraResponse.bodyAsText())
        assertEquals(EditionRole.extra, extra.role)
        assertEquals(morning.dayKey, extra.dayKey)

        val current = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(morning, decodeEdition(current.bodyAsText()))
        val listed = decodeEditionList(
            client.get("/editions") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )
        assertEquals(listOf(morning.id, extra.id), listed.map { it.id })
        assertEquals(sourcesBefore, root.resolve("sources.json").readText())
        assertFalse(root.resolve("calendar-snapshot.json").exists())
    }

    @Test
    fun processConfig_roundTripsThroughAdminApi() = testApplication {
        val root = Files.createTempDirectory("matutine-process").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        application {
            installTestDocuments("matutine-demo", store)
            module()
        }
        val body = encodeServerProcessConfig(
            ServerProcessConfig(
                sharedToken = "lan-secret",
                timezone = KIRITIMATI,
                generationTime = "08:15",
                aiProvider = DEFAULT_AI_PROVIDER,
            ),
        )
        val put = client.put("/process") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(body)
        }
        assertEquals(HttpStatusCode.OK, put.status)
        val get = client.get("/process") {
            header("Authorization", "Bearer lan-secret")
        }
        assertEquals(HttpStatusCode.OK, get.status)
        val config = hu.toliver.matutine.edition.decodeServerProcessConfig(get.bodyAsText())
        assertEquals("lan-secret", config.sharedToken)
        assertEquals(KIRITIMATI, config.timezone)
        assertEquals("08:15", config.generationTime)
    }

    @Test
    fun runningServer_insertsOnTheGenerationMinute() = testApplication {
        val root = Files.createTempDirectory("matutine-running").toFile()
        val store = DataDirectoryStore(root.absolutePath)
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = resolveServerTimeZone(KIRITIMATI),
                generationTime = "04:00",
                clock = { DUE },
            )
            module()
        }
        startApplication()
        val file = morningFile(root)
        val deadline = System.nanoTime() + 3_000_000_000L
        while (!file.exists() && System.nanoTime() < deadline) {
            delay(20)
        }
        assertTrue(file.exists())
        val edition = decodeEdition(file.readText())
        assertEquals("2026-11-11", edition.dayKey)
        val response = client.get("/editions/current") {
            header("Authorization", "Bearer matutine-demo")
        }
        val served = decodeEdition(response.bodyAsText())
        assertEquals(edition, served)
        assertEquals(1, served.revision)
    }

    @Test
    fun settingsRoute_migratesLegacyDayLinesAndPreservesManyOwnTopicsWithEmptyDayLines() = testApplication {
        val root = Files.createTempDirectory("matutine-settings-daylines").toFile()
        val settingsFile = root.resolve("settings.json")
        val legacyJson = """{"topics":["Technology","bike","Dentist at three"],"geminiKey":""}"""
        settingsFile.writeText(legacyJson)
        val store = DataDirectoryStore(root.absolutePath)
        store.writeSourceList(SourceList(feeds = listOf("https://example.com/rss.xml")))
        application {
            installTestDocuments("matutine-demo", store)
            installServerClock(
                zone = TimeZone.UTC,
                generationTime = "07:00",
                clock = { DUE },
                readFeed = { PERSONAL_RSS },
            )
            module()
        }

        val initialGet = client.get("/settings") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, initialGet.status)
        val initialSettings = decodeReaderSettings(initialGet.bodyAsText())
        assertEquals(listOf("Technology", "bike", "Dentist at three"), initialSettings.topics)
        assertEquals(listOf("Dentist at three"), initialSettings.dayLines)
        assertEquals(legacyJson, settingsFile.readText())

        val putManyOwnEmptyDayLines = client.put("/settings") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                hu.toliver.matutine.edition.encodeReaderSettings(
                    ReaderSettings(
                        topics = listOf("Technology", "bike", "Rust"),
                        dayLines = emptyList(),
                        geminiKey = "",
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.OK, putManyOwnEmptyDayLines.status)
        assertTrue(settingsFile.readText().contains(""""dayLines":[]"""))

        val reloadedEmptyDayLines = decodeReaderSettings(
            client.get("/settings") {
                header("Authorization", "Bearer matutine-demo")
            }.bodyAsText(),
        )
        assertEquals(listOf("Technology", "bike", "Rust"), reloadedEmptyDayLines.topics)
        assertEquals(emptyList(), reloadedEmptyDayLines.dayLines)

        val putSeparated = client.put("/settings") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody(
                hu.toliver.matutine.edition.encodeReaderSettings(
                    ReaderSettings(
                        topics = listOf("bike", "ports", "Dentist at three"),
                        dayLines = listOf("Dentist at three"),
                        geminiKey = "",
                    ),
                ),
            )
        }
        assertEquals(HttpStatusCode.OK, putSeparated.status)
        val separated = decodeReaderSettings(putSeparated.bodyAsText())
        assertEquals(listOf("bike", "ports", "Dentist at three"), separated.topics)
        assertEquals(listOf("Dentist at three"), separated.dayLines)

        val regenerated = client.post("/editions/morning/regenerate") {
            header("Authorization", "Bearer matutine-demo")
        }
        assertEquals(HttpStatusCode.OK, regenerated.status)
        val afterRegen = decodeReaderSettings(settingsFile.readText())
        assertEquals(listOf("Dentist at three"), afterRegen.dayLines)

        val legacyPut = client.put("/settings") {
            header("Authorization", "Bearer matutine-demo")
            header("Content-Type", "application/json")
            setBody("""{"topics":["Science","chess","Pick up parcel"],"geminiKey":""}""")
        }
        assertEquals(HttpStatusCode.OK, legacyPut.status)
        val afterLegacyPut = decodeReaderSettings(legacyPut.bodyAsText())
        assertEquals(listOf("Science", "chess", "Pick up parcel"), afterLegacyPut.topics)
        assertEquals(listOf("Pick up parcel"), afterLegacyPut.dayLines)
        assertTrue(settingsFile.readText().contains(""""dayLines":["Pick up parcel"]"""))
    }
}

private const val KIRITIMATI = "Pacific/Kiritimati"
private val DUE: Instant = Instant.parse("2026-11-10T14:00:00Z")
private val BEFORE: Instant = Instant.parse("2026-11-10T13:59:00Z")
private val AFTER: Instant = Instant.parse("2026-11-10T14:01:00Z")

private const val PERSONAL_RSS = """
<?xml version="1.0"?>
<rss version="2.0">
  <channel>
    <title>Personal Wire</title>
    <item>
      <title>Markets open higher</title>
      <link>https://example.com/lead</link>
      <description>Traders watched the open.</description>
    </item>
  </channel>
</rss>
"""

private fun morningFile(root: File): File = root.resolve("editions/2026-11-11-morning.json")

private fun morningClock(
    store: EditionStore,
    instant: Instant,
    geminiKey: String = "",
    readFeed: suspend (String) -> String = { error(FEED_DIDNT_LOAD) },
    summarize: suspend (List<EditionStory>, String) -> String = { _, _ -> error("summarizer_unavailable") },
): ServerMorningClock {
    val zone = resolveServerTimeZone(KIRITIMATI)
    val (hour, minute) = requireNotNull(resolveGenerationTime("04:00"))
    val repository = serverEditionRepository(
        documents = store,
        zone = zone,
        clock = { instant },
        geminiKey = geminiKey,
        readFeed = readFeed,
        summarize = summarize,
    )
    return ServerMorningClock(
        zone = zone,
        hour = hour,
        minute = minute,
        clock = { instant },
        insert = { insertScheduledMorning(store, repository) },
    )
}

private class TouchingStore : EditionStore {
    var touches: Int = 0

    private fun touch(): Nothing {
        touches += 1
        error("store touched")
    }

    override fun readSourceList() = touch()
    override fun writeSourceList(sourceList: SourceList) = touch()
    override fun readSettings() = touch()
    override fun writeSettings(settings: ReaderSettings) = touch()
    override fun loadMorningEdition(dayKey: String) = touch()
    override fun saveMorningEdition(edition: Edition) = touch()
    override fun loadExtras(dayKey: String) = touch()
    override fun saveExtra(edition: Edition) = touch()
    override fun readCalendarSnapshot() = touch()
    override fun writeCalendarSnapshot(snapshot: CalendarSnapshot) = touch()
    override fun readCalDavAccount() = touch()
    override fun writeCalDavAccount(account: hu.toliver.matutine.edition.CalDavAccount) = touch()
    override fun readProcessConfig(): hu.toliver.matutine.edition.ServerProcessConfig? = null

    override fun writeProcessConfig(config: hu.toliver.matutine.edition.ServerProcessConfig) = touch()
}

private class RecordingTransport(
    private val client: HttpClient,
) : RemoteEditionTransport {
    val calls = mutableListOf<String>()

    override suspend fun exchange(method: String, path: String, token: String, body: String?): RemoteHttpResult {
        calls += "$method $path"
        val response = client.request(path) {
            this.method = HttpMethod.parse(method)
            header("Authorization", "Bearer $token")
            if (body != null) setBody(body)
        }
        return RemoteHttpResult(response.status.value, response.bodyAsText())
    }
}

private class CountingEditionStore : EditionStore {
    var morningWrites = 0
    var sourceWrites = 0
    var snapshotWrites = 0

    override fun readSourceList(): SourceList? = null
    override fun writeSourceList(sourceList: SourceList) {
        sourceWrites += 1
    }
    override fun readSettings(): ReaderSettings? = null
    override fun writeSettings(settings: ReaderSettings) = Unit
    override fun loadMorningEdition(dayKey: String): Edition? = null
    override fun saveMorningEdition(edition: Edition) {
        morningWrites += 1
    }
    override fun loadExtras(dayKey: String): List<Edition> = emptyList()
    override fun saveExtra(edition: Edition) = Unit
    override fun readCalendarSnapshot(): CalendarSnapshot? = null
    override fun writeCalendarSnapshot(snapshot: CalendarSnapshot) {
        snapshotWrites += 1
    }
    override fun readCalDavAccount(): CalDavAccount? = null
    override fun writeCalDavAccount(account: CalDavAccount) = Unit
    override fun readProcessConfig(): ServerProcessConfig? = null
    override fun writeProcessConfig(config: ServerProcessConfig) = Unit
}

private class CountingLocalRepository : EditionRepository {
    var generateCalls = 0
    var extraCalls = 0

    override suspend fun loadCurrentMorningEdition(): Result<Edition> =
        Result.failure(IllegalStateException("local load is not used"))

    override suspend fun retrySample(): Result<Edition> =
        Result.failure(IllegalStateException("no sample"))

    override fun savedFeedUrls(): List<String> = emptyList()
    override suspend fun saveFeedUrl(url: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveFeedUrls(urls: List<String>): Result<Unit> = Result.success(Unit)
    override fun savedCalendarUrls(): List<String> = emptyList()
    override suspend fun saveCalendarUrl(url: String): Result<Unit> = Result.success(Unit)
    override suspend fun saveCalendarUrls(urls: List<String>): Result<Unit> = Result.success(Unit)
    override fun savedCalDavAccount(): CalDavAccount? = null
    override suspend fun saveCalDavAccount(url: String, username: String, password: String): Result<Unit> =
        Result.success(Unit)
    override fun savedTopics(): List<String> = emptyList()
    override fun saveTopics(topics: List<String>) = Unit
    override fun savedNotificationTime(): String = DEFAULT_NOTIFICATION_TIME
    override fun saveNotificationTime(time: String): Result<Unit> = Result.success(Unit)
    override fun savedNotificationBody(): String = ""
    override fun saveNotificationBody(body: String): Result<Unit> = Result.success(Unit)
    override fun savedEditionTheme(): String = ""
    override fun saveEditionTheme(themeId: String): Result<Unit> = Result.success(Unit)
    override fun savedEditionLayout(): String = ""
    override fun saveEditionLayout(layoutId: String): Result<Unit> = Result.success(Unit)
    override fun savedGeminiKey(): String = ""
    override fun saveGeminiKey(key: String): Result<Unit> = Result.success(Unit)
    override suspend fun generateToday(): Result<Edition> {
        generateCalls += 1
        return Result.failure(IllegalStateException("local generate"))
    }
    override suspend fun newEditionNow(): Result<Edition> {
        extraCalls += 1
        return Result.failure(IllegalStateException("local extra"))
    }
    override suspend fun loadSameDayExtras(): List<Edition> = emptyList()
    override suspend fun updateMorningEdition(edition: Edition): Result<Edition> =
        Result.failure(IllegalStateException("local edit"))
    override suspend fun updateExtra(edition: Edition): Result<Edition> =
        Result.failure(IllegalStateException("local edit"))
}
