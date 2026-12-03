package com.abid.duacompanion.data.seed

import com.abid.duacompanion.data.db.ActivityEntity
import com.abid.duacompanion.data.db.DuaActivityCrossRef
import com.abid.duacompanion.data.db.DuaEntity
import com.abid.duacompanion.data.db.DuaTagCrossRef
import com.abid.duacompanion.data.db.DuaTimeSlotCrossRef
import com.abid.duacompanion.data.db.TagEntity
import com.abid.duacompanion.domain.TimeSlot

data class SeedBundle(
    val activities: List<ActivityEntity>,
    val tags: List<TagEntity>,
    val duas: List<DuaEntity>,
    val duaActivities: List<DuaActivityCrossRef>,
    val duaTags: List<DuaTagCrossRef>,
    val duaSlots: List<DuaTimeSlotCrossRef>,
)

object SeedData {
    private const val ACT_EATING = 1L
    private const val ACT_PRAYER = 2L
    private const val ACT_WALKING = 3L
    private const val ACT_TRAVELLING = 4L
    private const val ACT_SLEEPING = 5L

    private const val TAG_DAILY = 1L
    private const val TAG_PROTECTION = 2L
    private const val TAG_GRATITUDE = 3L
    private const val TAG_PATIENCE = 4L
    private const val TAG_FAMILY = 5L
    private const val TAG_MORNING_EVENING = 6L

