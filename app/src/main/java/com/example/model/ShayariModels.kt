package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.RawRes
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ShayariCategory(
    val id: String,
    val englishTitle: String,
    val gujaratiTitle: String,
    val tagline: String,
    val defaultTheme: ReelBackgroundTheme,
    val defaultMusicId: String
) {
    LOVE(
        id = "love",
        englishTitle = "Love Shayari",
        gujaratiTitle = "પ્રેમ શાયરી",
        tagline = "Heartfelt verses of pure affection",
        defaultTheme = ReelBackgroundTheme.ROMANTIC_CREAM,
        defaultMusicId = "music_piano_romantic"
    ),
    SAD(
        id = "sad",
        englishTitle = "Sad Shayari",
        gujaratiTitle = "ઉદાસ શાયરી",
        tagline = "Deep emotions in quiet rainy twilight",
        defaultTheme = ReelBackgroundTheme.SAD_CINEMATIC,
        defaultMusicId = "music_rain_melancholy"
    ),
    ATTITUDE(
        id = "attitude",
        englishTitle = "Attitude Shayari",
        gujaratiTitle = "એટીટ્યુડ શાયરી",
        tagline = "Bold self-respect and fearless spirit",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_sunrise_motivational"
    ),
    BEWAFA(
        id = "bewafa",
        englishTitle = "Bewafa Shayari",
        gujaratiTitle = "બેવફા શાયરી",
        tagline = "Poetic reflections on broken promises",
        defaultTheme = ReelBackgroundTheme.SAD_CINEMATIC,
        defaultMusicId = "music_rain_melancholy"
    ),
    ROMANTIC(
        id = "romantic",
        englishTitle = "Romantic Shayari",
        gujaratiTitle = "રોમેન્ટિક શાયરી",
        tagline = "Tender warmth and timeless romance",
        defaultTheme = ReelBackgroundTheme.ROMANTIC_CREAM,
        defaultMusicId = "music_piano_romantic"
    ),
    LIFE(
        id = "life",
        englishTitle = "Life Shayari",
        gujaratiTitle = "જીવન શાયરી",
        tagline = "Wisdom on life's journey and seasons",
        defaultTheme = ReelBackgroundTheme.CLASSIC_YELLOW,
        defaultMusicId = "music_sunrise_motivational"
    ),
    FRIENDSHIP(
        id = "friendship",
        englishTitle = "Friendship Shayari",
        gujaratiTitle = "દોસ્તી શાયરી",
        tagline = "Celebration of loyal companionship",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_sunrise_motivational"
    ),
    MOTIVATIONAL(
        id = "motivational",
        englishTitle = "Motivational Shayari",
        gujaratiTitle = "પ્રેરણાત્મક શાયરી",
        tagline = "Courage, grit, and rising every dawn",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_sunrise_motivational"
    ),
    RADHA_KRISHNA(
        id = "radha_krishna",
        englishTitle = "Radha Krishna Shayari",
        gujaratiTitle = "રાધા કૃષ્ણ શાયરી",
        tagline = "Sacred flute melodies and divine love",
        defaultTheme = ReelBackgroundTheme.RADHA_KRISHNA,
        defaultMusicId = "music_flute_devotional"
    ),
    INSPIRATIONAL(
        id = "inspirational",
        englishTitle = "Inspirational Quotes",
        gujaratiTitle = "પ્રેરણાદાયી સુવિચાર",
        tagline = "Crisp Gujarati wisdom for daily clarity",
        defaultTheme = ReelBackgroundTheme.CLASSIC_YELLOW,
        defaultMusicId = "music_sunrise_motivational"
    ),
    EMOTIONAL(
        id = "emotional",
        englishTitle = "Emotional Shayari",
        gujaratiTitle = "લાગણીશીલ શાયરી",
        tagline = "Unspoken feelings from the soul",
        defaultTheme = ReelBackgroundTheme.SAD_CINEMATIC,
        defaultMusicId = "music_rain_melancholy"
    ),
    DEVOTIONAL(
        id = "devotional",
        englishTitle = "Devotional Shayari",
        gujaratiTitle = "ભક્તિ શાયરી",
        tagline = "Peaceful devotion and spiritual grace",
        defaultTheme = ReelBackgroundTheme.RADHA_KRISHNA,
        defaultMusicId = "music_flute_devotional"
    );

    companion object {
        fun fromId(id: String): ShayariCategory =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LOVE
    }
}

