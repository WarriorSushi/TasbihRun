package com.tasbihrun.dhikr.domain

import kotlin.math.abs

/**
 * Curated offline repository of verified, authentic Hadith reminders
 * exclusively from Sahih al-Bukhari and Sahih Muslim, paired thoughtfully
 * with every Sunnah Run Mode and every DhikrPhrase.
 */
class AuthenticHadithRepository {

    fun remindersForMode(mode: RunMode): List<HadithReminder> =
        Companion.remindersForMode(mode)

    fun remindersForPhrase(phrase: DhikrPhrase): List<HadithReminder> =
        Companion.remindersForPhrase(phrase)

    fun pickForCompletion(mode: RunMode, seedIndex: Int = 0): HadithReminder =
        Companion.pickForCompletion(mode, seedIndex)

    fun allReminders(): List<HadithReminder> =
        Companion.allReminders()

    companion object {
        private val subhanAllahReminders = listOf(
            HadithReminder(
                title = "Better Than a Servant",
                textEnglish = "“When you go to your bed, glorify Allah thirty-three times, praise Him thirty-three times, and magnify Him thirty-four times — that is better for you than a servant.”",
                attribution = "Sahih al-Bukhari 3705 · Sahih Muslim 2727",
                relatedMode = RunMode.TASBIH_FATIMAH,
                relatedPhrase = DhikrPhrase.SUBHANALLAH,
                virtueHighlight = "The nightly Sunnah gift taught to Fatimah (RA) & Ali (RA)"
            ),
            HadithReminder(
                title = "Fills the Heavens & Earth",
                textEnglish = "“‘SubhanAllah’ and ‘Alhamdulillah’ fill all that is between the heavens and the earth.”",
                attribution = "Sahih Muslim 223",
                relatedMode = RunMode.TASBIH_FATIMAH,
                relatedPhrase = DhikrPhrase.SUBHANALLAH,
                virtueHighlight = "Weighty in reward beyond measure"
            ),
            HadithReminder(
                title = "Most Beloved Words",
                textEnglish = "“The most beloved words to Allah are four: SubhanAllah, Alhamdulillah, La ilaha illallah, and Allahu Akbar. It does not harm you with which of them you begin.”",
                attribution = "Sahih Muslim 2137",
                relatedMode = RunMode.ENDLESS_SERENITY,
                relatedPhrase = DhikrPhrase.SUBHANALLAH,
                virtueHighlight = "Four pillars of daily remembrance"
            )
        )

        private val alhamdulillahReminders = listOf(
            HadithReminder(
                title = "Fills the Scale",
                textEnglish = "“Purification is half of faith, and ‘Alhamdulillah’ (all praise is for Allah) fills the Scale, and ‘SubhanAllah’ and ‘Alhamdulillah’ fill all that is between the heavens and the earth.”",
                attribution = "Sahih Muslim 223",
                relatedMode = RunMode.ALHAMDULILLAH_100,
                relatedPhrase = DhikrPhrase.ALHAMDULILLAH,
                virtueHighlight = "Gratitude that fills the Scale of good deeds"
            ),
            HadithReminder(
                title = "Pleasure of Allah",
                textEnglish = "“Indeed, Allah is pleased with His servant who eats a meal and praises Him for it, or takes a drink and praises Him for it.”",
                attribution = "Sahih Muslim 2734",
                relatedMode = RunMode.ALHAMDULILLAH_100,
                relatedPhrase = DhikrPhrase.ALHAMDULILLAH,
                virtueHighlight = "Simple everyday thankfulness earns His pleasure"
            ),
            HadithReminder(
                title = "After Every Prayer",
                textEnglish = "“Whoever glorifies Allah after every prayer thirty-three times, praises Allah thirty-three times, magnifies Allah thirty-three times, and completes the hundred saying ‘La ilaha illallah…’, his sins are forgiven even if like the foam of the sea.”",
                attribution = "Sahih Muslim 597",
                relatedMode = RunMode.TASBIH_FATIMAH,
                relatedPhrase = DhikrPhrase.ALHAMDULILLAH,
                virtueHighlight = "Completes the post-Salah 100 remembrance"
            )
        )

        private val allahuAkbarReminders = listOf(
            HadithReminder(
                title = "The 34th Completion",
                textEnglish = "“When you go to your bed, say SubhanAllah thirty-three times, Alhamdulillah thirty-three times, and Allahu Akbar thirty-four times — that is better for you than a servant.”",
                attribution = "Sahih al-Bukhari 3705 · Sahih Muslim 2727",
                relatedMode = RunMode.TASBIH_FATIMAH,
                relatedPhrase = DhikrPhrase.ALLAHU_AKBAR,
                virtueHighlight = "Magnifying Allah places every burden in perspective"
            ),
            HadithReminder(
                title = "One of the Four Beloved",
                textEnglish = "“The most beloved words to Allah are four: SubhanAllah, Alhamdulillah, La ilaha illallah, and Allahu Akbar.”",
                attribution = "Sahih Muslim 2137",
                relatedMode = RunMode.TASBIH_FATIMAH,
                relatedPhrase = DhikrPhrase.ALLAHU_AKBAR,
                virtueHighlight = "A phrase of awe, serenity, and courage"
            )
        )

        private val istighfarReminders = listOf(
            HadithReminder(
                title = "Seventy Times Daily",
                textEnglish = "“By Allah, I seek forgiveness from Allah and turn to Him in repentance more than seventy times a day.”",
                attribution = "Sahih al-Bukhari 6307",
                relatedMode = RunMode.ISTIGHFAR_100,
                relatedPhrase = DhikrPhrase.ASTAGHFIRULLAH,
                virtueHighlight = "The daily habit of the Prophet ﷺ"
            ),
            HadithReminder(
                title = "One Hundred Times Daily",
                textEnglish = "“O people, turn to Allah in repentance, for indeed I turn to Him in repentance one hundred times a day.”",
                attribution = "Sahih Muslim 2702",
                relatedMode = RunMode.ISTIGHFAR_100,
                relatedPhrase = DhikrPhrase.ASTAGHFIRULLAH,
                virtueHighlight = "Clears heaviness & renews the heart"
            )
        )

        private val subhanAllahiWaBihamdihiReminders = listOf(
            HadithReminder(
                title = "Light on the Tongue, Heavy on the Scale",
                textEnglish = "“Two phrases are light upon the tongue, heavy in the Scales, and beloved to the Most Merciful: ‘SubhanAllahi wa bihamdihi, SubhanAllahil-’Azim.’”",
                attribution = "Sahih al-Bukhari 6406 · Sahih Muslim 2694",
                relatedMode = RunMode.PLANT_GARDEN_33,
                relatedPhrase = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
                virtueHighlight = "Beloved to Ar-Rahman — effortless to recite"
            ),
            HadithReminder(
                title = "Foam of the Sea Forgiven",
                textEnglish = "“Whoever says ‘SubhanAllahi wa bihamdihi’ one hundred times a day, his sins will be wiped away even if they are like the foam of the sea.”",
                attribution = "Sahih al-Bukhari 6405 · Sahih Muslim 2691",
                relatedMode = RunMode.PLANT_GARDEN_100,
                relatedPhrase = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
                virtueHighlight = "Immense mercy promised for 100 daily recitations"
            ),
            HadithReminder(
                title = "Words Most Beloved to Allah",
                textEnglish = "“Shall I inform you of the words most beloved to Allah? Indeed, the words most beloved to Allah are: ‘SubhanAllahi wa bihamdihi.’”",
                attribution = "Sahih Muslim 2731",
                relatedMode = RunMode.PLANT_GARDEN_33,
                relatedPhrase = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
                virtueHighlight = "Ranked by the Prophet ﷺ among the dearest words"
            )
        )

        private val laIlahaIllallahReminders = listOf(
            HadithReminder(
                title = "Reward of Freeing Ten Souls",
                textEnglish = "“Whoever says ‘La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu wa huwa ‘ala kulli shay’in qadir’ one hundred times in a day, it is equal to freeing ten slaves, one hundred good deeds are written for him, and one hundred bad deeds are erased.”",
                attribution = "Sahih al-Bukhari 3293 · Sahih Muslim 2691",
                relatedMode = RunMode.ENDLESS_SERENITY,
                relatedPhrase = DhikrPhrase.LA_ILAHA_ILLALLAH,
                virtueHighlight = "Protection and immense reward throughout the day"
            ),
            HadithReminder(
                title = "Highest Branch of Faith",
                textEnglish = "“Faith has over seventy — or over sixty — branches, the highest of which is saying ‘La ilaha illallah’.”",
                attribution = "Sahih Muslim 35",
                relatedMode = RunMode.ENDLESS_SERENITY,
                relatedPhrase = DhikrPhrase.LA_ILAHA_ILLALLAH,
                virtueHighlight = "The cornerstone of tawhid and inner peace"
            )
        )

        private val salawatReminders = listOf(
            HadithReminder(
                title = "Tenfold Blessings Returned",
                textEnglish = "“Whoever sends blessings upon me once, Allah will send blessings upon him ten times.”",
                attribution = "Sahih Muslim 408",
                relatedMode = RunMode.ENDLESS_SERENITY,
                relatedPhrase = DhikrPhrase.SALAWAT,
                virtueHighlight = "Every single Salawat brings 10 blessings from Allah"
            ),
            HadithReminder(
                title = "The Living Heart",
                textEnglish = "“The likeness of the one who remembers his Lord and the one who does not remember his Lord is like that of the living and the dead.”",
                attribution = "Sahih al-Bukhari 6407",
                relatedMode = RunMode.ENDLESS_SERENITY,
                relatedPhrase = DhikrPhrase.SALAWAT,
                virtueHighlight = "Remembrance keeps the heart alive and luminous"
            )
        )

        private val generalLivingHeartReminders = listOf(
            HadithReminder(
                title = "The Living & the Dead",
                textEnglish = "“The likeness of the one who remembers his Lord and the one who does not remember his Lord is like that of the living and the dead.”",
                attribution = "Sahih al-Bukhari 6407",
                relatedMode = RunMode.ENDLESS_SERENITY,
                virtueHighlight = "Dhikr is life for the heart"
            ),
            HadithReminder(
                title = "Nearness of the Most Merciful",
                textEnglish = "“I am as My servant thinks of Me, and I am with him when he remembers Me. If he remembers Me within himself, I remember him within Myself.”",
                attribution = "Sahih al-Bukhari 7405 · Sahih Muslim 2675",
                relatedMode = RunMode.ENDLESS_SERENITY,
                virtueHighlight = "Hadith Qudsi — quiet private remembrance is answered directly"
            )
        )

        fun remindersForPhrase(phrase: DhikrPhrase): List<HadithReminder> = when (phrase) {
            DhikrPhrase.SUBHANALLAH -> subhanAllahReminders
            DhikrPhrase.ALHAMDULILLAH -> alhamdulillahReminders
            DhikrPhrase.ALLAHU_AKBAR -> allahuAkbarReminders
            DhikrPhrase.ASTAGHFIRULLAH -> istighfarReminders
            DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI -> subhanAllahiWaBihamdihiReminders
            DhikrPhrase.LA_ILAHA_ILLALLAH -> laIlahaIllallahReminders
            DhikrPhrase.SALAWAT -> salawatReminders
        }

        fun remindersForMode(mode: RunMode): List<HadithReminder> = when (mode) {
            RunMode.TASBIH_FATIMAH -> listOf(
                subhanAllahReminders[0],
                alhamdulillahReminders[2]
            )
            RunMode.ALHAMDULILLAH_100 -> listOf(
                alhamdulillahReminders[0],
                alhamdulillahReminders[1]
            )
            RunMode.ISTIGHFAR_100 -> istighfarReminders
            RunMode.PLANT_GARDEN_33 -> listOf(
                subhanAllahiWaBihamdihiReminders[0],
                subhanAllahiWaBihamdihiReminders[2]
            )
            RunMode.PLANT_GARDEN_100 -> listOf(
                subhanAllahiWaBihamdihiReminders[1],
                subhanAllahiWaBihamdihiReminders[0]
            )
            RunMode.ENDLESS_SERENITY -> generalLivingHeartReminders + listOf(subhanAllahReminders[2])
        }

        fun pickForCompletion(mode: RunMode, seedIndex: Int = 0): HadithReminder {
            val list = remindersForMode(mode)
            val safeIndex = abs(seedIndex) % list.size
            return list[safeIndex]
        }

        fun forMode(mode: RunMode, seedIndex: Int = 0): HadithReminder =
            pickForCompletion(mode, seedIndex)

        fun allReminders(): List<HadithReminder> =
            subhanAllahReminders +
                alhamdulillahReminders +
                allahuAkbarReminders +
                istighfarReminders +
                subhanAllahiWaBihamdihiReminders +
                laIlahaIllallahReminders +
                salawatReminders +
                generalLivingHeartReminders
    }
}
