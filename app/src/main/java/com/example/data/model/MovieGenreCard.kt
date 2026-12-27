package com.example.data.model

/**
 * Model representing a Movie Genre Card shown on the Anime screen horizontal slider.
 *
 * NOTE FOR USER:
 * Aap yahan [posterUrl] me apna khud ka image/poster link laga sakte hain!
 * Replace any posterUrl with your custom poster URL.
 */
data class MovieGenreCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val genreKeyword: String,
    val posterUrl: String,
    val badge: String = "MOVIE RANK",
    val accentColorHex: String = "#E50914"
)

object MovieGenreCardDefaults {
    /**
     * "Sweet Love 💕" horizontal theme cards exactly matching user screenshot:
     * - Harem : Girlfriends!
     * - Love Stories
     * - Waifu Academy
     * - Heartfelt Romance
     */
    val sweetLoveCards = listOf(
        MovieGenreCard(
            id = "sweet_love_harem",
            title = "Harem : Girlfriends!",
            subtitle = "Harem, Waifu & Dating Sim Hits",
            genreKeyword = "harem",
            posterUrl = "https://image.tmdb.org/t/p/w1280/ullfy98STkno11rDGi44SK6llwx.jpg", // Rent-a-Girlfriend high-res banner
            badge = "HAREM RANK",
            accentColorHex = "#EC4899"
        ),
        MovieGenreCard(
            id = "sweet_love_stories",
            title = "Love Stories",
            subtitle = "Sweet Romance & Couples",
            genreKeyword = "romance",
            posterUrl = "https://image.tmdb.org/t/p/w1280/rRu2yhxhPxywgWADU19ZeDu0pzK.jpg", // My Happy Marriage couple banner
            badge = "ROMANCE RANK",
            accentColorHex = "#A855F7"
        ),
        MovieGenreCard(
            id = "sweet_love_waifu",
            title = "Waifu Academy",
            subtitle = "Campus & Cute Girls",
            genreKeyword = "school",
            posterUrl = "https://image.tmdb.org/t/p/w1280/8yFwnqu64ufUMmGnw63Wq8YmYEu.jpg", // Girls' Frontline / Academy
            badge = "CAMPUS RANK",
            accentColorHex = "#06B6D4"
        ),
        MovieGenreCard(
            id = "sweet_love_heartfelt",
            title = "Heartfelt Bonds",
            subtitle = "Emotional Love & Drama",
            genreKeyword = "love",
            posterUrl = "https://image.tmdb.org/t/p/w1280/5lAMQMWpXMsirvtLLvW7cJgEPkU.jpg", // A Silent Voice banner
            badge = "EMOTIONAL",
            accentColorHex = "#F43F5E"
        )
    )