enum class ReelBackgroundTheme(
    val key: String,
    val displayName: String,
    val gujaratiLabel: String,
    @DrawableRes val drawableRes: Int?,
    val paperHex: Long,
    val inkHex: Long,
    val accentHex: Long
) {
    RADHA_KRISHNA(
        key = "RADHA_KRISHNA",
        displayName = "Radha Krishna Watercolor",
        gujaratiLabel = "રાધા કૃષ્ણ",
        drawableRes = R.drawable.img_bg_radha_krishna,
        paperHex = 0xFFFFF8E7,
        inkHex = 0xFF2B1B17,
        accentHex = 0xFF0F766E
    ),
    ROMANTIC_CREAM(
        key = "ROMANTIC_CREAM",
        displayName = "Romantic Floral Cream",
        gujaratiLabel = "રોમેન્ટિક ક્રીમ",
        drawableRes = R.drawable.img_bg_romantic_cream,
        paperHex = 0xFFFFF9EC,
        inkHex = 0xFF3E1824,
        accentHex = 0xFF9F1239
    ),
    SAD_CINEMATIC(
        key = "SAD_CINEMATIC",
        displayName = "Misty Dusk Parchment",
        gujaratiLabel = "ઉદાસ સાંજ",
        drawableRes = R.drawable.img_bg_sad_cinematic,
        paperHex = 0xFFF7F1E3,
        inkHex = 0xFF1F2937,
        accentHex = 0xFF475569
    ),
    MOTIVATIONAL_GOLD(
        key = "MOTIVATIONAL_GOLD",
        displayName = "Golden Sunrise Yellow",
        gujaratiLabel = "સુવર્ણ સવાર",
        drawableRes = R.drawable.img_bg_motivational_gold,
        paperHex = 0xFFFFFBEB,
        inkHex = 0xFF291D0D,
        accentHex = 0xFFD97706
    ),
    CLASSIC_YELLOW(
        key = "CLASSIC_YELLOW",
        displayName = "Warm Light Yellow Paper",
        gujaratiLabel = "ક્લાસિક પીળું કાગળ",
        drawableRes = null,
        paperHex = 0xFFFFF7D6,
        inkHex = 0xFF2A1C12,
        accentHex = 0xFF8B1E3F
    );

    companion object {
        fun fromKey(key: String): ReelBackgroundTheme =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CLASSIC_YELLOW
    }
}

enum class TextAnimationStyle(
    val key: String,
    val displayName: String,
    val description: String
) {
    FADE_STAGGER("FADE_STAGGER", "Staggered Line Fade", "Each Gujarati verse line fades in gently"),
    TYPEWRITER("TYPEWRITER", "Calligraphy Reveal", "Smooth character-by-character poetic reveal"),
    SLIDE_UP("SLIDE_UP", "Floating Rise", "Lines glide softly upward onto cream paper"),
    GOLDEN_GLOW("GOLDEN_GLOW", "Golden Pulse", "Warm saffron highlight sweep across verses");

    companion object {
        fun fromKey(key: String): TextAnimationStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FADE_STAGGER
    }
}

