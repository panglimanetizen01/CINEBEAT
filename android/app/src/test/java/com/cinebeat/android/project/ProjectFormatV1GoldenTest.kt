package com.cinebeat.android.project

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

class ProjectFormatV1GoldenTest {
    private fun golden() = javaClass.classLoader
        ?.getResourceAsStream("project-format-v1-golden.json")
        ?.bufferedReader()
        ?.use { JsonParser.parseReader(it).asJsonObject }
        ?: error("Missing project-format-v1-golden.json")

    @Test fun sharedValidGoldenVectorsDecodeOnAndroid() {
        val vectors = golden().getAsJsonArray("valid")
        assertTrue("golden suite must include valid projects", vectors.size() > 0)
        vectors.forEach { vector ->
            val item = vector.asJsonObject
            val project = ProjectFormatV1Json.decode(item.getAsJsonObject("project").toString())
            assertEquals(1, project.schemaVersion)
            assertTrue(project.projectId.isNotBlank())
            assertTrue(project.name.isNotBlank())
            val encoded = ProjectFormatV1Json.encode(project)
            val roundTripped = ProjectFormatV1Json.decode(encoded)
            assertEquals(
                "Model round-trip differs for shared vector ${item.get("id").asString}; " +
                    "expected=${project}; actual=${roundTripped}",
                project,
                roundTripped,
            )
            val expectedJson = item.getAsJsonObject("project")
            val actualJson = JsonParser.parseString(encoded).asJsonObject
            assertEquals(
                "Serialized JSON differs from shared vector ${item.get("id").asString}; " +
                    "expected=${expectedJson}; actual=${actualJson}",
                expectedJson,
                actualJson,
            )
        }
    }

    @Test fun sharedInvalidGoldenVectorsFailClosedOnAndroid() {
        val vectors = golden().getAsJsonArray("invalid")
        assertTrue("golden suite must include invalid projects", vectors.size() > 0)
        vectors.forEach { vector ->
            val item = vector.asJsonObject
            val project = item.getAsJsonObject("project")
            assertThrows("${item.get("id").asString} must be rejected", ProjectFormatException::class.java) {
                ProjectFormatV1Json.decode(project.toString())
            }
        }
    }

    @Test fun explicitV1MigrationIsDeterministicAndRejectsFutureVersions() {
        val valid = golden().getAsJsonArray("valid")[0].asJsonObject.getAsJsonObject("project")
        val first = ProjectFormatV1Json.migrateToV1(valid.toString())
        val second = ProjectFormatV1Json.migrateToV1(valid.toString())
        assertEquals(first, second)
        assertThrows(UnsupportedProjectVersionException::class.java) {
            ProjectFormatV1Json.migrateToV1("""{"schemaVersion":99}""")
        }
    }

    @Test fun encoderRejectsInvalidInMemoryModels() {
        val valid = ProjectFormatV1Json.decode(
            golden().getAsJsonArray("valid")[0].asJsonObject.getAsJsonObject("project").toString()
        )
        val invalid = valid.copy(analysis = ProjectAnalysisV1(bpm = 0.0))
        assertThrows(ProjectFormatException::class.java) {
            ProjectFormatV1Json.encode(invalid)
        }
    }

    @Test fun encoderPreservesAudioEvenWhenPresenceFlagIsUnset() {
        val full = golden().getAsJsonArray("valid")[1].asJsonObject.getAsJsonObject("project")
        val decoded = ProjectFormatV1Json.decode(full.toString())
        val withDefaultPresenceFlag = decoded.copy(audioWasPresent = false)
        val encoded = ProjectFormatV1Json.encode(withDefaultPresenceFlag)
        val json = JsonParser.parseString(encoded).asJsonObject
        assertTrue(json.has("audio"))
        assertEquals(decoded.audio, ProjectFormatV1Json.decode(encoded).audio)
    }

    @Test fun desktopGeneratedProjectIsDecodedAndSerializedByAndroid() {
        val desktopInterchangeDir = Path.of(System.getProperty("cinebeat.interchange.dir"))
        val androidInterchangeDir = Path.of(System.getProperty("cinebeat.android.interchange.output.dir"))
        val desktopFile = desktopInterchangeDir.resolve("desktop-generated-v1.json")
        val androidFile = androidInterchangeDir.resolve("android-generated-v1.json")
        assertTrue("Desktop-generated interchange file is missing: $desktopFile", Files.isRegularFile(desktopFile))

        val desktopJson = Files.readString(desktopFile)
        val androidProject = ProjectFormatV1Json.decode(desktopJson)
        val androidJson = ProjectFormatV1Json.encode(androidProject)
        val decodedAgain = ProjectFormatV1Json.decode(androidJson)
        assertEquals("Android must preserve the Desktop-generated project model", androidProject, decodedAgain)

        Files.createDirectories(androidInterchangeDir)
        Files.writeString(androidFile, androidJson)
    }
}