    /**
     * Horizontal cards for Anime Movie categories that strictly contain ONLY movies (0 series)
     * as verified directly in the Ani Worker JSON dataset.
     *
     * NOTE: Aap in poster URLs ko apne manpasand poster/backdrop link se kabhi bhi replace kar sakte hain!
     */
    val defaultCards = listOf(
        MovieGenreCard(
            id = "movie_action",
            title = "Action Battles",
            subtitle = "67 Ranked Anime Movies",
            genreKeyword = "Action",
            posterUrl = "https://image.tmdb.org/t/p/w1280/63RnEJRNzRDvi0Fv4jhrT2eh0fl.jpg", // Demon Slayer Infinity Castle / Top Action
            badge = "67 MOVIES",
            accentColorHex = "#EF4444"
        ),
        MovieGenreCard(
            id = "movie_fantasy",
            title = "Fantasy & Magic",
            subtitle = "125 Ranked Anime Movies",
            genreKeyword = "Fantasy",
            posterUrl = "https://image.tmdb.org/t/p/w1280/5NrTEJfBJkKXVtn0aruyuH1rQ4.jpg", // Digimon Adventure tri. / Fantasy World
            badge = "125 MOVIES",
            accentColorHex = "#8B5CF6"
        ),
        MovieGenreCard(
            id = "movie_adventure",
            title = "Epic Adventure",
            subtitle = "121 Ranked Anime Movies",
            genreKeyword = "Adventure",
            posterUrl = "https://image.tmdb.org/t/p/w1280/tUbwMOYP4cuGL1sQ0edz5943rBY.jpg", // My Hero Academia: You're Next
            badge = "121 MOVIES",
            accentColorHex = "#F59E0B"
        ),
        MovieGenreCard(
            id = "movie_scifi",
            title = "Sci-Fi & Future",
            subtitle = "74 Ranked Anime Movies",
            genreKeyword = "Science Fiction",
            posterUrl = "https://image.tmdb.org/t/p/w1280/1EAxNqdkVnp48a7NUuNBHGflowM.jpg", // Evangelion: 3.0+1.0
            badge = "74 MOVIES",
            accentColorHex = "#06B6D4"
        ),
        MovieGenreCard(
            id = "movie_romance",
            title = "Romance & Heart",
            subtitle = "11 Emotional Anime Movies",
            genreKeyword = "Romance",
            posterUrl = "https://image.tmdb.org/t/p/w1280/5lAMQMWpXMsirvtLLvW7cJgEPkU.jpg", // A Silent Voice
            badge = "11 MOVIES",
            accentColorHex = "#EC4899"
        ),
        MovieGenreCard(
            id = "movie_tv_special",
            title = "TV Specials & Movies",
            subtitle = "18 Feature Film Specials",
            genreKeyword = "TV Movie",
            posterUrl = "https://image.tmdb.org/t/p/w1280/1JGIM4tQFO4FjjSq9SULGxqJSBN.jpg", // Winx Feature Film
            badge = "18 SPECIALS",
            accentColorHex = "#A855F7"
        ),
        MovieGenreCard(
            id = "movie_music",
            title = "Music & Melodies",
            subtitle = "6 Musical Anime Movies",
            genreKeyword = "Music",
            posterUrl = "https://image.tmdb.org/t/p/w1280/llm8JA9OnDI29exEvBlriO5Lsjj.jpg", // Scooby-Doo! and the Goblin King
            badge = "6 MOVIES",
            accentColorHex = "#10B981"
        ),
        MovieGenreCard(
            id = "movie_horror",
            title = "Horror & Spooky",
            subtitle = "3 Spooky Anime Movies",
            genreKeyword = "Horror",
            posterUrl = "https://image.tmdb.org/t/p/w1280/jiWfL7ilvshB5i9wUhVRZZNJb5l.jpg", // Scooby-Doo on Zombie Island
            badge = "3 MOVIES",
            accentColorHex = "#6366F1"
        ),
        MovieGenreCard(
            id = "movie_history",
            title = "History & Legends",
            subtitle = "3 Historical Anime Films",
            genreKeyword = "History",
            posterUrl = "https://image.tmdb.org/t/p/w1280/bHtZJiGIHozTz9EgBswDFMJ70ly.jpg", // Buddha Legends
            badge = "3 MOVIES",
            accentColorHex = "#D97706"
        )
    )

    /**
     * "Otherworld Portals" landscape collection cards for the dedicated Anime nav screen.
     * Tapping opens the Ranked screen populated with live MovieBox Anime matches.
     */
    val otherworldCards = listOf(
        MovieGenreCard(
            id = "otherworld_trapped_game",
            title = "Trapped In The Game",
            subtitle = "VRMMO, Dungeon & Level-Up Worlds",
            genreKeyword = "Action",
            posterUrl = "https://image.tmdb.org/t/p/w1280/96RT2A47UdzWlUfvIERFyBsLhL2.jpg",
            badge = "ISEKAI RANK",
            accentColorHex = "#38BDF8"
        ),
        MovieGenreCard(
            id = "otherworld_reborn",
            title = "Reborn Adventures",
            subtitle = "Second Chance & New World Journeys",
            genreKeyword = "Adventure",
            posterUrl = "https://image.tmdb.org/t/p/w1280/1EAxNqdkVnp48a7NUuNBHGflowM.jpg",
            badge = "REBORN",
            accentColorHex = "#10B981"
        ),
        MovieGenreCard(
            id = "otherworld_dark_realm",
            title = "Dark Realms & Demons",
            subtitle = "Cursed Swords, Monsters & Survival",
            genreKeyword = "Horror",
            posterUrl = "https://image.tmdb.org/t/p/w1280/63RnEJRNzRDvi0Fv4jhrT2eh0fl.jpg",
            badge = "DARK REALM",
            accentColorHex = "#EF4444"
        ),
        MovieGenreCard(
            id = "otherworld_magic_guild",
            title = "Guilds & Arcane Magic",
            subtitle = "Spells, Royal Courts & Fantasy Sagas",
            genreKeyword = "Drama",
            posterUrl = "https://image.tmdb.org/t/p/w1280/5NrTEJfBJkKXVtn0aruyuH1rQ4.jpg",
            badge = "MAGIC SAGA",
            accentColorHex = "#A855F7"
        )
    )