enum class ShayariMood(
    val id: String,
    val gujaratiLabel: String,
    val englishLabel: String,
    val artPrompt: String,
    val defaultTheme: ReelBackgroundTheme,
    val defaultMusicId: String,
    val recommendedBestTime: String
) {
    RADHA_KRISHNA_BHAKTI(
        id = "radha_krishna_bhakti",
        gujaratiLabel = "રાધા-કૃષ્ણ ભક્તિ",
        englishLabel = "Devotional Serenity",
        artPrompt = "Soft dreamy Indian watercolor painting of a bamboo flute with a glowing peacock feather on warm cream paper, golden temple dusk light, spacious clean center for typography, no text",
        defaultTheme = ReelBackgroundTheme.RADHA_KRISHNA,
        defaultMusicId = "music_flute_devotional",
        recommendedBestTime = "07:00 AM – 09:00 AM IST (Morning Bhakti)"
    ),
    ROMANTIC_BLOSSOM(
        id = "romantic_blossom",
        gujaratiLabel = "પ્રેમમય રોમેન્ટિક",
        englishLabel = "Romantic Warmth",
        artPrompt = "Delicate pastel cream watercolor background with subtle rose petals and soft golden bokeh along the edges, clean airy center space for poetry text, no text",
        defaultTheme = ReelBackgroundTheme.ROMANTIC_CREAM,
        defaultMusicId = "music_piano_romantic",
        recommendedBestTime = "08:00 PM – 10:00 PM IST (Evening Romance)"
    ),
    MONSOON_MELANCHOLY(
        id = "monsoon_melancholy",
        gujaratiLabel = "વરસાદી ઉદાસી",
        englishLabel = "Monsoon Melancholy",
        artPrompt = "Artistic warm misty parchment watercolor with soft raindrop window reflections and muted twilight indigo edges, uncluttered light center for Gujarati text, no text",
        defaultTheme = ReelBackgroundTheme.SAD_CINEMATIC,
        defaultMusicId = "music_rain_melancholy",
        recommendedBestTime = "09:00 PM – 11:00 PM IST (Late Night Feels)"
    ),
    ROYAL_ATTITUDE(
        id = "royal_attitude",
        gujaratiLabel = "રોયલ એટીટ્યુડ",
        englishLabel = "Bold & Fearless",
        artPrompt = "Regal warm amber and ivory textured parchment with minimalist gold geometric border accents and dramatic sunlit rays, clean bright center for bold typography, no text",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_sunrise_motivational",
        recommendedBestTime = "06:00 PM – 08:00 PM IST (Prime Scroll)"
    ),
    SUNRISE_HOPE(
        id = "sunrise_hope",
        gujaratiLabel = "પ્રભાત પ્રેરણા",
        englishLabel = "Uplifting Dawn",
        artPrompt = "Serene light cream and saffron sunrise sky watercolor with distant mountain silhouettes and golden morning mist, open readable center, no text",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_sunrise_motivational",
        recommendedBestTime = "07:30 AM – 09:30 AM IST (Morning Boost)"
    ),
    NOCTURNE_HEARTBREAK(
        id = "nocturne_heartbreak",
        gujaratiLabel = "મધરાત વિરહ",
        englishLabel = "Deep Heartbreak",
        artPrompt = "Poetic pale ivory watercolor with a single faint crescent moon, drifting autumn leaves and soft slate shadows near corners, clear bright center, no text",
        defaultTheme = ReelBackgroundTheme.SAD_CINEMATIC,
        defaultMusicId = "music_rain_melancholy",
        recommendedBestTime = "09:30 PM – 11:30 PM IST (Night Audience)"
    ),
    FESTIVE_UTSAV(
        id = "festive_utsav",
        gujaratiLabel = "ઉત્સવ આનંદ",
        englishLabel = "Festive Celebration",
        artPrompt = "Warm festive cream watercolor decorated with subtle glowing clay diyas, marigold garlands and golden sparkles along top and bottom margins, clean center, no text",
        defaultTheme = ReelBackgroundTheme.MOTIVATIONAL_GOLD,
        defaultMusicId = "music_flute_devotional",
        recommendedBestTime = "06:30 PM – 08:30 PM IST (Festive Evening)"
    ),
    SOULFUL_PEACE(
        id = "soulful_peace",
        gujaratiLabel = "આત્મિક શાંતિ",
        englishLabel = "Calm Reflection",
        artPrompt = "Minimalist warm yellow handmade paper texture with soft lotus petals floating on calm water at the bottom edge, luminous uncluttered center, no text",
        defaultTheme = ReelBackgroundTheme.CLASSIC_YELLOW,
        defaultMusicId = "music_flute_devotional",
        recommendedBestTime = "08:00 AM – 10:00 AM IST (Mindful Morning)"
    );

    companion object {
        fun fromId(id: String): ShayariMood =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROMANTIC_BLOSSOM

        fun defaultFor(category: ShayariCategory): ShayariMood = when (category) {
            ShayariCategory.RADHA_KRISHNA, ShayariCategory.DEVOTIONAL -> RADHA_KRISHNA_BHAKTI
            ShayariCategory.LOVE, ShayariCategory.ROMANTIC -> ROMANTIC_BLOSSOM
            ShayariCategory.SAD, ShayariCategory.EMOTIONAL -> MONSOON_MELANCHOLY
            ShayariCategory.BEWAFA -> NOCTURNE_HEARTBREAK
            ShayariCategory.ATTITUDE -> ROYAL_ATTITUDE
            ShayariCategory.MOTIVATIONAL, ShayariCategory.INSPIRATIONAL -> SUNRISE_HOPE
            ShayariCategory.FRIENDSHIP -> FESTIVE_UTSAV
            ShayariCategory.LIFE -> SOULFUL_PEACE
        }
    }
}