    fun create(baseTimestamp: Long): SeedBundle {
        val activities = listOf(
            ActivityEntity(
                id = ACT_EATING,
                name = "Eating & Meals",
                description = "Before & after meals",
                isDefault = true,
                isSelected = true,
                cardImagePath = null,
                defaultCoverKey = "eating",
                timeSlot = null,
                sortOrder = 0,
            ),
            ActivityEntity(
                id = ACT_PRAYER,
                name = "Prayer & Masjid",
                description = "Wudu, entering & adhkar",
                isDefault = true,
                isSelected = true,
                cardImagePath = null,
                defaultCoverKey = "prayer",
                timeSlot = TimeSlot.DHUHR.name,
                sortOrder = 1,
            ),
            ActivityEntity(
                id = ACT_WALKING,
                name = "Walking & Stepping Out",
                description = "Leaving & returning home",
                isDefault = true,
                isSelected = true,
                cardImagePath = null,
                defaultCoverKey = "walking",
                timeSlot = null,
                sortOrder = 2,
            ),
            ActivityEntity(
                id = ACT_TRAVELLING,
                name = "Travelling & Journey",
                description = "Daily commute & long trips",
                isDefault = true,
                isSelected = true,
                cardImagePath = null,
                defaultCoverKey = "travelling",
                timeSlot = null,
                sortOrder = 3,
            ),
            ActivityEntity(
                id = ACT_SLEEPING,
                name = "Sleeping & Rest",
                description = "Before sleep & waking up",
                isDefault = true,
                isSelected = true,
                cardImagePath = null,
                defaultCoverKey = "sleeping",
                timeSlot = TimeSlot.ISHA.name,
                sortOrder = 4,
            ),
        )

        val tags = listOf(
            TagEntity(id = TAG_DAILY, name = "Daily Routine", isCustom = false),
            TagEntity(id = TAG_PROTECTION, name = "Protection", isCustom = false),
            TagEntity(id = TAG_GRATITUDE, name = "Gratitude", isCustom = false),
            TagEntity(id = TAG_PATIENCE, name = "Patience", isCustom = false),
            TagEntity(id = TAG_FAMILY, name = "Family & Parents", isCustom = false),
            TagEntity(id = TAG_MORNING_EVENING, name = "Morning & Evening", isCustom = false),
        )

        data class SeedDuaSpec(
            val id: Long,
            val title: String,
            val arabic: String,
            val translit: String,
            val translation: String,
            val reference: String,
            val bookmarked: Boolean = false,
            val activities: List<Long> = emptyList(),
            val tags: List<Long> = emptyList(),
            val slots: List<TimeSlot> = emptyList(),
        )

        val specs = listOf(
            // Eating & Meals
            SeedDuaSpec(
                id = 1L,
                title = "Before Eating",
                arabic = "بِسْمِ اللَّهِ",
                translit = "Bismillah.",
                translation = "In the name of Allah.",
                reference = "Sunan Abi Dawud 3767 · Say before starting any meal or drink.",
                bookmarked = true,
                activities = listOf(ACT_EATING),
                tags = listOf(TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 2L,
                title = "When Forgetting Bismillah",
                arabic = "بِسْمِ اللَّهِ أَوَّلَهُ وَآخِرَهُ",
                translit = "Bismillahi awwalahu wa akhirahu.",
                translation = "In the name of Allah at the beginning and at the end of it.",
                reference = "Sunan Abi Dawud 3767, Jami` at-Tirmidhi 1858.",
                activities = listOf(ACT_EATING),
                tags = listOf(TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 3L,
                title = "After Eating",
                arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنِي هَذَا وَرَزَقَنِيهِ مِنْ غَيْرِ حَوْلٍ مِنِّي وَلَا قُوَّةٍ",
                translit = "Alhamdu lillahil-ladhi at'amani hadha wa razaqanihi min ghayri hawlin minni wa la quwwah.",
                translation = "All praise is for Allah who fed me this and provided it for me without any might or power from myself.",
                reference = "Sunan Abi Dawud 4023, Jami` at-Tirmidhi 3458.",
                activities = listOf(ACT_EATING),
                tags = listOf(TAG_GRATITUDE, TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 4L,
                title = "For the Host After Eating",
                arabic = "اللَّهُمَّ بَارِكْ لَهُمْ فِيمَا رَزَقْتَهُمْ وَاغْفِرْ لَهُمْ وَارْحَمْهُمْ",
                translit = "Allahumma barik lahum fima razaqtahum, waghfir lahum warhamhum.",
                translation = "O Allah, bless them in what You have provided them, forgive them, and have mercy upon them.",
                reference = "Sahih Muslim 2042 · Recite when invited for a meal.",
                activities = listOf(ACT_EATING),
                tags = listOf(TAG_GRATITUDE, TAG_FAMILY),
            ),

            // Prayer & Masjid
            SeedDuaSpec(
                id = 5L,
                title = "Entering the Masjid",
                arabic = "اللَّهُمَّ افْتَحْ لِي أَبْوَابَ رَحْمَتِكَ",
                translit = "Allahumma-ftah li abwaba rahmatik.",
                translation = "O Allah, open the doors of Your mercy for me.",
                reference = "Sahih Muslim 713 · Step in with your right foot.",
                activities = listOf(ACT_PRAYER),
                tags = listOf(TAG_DAILY),
                slots = listOf(TimeSlot.DHUHR),
            ),
            SeedDuaSpec(
                id = 6L,
                title = "Leaving the Masjid",
                arabic = "اللَّهُمَّ إِنِّي أَسْأَلُكَ مِنْ فَضْلِكَ",
                translit = "Allahumma inni as'aluka min fadlik.",
                translation = "O Allah, I ask You from Your bounty.",
                reference = "Sahih Muslim 713 · Step out with your left foot.",
                activities = listOf(ACT_PRAYER),
                tags = listOf(TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 7L,
                title = "After Completing Wudu",
                arabic = "أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ",
                translit = "Ash-hadu an la ilaha illallahu wahdahu la sharika lah, wa ash-hadu anna Muhammadan 'abduhu wa rasuluh.",
                translation = "I bear witness that none has the right to be worshipped except Allah alone, without partner, and I bear witness that Muhammad is His servant and Messenger.",
                reference = "Sahih Muslim 234.",
                activities = listOf(ACT_PRAYER),
                tags = listOf(TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 8L,
                title = "After the Obligatory Prayer",
                arabic = "أَسْتَغْفِرُ اللَّهَ (ثَلَاثًا) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
                translit = "Astaghfirullah (3x). Allahumma antas-salamu wa minkas-salam, tabarakta ya dhal-jalali wal-ikram.",
                translation = "I seek the forgiveness of Allah (three times). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of majesty and honor.",
                reference = "Sahih Muslim 591.",
                activities = listOf(ACT_PRAYER),
                tags = listOf(TAG_DAILY),
                slots = listOf(TimeSlot.DHUHR),
            ),
            SeedDuaSpec(
                id = 9L,
                title = "For Help in Remembrance & Gratitude",
                arabic = "اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ",
                translit = "Allahumma a'inni 'ala dhikrika wa shukrika wa husni 'ibadatik.",
                translation = "O Allah, help me to remember You, to thank You, and to worship You in the best of manners.",
                reference = "Sunan Abi Dawud 1522 · Recommended after each prayer.",
                bookmarked = true,
                activities = listOf(ACT_PRAYER),
                tags = listOf(TAG_GRATITUDE),
            ),

            // Walking & Stepping Out
            SeedDuaSpec(
                id = 10L,
                title = "Leaving Home",
                arabic = "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                translit = "Bismillahi tawakkaltu 'alallah, wa la hawla wa la quwwata illa billah.",
                translation = "In the name of Allah, I place my trust in Allah, and there is no might nor power except with Allah.",
                reference = "Sunan Abi Dawud 5095, Jami` at-Tirmidhi 3426.",
                bookmarked = true,
                activities = listOf(ACT_WALKING),
                tags = listOf(TAG_PROTECTION, TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 11L,
                title = "Entering Home",
                arabic = "بِسْمِ اللَّهِ وَلَجْنَا وَبِسْمِ اللَّهِ خَرَجْنَا وَعَلَى اللَّهِ رَبِّنَا تَوَكَّلْنَا",
                translit = "Bismillahi walajna, wa bismillahi kharajna, wa 'alallahi Rabbina tawakkalna.",
                translation = "In the name of Allah we enter, in the name of Allah we leave, and upon Allah our Lord we place our trust.",
                reference = "Sunan Abi Dawud 5096 · Followed by greeting the household with Salam.",
                activities = listOf(ACT_WALKING),
                tags = listOf(TAG_DAILY, TAG_FAMILY),
            ),
            SeedDuaSpec(
                id = 12L,
                title = "Entering the Marketplace",
                arabic = "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ يُحْيِي وَيُمِيتُ وَهُوَ حَيٌّ لَا يَمُوتُ بِيَدِهِ الْخَيْرُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                translit = "La ilaha illallahu wahdahu la sharika lah, lahul-mulku wa lahul-hamdu yuhyi wa yumitu wa huwa hayyun la yamut, bi-yadihil-khayru wa huwa 'ala kulli shay'in qadir.",
                translation = "None has the right to be worshipped except Allah alone without partner. To Him belongs all sovereignty and praise; He gives life and causes death, and He is Ever-Living and never dies. In His hand is all good, and He is over all things omnipotent.",
                reference = "Jami` at-Tirmidhi 3428.",
                activities = listOf(ACT_WALKING),
                tags = listOf(TAG_PROTECTION),
            ),

            // Travelling & Journey
            SeedDuaSpec(
                id = 13L,
                title = "Starting a Journey",
                arabic = "سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنْقَلِبُونَ",
                translit = "Subhanalladhi sakh-khara lana hadha wa ma kunna lahu muqrinin, wa inna ila Rabbina lamunqalibun.",
                translation = "Glory be to Him who has subjected this to us, and we could never have it by our efforts. And verily, to Our Lord we indeed are to return.",
                reference = "Sahih Muslim 1342 · Recite when boarding a rickshaw, bus, train, or car.",
                bookmarked = true,
                activities = listOf(ACT_TRAVELLING),
                tags = listOf(TAG_PROTECTION, TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 14L,
                title = "Returning from a Journey",
                arabic = "آيِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ",
                translit = "Ayibuna, ta'ibuna, 'abiduna, li-Rabbina hamidun.",
                translation = "We return, repentant, worshipping, and praising our Lord.",
                reference = "Sahih Muslim 1342 · Recite when approaching home after travel.",
                activities = listOf(ACT_TRAVELLING),
                tags = listOf(TAG_GRATITUDE),
            ),
            SeedDuaSpec(
                id = 15L,
                title = "Stopping at a Place",
                arabic = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
                translit = "A'udhu bi-kalimatillahit-tammati min sharri ma khalaq.",
                translation = "I seek refuge in the perfect words of Allah from the evil of what He has created.",
                reference = "Sahih Muslim 2708 · Recite when arriving at a stop or resting place.",
                activities = listOf(ACT_TRAVELLING),
                tags = listOf(TAG_PROTECTION),
                slots = listOf(TimeSlot.MAGHRIB),
            ),
            SeedDuaSpec(
                id = 16L,
                title = "For Ease in Difficulty",
                arabic = "اللَّهُمَّ لَا سَهْلَ إِلَّا مَا جَعَلْتَهُ سَهْلًا وَأَنْتَ تَجْعَلُ الْحَزْنَ إِذَا شِئْتَ سَهْلًا",
                translit = "Allahumma la sahla illa ma ja'altahu sahla, wa anta taj'alul-hazna idha shi'ta sahla.",
                translation = "O Allah, there is no ease except in that which You have made easy, and You make the difficulty easy if You will.",
                reference = "Sahih Ibn Hibban 2427 · Helpful in heavy traffic or tough tasks.",
                activities = listOf(ACT_TRAVELLING),
                tags = listOf(TAG_PATIENCE),
            ),

            // Sleeping & Rest
            SeedDuaSpec(
                id = 17L,
                title = "Before Sleeping",
                arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
                translit = "Bismika Allahumma amutu wa ahya.",
                translation = "In Your name, O Allah, I die and I live.",
                reference = "Sahih al-Bukhari 6324.",
                activities = listOf(ACT_SLEEPING),
                tags = listOf(TAG_DAILY),
                slots = listOf(TimeSlot.ISHA),
            ),
            SeedDuaSpec(
                id = 18L,
                title = "Upon Waking Up",
                arabic = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ",
                translit = "Alhamdu lillahil-ladhi ahyana ba'da ma amatana wa ilayhin-nushur.",
                translation = "All praise is for Allah who gave us life after having taken it from us, and unto Him is the resurrection.",
                reference = "Sahih al-Bukhari 6324.",
                activities = listOf(ACT_SLEEPING),
                tags = listOf(TAG_GRATITUDE, TAG_DAILY),
                slots = listOf(TimeSlot.FAJR),
            ),
            SeedDuaSpec(
                id = 19L,
                title = "Ayat al-Kursi",
                arabic = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
                translit = "Allahu la ilaha illa huwal-Hayyul-Qayyum. La ta'khudhuhu sinatun wa la nawm. Lahu ma fis-samawati wa ma fil-ard. Man dhal-ladhi yashfa'u 'indahu illa bi-idhnih. Ya'lamu ma bayna aydihim wa ma khalfahum, wa la yuhituna bi-shay'in min 'ilmihi illa bima sha'. Wasi'a kursiyyuhus-samawati wal-ard, wa la ya'uduhu hifdhuhuma, wa huwal-'Aliyyul-'Adhim.",
                translation = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of all existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great.",
                reference = "Surah al-Baqarah 2:255 · Sahih al-Bukhari 2311 · Recite before sleep and after every prayer.",
                bookmarked = true,
                activities = listOf(ACT_SLEEPING, ACT_PRAYER),
                tags = listOf(TAG_PROTECTION),
                slots = listOf(TimeSlot.ISHA),
            ),
            SeedDuaSpec(
                id = 20L,
                title = "Protection Before Sleep",
                arabic = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
                translit = "Allahumma qini 'adhabaka yawma tab'athu 'ibadak.",
                translation = "O Allah, protect me from Your punishment on the Day You resurrect Your servants.",
                reference = "Sunan Abi Dawud 5045 · Recite with the right hand under the cheek.",
                activities = listOf(ACT_SLEEPING),
                tags = listOf(TAG_PROTECTION),
                slots = listOf(TimeSlot.ISHA),
            ),

            // Slot-only (Morning, Evening, Afternoon)
            SeedDuaSpec(
                id = 21L,
                title = "Morning Remembrance",
                arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
                translit = "Asbahna wa asbahal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah.",
                translation = "We have reached the morning and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner.",
                reference = "Sahih Muslim 2723 · Morning adhkar.",
                tags = listOf(TAG_MORNING_EVENING, TAG_GRATITUDE),
                slots = listOf(TimeSlot.FAJR),
            ),
            SeedDuaSpec(
                id = 22L,
                title = "Evening Remembrance",
                arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ",
                translit = "Amsayna wa amsal-mulku lillah, walhamdu lillah, la ilaha illallahu wahdahu la sharika lah.",
                translation = "We have reached the evening and at this very time all sovereignty belongs to Allah, and all praise is for Allah. None has the right to be worshipped except Allah alone, without partner.",
                reference = "Sahih Muslim 2723 · Evening adhkar.",
                bookmarked = true,
                tags = listOf(TAG_MORNING_EVENING, TAG_GRATITUDE),
                slots = listOf(TimeSlot.MAGHRIB),
            ),
            SeedDuaSpec(
                id = 23L,
                title = "Sayyid al-Istighfar",
                arabic = "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ وَأَبُوءُ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
                translit = "Allahumma anta Rabbi la ilaha illa ant, khalaqtani wa ana 'abduk, wa ana 'ala 'ahdika wa wa'dika mastata't. A'udhu bika min sharri ma sana't, abu'u laka bi-ni'matika 'alayya wa abu'u bi-dhanbi, faghfir li fa-innahu la yaghfirudh-dhunuba illa ant.",
                translation = "O Allah, You are my Lord; none has the right to be worshipped except You. You created me and I am Your servant, and I abide by Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favor upon me and I acknowledge my sin, so forgive me, for verily none can forgive sins except You.",
                reference = "Sahih al-Bukhari 6306 · Master supplication for forgiveness.",
                bookmarked = true,
                tags = listOf(TAG_MORNING_EVENING),
                slots = listOf(TimeSlot.FAJR, TimeSlot.MAGHRIB),
            ),
            SeedDuaSpec(
                id = 24L,
                title = "Protection by Allah's Name",
                arabic = "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ",
                translit = "Bismillahil-ladhi la yadurru ma'asmihi shay'un fil-ardi wa la fis-sama'i wa huwas-Sami'ul-'Alim.",
                translation = "In the name of Allah with whose name nothing in the earth or in the heaven can cause harm, and He is the All-Hearing, the All-Knowing.",
                reference = "Sunan Abi Dawud 5088 · Recite three times morning and evening.",
                tags = listOf(TAG_PROTECTION, TAG_MORNING_EVENING),
                slots = listOf(TimeSlot.FAJR, TimeSlot.MAGHRIB),
            ),
            SeedDuaSpec(
                id = 25L,
                title = "Afternoon Protection",
                arabic = "حَسْبِيَ اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ ۖ عَلَيْهِ تَوَكَّلْتُ ۖ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
                translit = "Hasbiyallahu la ilaha illa hu, 'alayhi tawakkaltu, wa huwa Rabbul-'Arshil-'Adhim.",
                translation = "Allah is sufficient for me; there is no deity except Him. On Him I have relied, and He is the Lord of the Great Throne.",
                reference = "Surah at-Tawbah 9:129 · Sunan Abi Dawud 5081.",
                tags = listOf(TAG_PROTECTION),
                slots = listOf(TimeSlot.ASR),
            ),
            SeedDuaSpec(
                id = 26L,
                title = "Seeking Refuge from Anxiety & Grief",
                arabic = "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ وَالْعَجْزِ وَالْكَسَلِ وَالْبُخْلِ وَالْجُبْنِ وَضَلَعِ الدَّيْنِ وَغَلَبَةِ الرِّجَالِ",
                translit = "Allahumma inni a'udhu bika minal-hammi wal-hazan, wal-'ajzi wal-kasal, wal-bukhli wal-jubn, wa dala'id-dayni wa ghalabatir-rijal.",
                translation = "O Allah, I seek refuge in You from anxiety and sorrow, weakness and laziness, miserliness and cowardice, the burden of debts and from being overpowered by people.",
                reference = "Sahih al-Bukhari 6369.",
                tags = listOf(TAG_PATIENCE),
                slots = listOf(TimeSlot.ASR),
            ),

            // General Daily / Family / Gratitude
            SeedDuaSpec(
                id = 27L,
                title = "Good in Both Worlds",
                arabic = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
                translit = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanatan wa qina 'adhaban-nar.",
                translation = "Our Lord, give us in this world good and in the Hereafter good and protect us from the punishment of the Fire.",
                reference = "Surah al-Baqarah 2:201 · Sahih al-Bukhari 6389.",
                tags = listOf(TAG_DAILY),
            ),
            SeedDuaSpec(
                id = 28L,
                title = "Prayer for Parents",
                arabic = "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا",
                translit = "Rabbir-hamhuma kama rabbayani saghira.",
                translation = "My Lord, have mercy upon them as they brought me up when I was small.",
                reference = "Surah al-Isra 17:24.",
                bookmarked = true,
                tags = listOf(TAG_FAMILY),
            ),
            SeedDuaSpec(
                id = 29L,
                title = "When It Rains",
                arabic = "اللَّهُمَّ صَيِّبًا نَافِعًا",
                translit = "Allahumma sayyiban nafi'a.",
                translation = "O Allah, make it a beneficial downpour.",
                reference = "Sahih al-Bukhari 1032.",
                tags = listOf(TAG_DAILY, TAG_GRATITUDE),
            ),
            SeedDuaSpec(
                id = 30L,
                title = "Gratitude for Blessings",
                arabic = "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَدْخِلْنِي بِرَحْمَتِكَ فِي عِبَادِكَ الصَّالِحِينَ",
                translit = "Rabbi awzi'ni an ashkura ni'matakal-lati an'amta 'alayya wa 'ala walidayya wa an a'mala salihan tardahu wa adkhilni bi-rahmatika fi 'ibadikas-salihin.",
                translation = "My Lord, enable me to be grateful for Your favor which You have bestowed upon me and upon my parents, and to do righteousness of which You approve. And admit me by Your mercy into the ranks of Your righteous servants.",
                reference = "Surah an-Naml 27:19.",
                tags = listOf(TAG_GRATITUDE, TAG_FAMILY),
            ),
        )

        val duas = specs.mapIndexed { idx, spec ->
            val ts = baseTimestamp - (specs.size - idx) * 60_000L
            DuaEntity(
                id = spec.id,
                title = spec.title,
                arabicText = spec.arabic,
                transliteration = spec.translit,
                translation = spec.translation,
                reference = spec.reference,
                isPreloaded = true,
                isBookmarked = spec.bookmarked,
                createdAt = ts,
                updatedAt = ts,
            )
        }

        val duaActivities = specs.flatMap { spec ->
            spec.activities.map { actId -> DuaActivityCrossRef(duaId = spec.id, activityId = actId) }
        }
        val duaTags = specs.flatMap { spec ->
            spec.tags.map { tagId -> DuaTagCrossRef(duaId = spec.id, tagId = tagId) }
        }
        val duaSlots = specs.flatMap { spec ->
            spec.slots.map { slot -> DuaTimeSlotCrossRef(duaId = spec.id, timeSlot = slot.name) }
        }

        return SeedBundle(
            activities = activities,
            tags = tags,
            duas = duas,
            duaActivities = duaActivities,
            duaTags = duaTags,
            duaSlots = duaSlots,
        )
    }
}