    data class ClassicAnimeFranchise(
        val id: String,
        val title: String,
        val query: String,
        val tag: String,
        val posterUrl: String,
        val accentHex: String
    )

    val classicFranchises = listOf(
        ClassicAnimeFranchise(
            id = "naruto",
            title = "Naruto",
            query = "Naruto",
            tag = "SHONEN",
            posterUrl = "https://image.tmdb.org/t/p/w500/xppeysfvDKVx775MFuH8Z9BlpMk.jpg",
            accentHex = "#F97316"
        ),
        ClassicAnimeFranchise(
            id = "one_piece",
            title = "One Piece",
            query = "One Piece",
            tag = "LEGEND",
            posterUrl = "https://image.tmdb.org/t/p/w500/cMD9Ygz11zjJzAovURpO75Qg7rT.jpg",
            accentHex = "#EF4444"
        ),
        ClassicAnimeFranchise(
            id = "demon_slayer",
            title = "Demon Slayer",
            query = "Demon Slayer",
            tag = "HOT",
            posterUrl = "https://image.tmdb.org/t/p/w500/xUfRZu2mi8jH6SzQEJGP6tjBuYj.jpg",
            accentHex = "#EC4899"
        ),
        ClassicAnimeFranchise(
            id = "bleach",
            title = "Bleach",
            query = "Bleach",
            tag = "SOUL",
            posterUrl = "https://image.tmdb.org/t/p/w500/2Eewgp7o5AU1xCataDmiIL2nYxd.jpg",
            accentHex = "#38BDF8"
        ),
        ClassicAnimeFranchise(
            id = "doraemon",
            title = "Doraemon",
            query = "Doraemon",
            tag = "CLASSIC",
            posterUrl = "https://image.tmdb.org/t/p/w500/9ZN1P32SHVIyhSWU5Uwky2b1V9x.jpg",
            accentHex = "#0EA5E9"
        ),
        ClassicAnimeFranchise(
            id = "mushoku_tensei",
            title = "Mushoku Tensei",
            query = "Mushoku Tensei",
            tag = "ISEKAI",
            posterUrl = "https://image.tmdb.org/t/p/w500/pDTuKmp3886776tB6kI2nU1c7yT.jpg",
            accentHex = "#10B981"
        ),
        ClassicAnimeFranchise(
            id = "black_clover",
            title = "Black Clover",
            query = "Black Clover",
            tag = "MAGIC",
            posterUrl = "https://image.tmdb.org/t/p/w500/kaMisKeOoTBPxPkbC3OW7Wgt6ON.jpg",
            accentHex = "#8B5CF6"
        ),
        ClassicAnimeFranchise(
            id = "my_hero_academia",
            title = "My Hero Academia",
            query = "My Hero Academia",
            tag = "HEROES",
            posterUrl = "https://image.tmdb.org/t/p/w500/phuYuzqWW9ru8EA3HVjE9W2Rr3M.jpg",
            accentHex = "#F59E0B"
        ),
        ClassicAnimeFranchise(
            id = "jujutsu_kaisen",
            title = "Jujutsu Kaisen",
            query = "Jujutsu Kaisen",
            tag = "CURSED",
            posterUrl = "https://image.tmdb.org/t/p/w500/hFWP5HkbVEe40hrXgtCeQxoccHE.jpg",
            accentHex = "#6366F1"
        ),
        ClassicAnimeFranchise(
            id = "dragon_ball",
            title = "Dragon Ball",
            query = "Dragon Ball",
            tag = "ICONIC",
            posterUrl = "https://image.tmdb.org/t/p/w500/tZ0jxo5PCqTjjShoSlyo1i2A7sI.jpg",
            accentHex = "#FBBF24"
        )
    )

    data class AnimeLanguageTile(
        val id: String,
        val nativeScript: String,
        val languageName: String,
        val searchQuery: String,
        val posterUrl: String,
        val accentHex: String
    )