data class FestivalTemplate(
    val id: String,
    val gujaratiTitle: String,
    val englishTitle: String,
    val emoji: String,
    val category: ShayariCategory,
    val mood: ShayariMood,
    val promptHint: String,
    val hashtags: List<String>
)

object FestivalCatalog {
    val templates = listOf(
        FestivalTemplate(
            id = "janmashtami",
            gujaratiTitle = "જન્માષ્ટમી સ્પેશિયલ",
            englishTitle = "Janmashtami Bhakti",
            emoji = "🦚",
            category = ShayariCategory.RADHA_KRISHNA,
            mood = ShayariMood.RADHA_KRISHNA_BHAKTI,
            promptHint = "જન્માષ્ટમી ઉત્સવ: કાનાની બાંસુરી, દ્વારકાનો નાથ અને રાધા-કૃષ્ણના નિર્મળ પ્રેમ પર ગુજરાતી શાયરી",
            hashtags = listOf("#Janmashtami", "#RadhaKrishna", "#GujaratiShayari", "#KrishnaBhakti", "#Shorts")
        ),
        FestivalTemplate(
            id = "navratri",
            gujaratiTitle = "નવરાત્રી ગરબા મૂડ",
            englishTitle = "Navratri Garba & Shakti",
            emoji = "🪔",
            category = ShayariCategory.DEVOTIONAL,
            mood = ShayariMood.FESTIVE_UTSAV,
            promptHint = "નવરાત્રી અને મા અંબાની ભક્તિ: ગરબાના તાલ, આરાધના અને આશા પર ગુજરાતી શાયરી",
            hashtags = listOf("#Navratri", "#Garba", "#MaaAmbe", "#GujaratiShayari", "#Shorts")
        ),
        FestivalTemplate(
            id = "diwali",
            gujaratiTitle = "દિવાળી અને નવું વર્ષ",
            englishTitle = "Diwali & Nutan Varsh",
            emoji = "✨",
            category = ShayariCategory.INSPIRATIONAL,
            mood = ShayariMood.FESTIVE_UTSAV,
            promptHint = "દિવાળીના દીવડા અને નૂતન વર્ષની શુભેચ્છા: અંધકાર દૂર કરી જીવનમાં નવો પ્રકાશ લાવતી ગુજરાતી શાયરી",
            hashtags = listOf("#Diwali", "#HappyNewYearGujarati", "#Deepavali", "#GujaratiSuvichar", "#Shorts")
        ),
        FestivalTemplate(
            id = "mahashivratri",
            gujaratiTitle = "મહાશિવરાત્રી ભક્તિ",
            englishTitle = "Mahashivratri Har Har Mahadev",
            emoji = "🔱",
            category = ShayariCategory.DEVOTIONAL,
            mood = ShayariMood.RADHA_KRISHNA_BHAKTI,
            promptHint = "મહાદેવની અસીમ કૃપા, કૈલાશની શાંતિ અને શિવભક્તિ પર આધારિત ગુજરાતી શાયરી",
            hashtags = listOf("#Mahashivratri", "#HarHarMahadev", "#Bholenath", "#GujaratiBhakti", "#Shorts")
        ),
        FestivalTemplate(
            id = "uttarayan",
            gujaratiTitle = "ઉત્તરાયણ પતંગ ઉત્સવ",
            englishTitle = "Uttarayan Kite Joy",
            emoji = "🪁",
            category = ShayariCategory.LIFE,
            mood = ShayariMood.SUNRISE_HOPE,
            promptHint = "ઉત્તરાયણ: આકાશમાં ઊંચે ઉડતી પતંગ અને જીવનના સપનાઓની દોર પર ગુજરાતી શાયરી",
            hashtags = listOf("#Uttarayan", "#MakarSankranti", "#GujaratiShayari", "#KiteFestival", "#Shorts")
        ),
        FestivalTemplate(
            id = "holi",
            gujaratiTitle = "હોળી-ધૂળેટી રંગોત્સવ",
            englishTitle = "Holi Colors of Love",
            emoji = "🎨",
            category = ShayariCategory.ROMANTIC,
            mood = ShayariMood.ROMANTIC_BLOSSOM,
            promptHint = "હોળી-ધૂળેટી: પ્રેમના ગુલાલ, રાધા-શ્યામના રંગ અને મનના મેળાપ પર ગુજરાતી શાયરી",
            hashtags = listOf("#Holi", "#Dhuleti", "#Rangotsav", "#GujaratiRomantic", "#Shorts")
        ),
        FestivalTemplate(
            id = "friendship_day",
            gujaratiTitle = "દોસ્તી દિવસ સ્પેશિયલ",
            englishTitle = "Friendship Day Special",
            emoji = "🤝",
            category = ShayariCategory.FRIENDSHIP,
            mood = ShayariMood.FESTIVE_UTSAV,
            promptHint = "સાચી દોસ્તી, વિશ્વાસ અને જીવનભરનો સાથ નિભાવતા મિત્રો માટે દિલથી ગુજરાતી શાયરી",
            hashtags = listOf("#FriendshipDay", "#DostiShayari", "#GujaratiDosti", "#Yari", "#Shorts")
        ),
        FestivalTemplate(
            id = "valentine_love",
            gujaratiTitle = "પ્રેમ ઉત્સવ સ્પેશિયલ",
            englishTitle = "Pure Love Special",
            emoji = "❤️",
            category = ShayariCategory.LOVE,
            mood = ShayariMood.ROMANTIC_BLOSSOM,
            promptHint = "નિઃસ્વાર્થ પ્રેમ, હૃદયની લાગણી અને મધુર યાદો પર આધારિત ગુજરાતી રોમેન્ટિક શાયરી",
            hashtags = listOf("#LoveShayari", "#GujaratiPrem", "#RomanticShorts", "#GujaratiShayari", "#Shorts")
        )
    )
}

