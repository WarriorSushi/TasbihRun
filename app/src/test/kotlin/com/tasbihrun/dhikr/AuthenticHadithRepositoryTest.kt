package com.tasbihrun.dhikr

import com.tasbihrun.dhikr.domain.AuthenticHadithRepository
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.RunMode
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthenticHadithRepositoryTest {

    @Test
    fun allRunModes_returnAuthenticSahihAttributions() {
        for (mode in RunMode.entries) {
            val reminders = AuthenticHadithRepository.remindersForMode(mode)
            assertTrue("Expected non-empty reminders for $mode", reminders.isNotEmpty())
            for (r in reminders) {
                assertTrue(r.textEnglish.isNotBlank())
                assertTrue(
                    "Expected Sahih al-Bukhari or Sahih Muslim attribution, got: ${r.attribution}",
                    r.attribution.contains("Sahih al-Bukhari") || r.attribution.contains("Sahih Muslim")
                )
            }
        }
    }

    @Test
    fun allDhikrPhrases_haveClearMeaningAndAuthenticHadiths() {
        for (phrase in DhikrPhrase.entries) {
            assertTrue("Expected meaning for $phrase", phrase.englishMeaning.isNotBlank())
            assertTrue("Expected reflection for $phrase", phrase.reflection.isNotBlank())
            val reminders = AuthenticHadithRepository.remindersForPhrase(phrase)
            assertTrue("Expected authentic hadiths for $phrase", reminders.isNotEmpty())
            for (r in reminders) {
                assertTrue(
                    "Expected Sahih attribution for $phrase, got: ${r.attribution}",
                    r.attribution.contains("Sahih al-Bukhari") || r.attribution.contains("Sahih Muslim")
                )
            }
        }
    }
}