    val regionalLanguageTiles = listOf(
        AnimeLanguageTile(
            id = "lang_hindi",
            nativeScript = "हिन्दी",
            languageName = "Hindi",
            searchQuery = "Hindi",
            posterUrl = "https://image.tmdb.org/t/p/w500/xUfRZu2mi8jH6SzQEJGP6tjBuYj.jpg",
            accentHex = "#F97316"
        ),
        AnimeLanguageTile(
            id = "lang_tamil",
            nativeScript = "தமிழ்",
            languageName = "Tamil",
            searchQuery = "Tamil",
            posterUrl = "https://image.tmdb.org/t/p/w500/hFWP5HkbVEe40hrXgtCeQxoccHE.jpg",
            accentHex = "#EF4444"
        ),
        AnimeLanguageTile(
            id = "lang_telugu",
            nativeScript = "తెలుగు",
            languageName = "Telugu",
            searchQuery = "Telugu",
            posterUrl = "https://image.tmdb.org/t/p/w500/cMD9Ygz11zjJzAovURpO75Qg7rT.jpg",
            accentHex = "#10B981"
        ),
        AnimeLanguageTile(
            id = "lang_malayalam",
            nativeScript = "മലയാളം",
            languageName = "Malayalam",
            searchQuery = "Malayalam",
            posterUrl = "https://image.tmdb.org/t/p/w500/2Eewgp7o5AU1xCataDmiIL2nYxd.jpg",
            accentHex = "#38BDF8"
        ),
        AnimeLanguageTile(
            id = "lang_kannada",
            nativeScript = "ಕನ್ನಡ",
            languageName = "Kannada",
            searchQuery = "Kannada",
            posterUrl = "https://image.tmdb.org/t/p/w500/xppeysfvDKVx775MFuH8Z9BlpMk.jpg",
            accentHex = "#F59E0B"
        ),
        AnimeLanguageTile(
            id = "lang_english",
            nativeScript = "ENG",
            languageName = "English Dub",
            searchQuery = "English",
            posterUrl = "https://image.tmdb.org/t/p/w500/kaMisKeOoTBPxPkbC3OW7Wgt6ON.jpg",
            accentHex = "#A855F7"
        )
    )

    val animationStudioCards = listOf(
        ClassicAnimeFranchise(
            id = "studio_pixar",
            title = "Pixar",
            query = "Pixar",
            tag = "ELITE",
            posterUrl = "https://image.tmdb.org/t/p/w500/uXDfjJbdP4ijW5hWSBrPrlKpxab.jpg",
            accentHex = "#38BDF8"
        ),
        ClassicAnimeFranchise(
            id = "studio_disney",
            title = "Walt Disney",
            query = "Disney",
            tag = "MAGIC",
            posterUrl = "https://image.tmdb.org/t/p/w500/kgwjIb2JDHRhNk13lmSxiClFjVk.jpg",
            accentHex = "#6366F1"
        ),
        ClassicAnimeFranchise(
            id = "studio_dreamworks",
            title = "DreamWorks",
            query = "How to Train Your Dragon",
            tag = "HITS",
            posterUrl = "https://image.tmdb.org/t/p/w500/ygGmAO60t8GyqUo9xYeYxSZAR3b.jpg",
            accentHex = "#F59E0B"
        ),
        ClassicAnimeFranchise(
            id = "studio_ghibli",
            title = "Studio Ghibli",
            query = "Spirited Away",
            tag = "MASTERPIECE",
            posterUrl = "https://image.tmdb.org/t/p/w500/39wmItIWsg5sZMyRUHLkWBcuVCM.jpg",
            accentHex = "#10B981"
        ),
        ClassicAnimeFranchise(
            id = "studio_illumination",
            title = "Minions & More",
            query = "Despicable Me",
            tag = "FUN",
            posterUrl = "https://image.tmdb.org/t/p/w500/wWba3TaojhK7NdycRhoQpsG0FaH.jpg",
            accentHex = "#FBBF24"
        ),
        ClassicAnimeFranchise(
            id = "studio_kids_cartoons",
            title = "Kids Classics",
            query = "Ben 10",
            tag = "CARTOONS",
            posterUrl = "https://image.tmdb.org/t/p/w500/9ZN1P32SHVIyhSWU5Uwky2b1V9x.jpg",
            accentHex = "#EC4899"
        )
    )
}