enum class ReelStatus(val displayLabel: String) {
    DRAFT("Draft"),
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    SCHEDULED("Scheduled"),
    PUBLISHED("Published");

    companion object {
        fun fromKey(key: String): ReelStatus =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PENDING_APPROVAL
    }
}

data class MusicTrack(
    val id: String,
    val title: String,
    val gujaratiSubtitle: String,
    val mood: String,
    val recommendedCategories: List<ShayariCategory>,
    val licenseNote: String,
    val durationLabel: String,
    @RawRes val rawResId: Int
)

object MusicCatalog {
    val tracks = listOf(
        MusicTrack(
            id = "music_flute_devotional",
            title = "Yamuna Bansuri Serenity",
            gujaratiSubtitle = "યમુના બાંસુરી ધૂન",
            mood = "Sacred & Peaceful",
            recommendedCategories = listOf(ShayariCategory.RADHA_KRISHNA, ShayariCategory.DEVOTIONAL),
            licenseNote = "Original Synthesized Royalty-Free Audio",
            durationLabel = "0:15 Loop",
            rawResId = R.raw.music_flute_devotional
        ),
        MusicTrack(
            id = "music_piano_romantic",
            title = "Saffron Blossom Piano",
            gujaratiSubtitle = "પ્રેમમય પિયાનો સૂર",
            mood = "Warm & Romantic",
            recommendedCategories = listOf(ShayariCategory.LOVE, ShayariCategory.ROMANTIC),
            licenseNote = "Original Synthesized Royalty-Free Audio",
            durationLabel = "0:15 Loop",
            rawResId = R.raw.music_piano_romantic
        ),
        MusicTrack(
            id = "music_rain_melancholy",
            title = "Monsoon Twilight Strings",
            gujaratiSubtitle = "વરસાદી સાંજની ધૂન",
            mood = "Emotional & Reflective",
            recommendedCategories = listOf(ShayariCategory.SAD, ShayariCategory.BEWAFA, ShayariCategory.EMOTIONAL),
            licenseNote = "Original Synthesized Royalty-Free Audio",
            durationLabel = "0:15 Loop",
            rawResId = R.raw.music_rain_melancholy
        ),
        MusicTrack(
            id = "music_sunrise_motivational",
            title = "Prabhat Golden Dawn",
            gujaratiSubtitle = "પ્રભાત પ્રેરણા સૂર",
            mood = "Uplifting & Bold",
            recommendedCategories = listOf(
                ShayariCategory.MOTIVATIONAL,
                ShayariCategory.ATTITUDE,
                ShayariCategory.LIFE,
                ShayariCategory.FRIENDSHIP,
                ShayariCategory.INSPIRATIONAL
            ),
            licenseNote = "Original Synthesized Royalty-Free Audio",
            durationLabel = "0:15 Loop",
            rawResId = R.raw.music_sunrise_motivational
        )
    )

    fun byId(id: String): MusicTrack =
        tracks.firstOrNull { it.id == id } ?: tracks.first()

    fun recommendedFor(category: ShayariCategory): MusicTrack =
        tracks.firstOrNull { category in it.recommendedCategories } ?: tracks.first()
}

