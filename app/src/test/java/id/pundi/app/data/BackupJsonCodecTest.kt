package id.pundi.app.data

import id.pundi.app.model.Goal
import id.pundi.app.model.PlanFrequency
import id.pundi.app.model.PresetIcon
import id.pundi.app.model.PresetTint
import id.pundi.app.model.ReminderItem
import id.pundi.app.model.SavingTransaction
import id.pundi.app.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupJsonCodecTest {
    @Test
    fun encodeAndDecode_roundTripsAllEntitiesCleanly() {
        val sampleHash = "a".repeat(64)
        val goals = listOf(
            Goal(
                id = "goal-1",
                name = "Kamera Mirrorless",
                targetAmount = 5_000_000L,
                planAmount = 25_000L,
                planFrequency = PlanFrequency.DAILY,
                imagePath = "/tmp/local_only.jpg",
                imageHash = sampleHash,
                presetIcon = PresetIcon.CAMERA,
                presetTint = PresetTint.SAGE,
                createdAt = 1_700_000_000_000L,
                updatedAt = 1_700_000_050_000L,
                deletedAt = null,
                completedAt = null,
                isArchivedCompleted = false,
            )
        )
        val txs = listOf(
            SavingTransaction(
                id = "tx-1",
                goalId = "goal-1",
                type = TransactionType.DEPOSIT,
                amount = 100_000L,
                note = "Setoran pertama",
                dateEpochDay = 20_500L,
                createdAt = 1_700_000_100_000L,
                updatedAt = 1_700_000_150_000L,
            )
        )
        val reminders = listOf(
            ReminderItem(
                id = "rem-1",
                goalId = "goal-1",
                title = "Nabung Kamera",
                message = "Sisihkan 25rb hari ini",
                hour = 19,
                minute = 30,
                repeatDays = setOf(1, 3, 5),
                isEnabled = true,
                requestCode = 12345,
                createdAt = 1_700_000_200_000L,
                updatedAt = 1_700_000_250_000L,
            )
        )

        val json = BackupJsonCodec.encode(goals, txs, reminders, exportedAt = 1_700_000_300_000L)
        val decoded = BackupJsonCodec.decode(json).getOrThrow()

        assertEquals(2, decoded.schemaVersion)
        assertEquals(1, decoded.goals.size)
        assertEquals("Kamera Mirrorless", decoded.goals.first().name)
        assertEquals(sampleHash, decoded.goals.first().imageHash)
        assertEquals(1_700_000_050_000L, decoded.goals.first().updatedAt)
        assertNull(decoded.goals.first().imagePath)
        assertEquals(1, decoded.transactions.size)
        assertEquals(100_000L, decoded.transactions.first().amount)
        assertEquals(1, decoded.reminders.size)
        assertEquals(setOf(1, 3, 5), decoded.reminders.first().repeatDays)
    }

    @Test
    fun decode_supportsSchemaVersion1BackwardsCompatibility() {
        val v1Json = """
            {
              "app": "Pundi",
              "schemaVersion": 1,
              "exportedAt": 1700000000000,
              "goals": [
                {
                  "id": "g1",
                  "name": "Dana Darurat",
                  "targetAmount": 1000000,
                  "planAmount": 10000,
                  "planFrequency": "DAILY",
                  "presetIcon": "EMERGENCY",
                  "presetTint": "SAGE",
                  "createdAt": 1700000000000,
                  "completedAt": null,
                  "isArchivedCompleted": false
                }
              ],
              "transactions": [],
              "reminders": []
            }
        """.trimIndent()

        val decoded = BackupJsonCodec.decode(v1Json).getOrThrow()
        assertEquals(1, decoded.schemaVersion)
        assertEquals("Dana Darurat", decoded.goals.first().name)
        assertEquals(1700000000000L, decoded.goals.first().updatedAt)
        assertNull(decoded.goals.first().deletedAt)
    }

    @Test
    fun decode_failsOnUnsupportedSchemaOrCorruptJson() {
        assertTrue(BackupJsonCodec.decode("{not-json}").isFailure)
        assertTrue(
            BackupJsonCodec.decode("""{"schemaVersion":99,"goals":[],"transactions":[]}""").isFailure
        )
    }
}