@Keep
@IgnoreExtraProperties
data class UserSettings(
    val userId: String = "",
    val channelHandle: String = "@mr_parmar_2007-ch",
    val watermarkHandle: String = "@mr_parmar_2007_",
    val youtubeChannelId: String? = null,
    val youtubeChannelTitle: String? = null,
    val youtubeConnected: Boolean = false,
    val dailyReelCount: Int = 2,
    val defaultDurationSec: Int = 30,
    val notificationsEnabled: Boolean = true,
    val notificationHour: Int = 9,
    val notificationMinute: Int = 0,
    val aiOptimizationSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReelItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryId: String = ShayariCategory.LOVE.id,
    val shayariText: String = "",
    val title: String = "",
    val description: String = "",
    val hashtags: List<String> = emptyList(),
    val trendingTopic: String = "",
    val durationSec: Int = 30,
    val backgroundTheme: String = ReelBackgroundTheme.ROMANTIC_CREAM.key,
    val animationStyle: String = TextAnimationStyle.FADE_STAGGER.key,
    val musicTrackId: String = "music_piano_romantic",
    val musicVolume: Double = 0.75,
    val watermarkText: String = "@mr_parmar_2007_",
    val subscribeOutro: Boolean = true,
    val localVideoPath: String? = null,
    val customBackgroundPath: String? = null,
    val moodId: String = "",
    val hookLine: String = "",
    val titleVariations: List<String> = emptyList(),
    val bestPostingTime: String = "",
    val festivalTag: String = "",
    val status: String = ReelStatus.PENDING_APPROVAL.name,
    val scheduledPublishAt: String? = null,
    val youtubeVideoId: String? = null,
    val viewsCount: Long = 0L,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val watchTimeMinutes: Double = 0.0,
    val avgRetentionPercent: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ShayariCategory = ShayariCategory.fromId(categoryId)
    fun themeEnum(): ReelBackgroundTheme = ReelBackgroundTheme.fromKey(backgroundTheme)
    fun animationEnum(): TextAnimationStyle = TextAnimationStyle.fromKey(animationStyle)
    fun moodEnum(): ShayariMood = if (moodId.isNotBlank()) ShayariMood.fromId(moodId) else ShayariMood.defaultFor(categoryEnum())
    fun statusEnum(): ReelStatus = ReelStatus.fromKey(status)

    fun engagementRatePercent(): Double {
        if (viewsCount <= 0L) return 0.0
        return ((likesCount + commentsCount).toDouble() / viewsCount.toDouble()) * 100.0
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to uid,
            "categoryId" to categoryId.take(50),
            "shayariText" to shayariText.take(1500),
            "title" to title.take(150),
            "description" to description.take(3000),
            "hashtags" to hashtags.take(15),
            "trendingTopic" to trendingTopic.take(200),
            "durationSec" to if (durationSec in listOf(15, 30, 60)) durationSec else 30,
            "backgroundTheme" to backgroundTheme.take(50),
            "animationStyle" to animationStyle.take(50),
            "musicTrackId" to musicTrackId.take(80),
            "musicVolume" to musicVolume.coerceIn(0.0, 1.0),
            "watermarkText" to watermarkText.ifBlank { "@mr_parmar_2007_" }.take(80),
            "subscribeOutro" to subscribeOutro,
            "localVideoPath" to localVideoPath?.take(500),
            "customBackgroundPath" to customBackgroundPath?.takeIf { it.isNotBlank() }?.take(500),
            "moodId" to moodId.ifBlank { moodEnum().id }.take(50),
            "hookLine" to hookLine.take(160),
            "titleVariations" to titleVariations.take(5),
            "bestPostingTime" to bestPostingTime.take(120),
            "festivalTag" to festivalTag.take(80),
            "status" to if (status == ReelStatus.DRAFT.name) ReelStatus.DRAFT.name else ReelStatus.PENDING_APPROVAL.name,
            "viewsCount" to 0L,
            "likesCount" to 0L,
            "commentsCount" to 0L,
            "watchTimeMinutes" to 0.0,
            "avgRetentionPercent" to 0.0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class UploadLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reelId: String = "",
    val reelTitle: String = "",
    val action: String = "",
    val youtubeVideoId: String? = null,
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class TrendingTopic(
    val topicGujarati: String,
    val topicEnglish: String,
    val categoryId: String,
    val creativeAngle: String
)

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
