package com.example.data.moviebox

import com.example.data.model.Anime

/**
 * Defines a curated horizontal shelf inside any Home category hub.
 */
data class CuratedShelfSpec(
    val title: String,
    val channelId: Int,
    val country: String? = null,
    val classify: String? = null,
    val genre: String? = null,
    val sort: String = "ForYou",
    val excludeAnimation: Boolean = false
)

/**
 * Active filter state for MovieBox-style Language Catalog tabs (Hindi, Tamil, Telugu)
 * and quick-sort state for ShortTV (Latest / Hottest / All).
 */
data class LanguageCatalogFilter(
    val mediaType: String = "Movie", // "Movie", "TV/Series", "Anime"
    val genre: String? = null,
    val country: String? = null,
    val year: String? = null
)

/**
 * Active filter state matching MovieBox's official TV Series (/web/tv-series, channelId=2) filter bar:
 * Genre, Country, Year, Language/Dub (classify), and Sort (ForYou / Hottest / Latest).
 */
data class TvCatalogFilter(
    val genre: String? = null,
    val country: String? = null,
    val year: String? = null,
    val classify: String? = null,
    val sort: String = "ForYou"
) {
    val hasActiveFilter: Boolean
        get() = !genre.isNullOrBlank() ||
            !country.isNullOrBlank() ||
            !year.isNullOrBlank() ||
            !classify.isNullOrBlank() ||
            !sort.equals("ForYou", ignoreCase = true)
}

/**
 * Top-level MovieBox India Home tabs (clean catalog only — skipping Football, Cricket,
 * Education, Music, Game, and Anime which lives in the dedicated bottom nav tab).
 *
 * Order: Trending | Movie | TV | ShortTV | Kids | Indian | Hindi | Tamil | Telugu
 */
enum class HomeCategoryTab(
    val label: String,
    val channelId: Int = 0,
    val country: String? = null,
    val classify: String? = null,
    val genre: String? = null,
    val sort: String = "ForYou",
    val homeShelfMatch: String? = null,
    val tabOperatingId: Int? = null,
    val isLanguageCatalogTab: Boolean = false,
    val hasHeroBanner: Boolean = true,
    val supportsAnimeSubTab: Boolean = false,
    val languageBadgeLabel: String? = null,
    val categoryQuickChips: List<String> = emptyList(),
    val curatedShelves: List<CuratedShelfSpec> = emptyList()
) {
    ALL(label = "Trending"),

    MOVIES(
        label = "Movie",
        channelId = 1,
        sort = "ForYou",
        tabOperatingId = 2, // Official MovieBox Movies tab (Banner_movie tab_IN + Cinema + Top Movies + Box Office + Action + Horror)
        categoryQuickChips = listOf("All", "Action", "Romance", "Comedy", "Thriller", "Horror", "Sci-Fi", "Drama"),
        curatedShelves = listOf(
            CuratedShelfSpec("Bollywood Love Stories", channelId = 1, country = "India", genre = "Romance", sort = "ForYou"),
            CuratedShelfSpec("Bollywood Action & Mass", channelId = 1, country = "India", genre = "Action", sort = "Hottest"),
            CuratedShelfSpec("Hindi Dubbed Hits", channelId = 1, classify = "Hindi dub", sort = "ForYou")
        )
    ),

    SERIES(
        label = "TV",
        channelId = 2,
        sort = "ForYou",
        categoryQuickChips = listOf("All", "Romance", "Fantasy", "Comedy", "Crime", "Action", "Sci-Fi", "Horror", "Thriller", "Drama"),
        curatedShelves = listOf(
            CuratedShelfSpec("Indian Action & Thrillers", channelId = 2, country = "India", genre = "Action", sort = "Hottest", excludeAnimation = true),
            CuratedShelfSpec("Laugh Out Loud Comedies", channelId = 2, country = "India", genre = "Comedy", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("On Air & New Episodes", channelId = 2, sort = "Latest", excludeAnimation = true),
            CuratedShelfSpec("Hindi Dubbed Hits", channelId = 2, classify = "Hindi dub", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Fantasy & Sci-Fi Realms", channelId = 2, genre = "Fantasy", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Campus & Sweet Romance", channelId = 2, genre = "Romance", sort = "Hottest", excludeAnimation = true),
            CuratedShelfSpec("Dark Crime & Anti-Heroes", channelId = 2, genre = "Crime", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Historical & Time Epics", channelId = 2, genre = "History", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Superheroes & Hardcore Action", channelId = 2, genre = "Action", sort = "Hottest", excludeAnimation = true),
            CuratedShelfSpec("K-Drama Favorites", channelId = 2, country = "Korea", sort = "ForYou", excludeAnimation = true)
        )
    ),

    SHORT_TV(
        label = "ShortTV",
        channelId = 7,
        sort = "ForYou",
        homeShelfMatch = "Short",
        curatedShelves = listOf(
            CuratedShelfSpec("Trending Now", channelId = 7, sort = "ForYou"),
            CuratedShelfSpec("New Arrival", channelId = 7, sort = "Latest"),
            CuratedShelfSpec("Most Popular", channelId = 7, sort = "Hottest"),
            CuratedShelfSpec("Mini TV in Hindi", channelId = 7, classify = "Hindi dub", sort = "ForYou")
        )
    ),

    INDIAN(
        label = "Indian",
        channelId = 2,
        country = "India",
        sort = "ForYou",
        homeShelfMatch = "Indian Drama",
        categoryQuickChips = listOf("All", "Crime", "Romance", "Action", "Comedy", "Thriller", "Drama"),
        curatedShelves = listOf(
            CuratedShelfSpec("Trending Now", channelId = 2, country = "India", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Must Watch Indian Web Series", channelId = 2, country = "India", sort = "Hottest", excludeAnimation = true),
            CuratedShelfSpec("Bollywood Blockbusters", channelId = 1, country = "India", sort = "ForYou"),
            CuratedShelfSpec("South Indian Hits", channelId = 1, classify = "Hindi dub", sort = "Hottest"),
            CuratedShelfSpec("Indian Crime & Thrillers", channelId = 2, country = "India", genre = "Thriller", sort = "ForYou", excludeAnimation = true),
            CuratedShelfSpec("Bollywood Romance", channelId = 1, country = "India", genre = "Romance", sort = "ForYou")
        )
    ),

    HINDI(
        label = "Hindi",
        channelId = 1,
        classify = "Hindi dub",
        sort = "ForYou",
        isLanguageCatalogTab = true,
        hasHeroBanner = false,
        supportsAnimeSubTab = false,
        languageBadgeLabel = "Hindi"
    ),

    TAMIL(
        label = "Tamil",
        channelId = 1,
        classify = "Tamil dub",
        sort = "ForYou",
        isLanguageCatalogTab = true,
        hasHeroBanner = false,
        supportsAnimeSubTab = false,
        languageBadgeLabel = "Tamil"
    ),

    TELUGU(
        label = "Telugu",
        channelId = 1,
        classify = "Telugu dub",
        sort = "ForYou",
        isLanguageCatalogTab = true,
        hasHeroBanner = false,
        supportsAnimeSubTab = false,
        languageBadgeLabel = "Telugu"
    )
}

/**
 * Filter pills displayed at the top of the dedicated Anime & Animation bottom-nav tab.
 * All animated content (Anime, Donghua, Animated Movies, Kids & Cartoons, Western Animation) lives here.
 */
enum class AnimeFilterTab(
    val label: String,
    val channelId: Int = 1006,
    val country: String? = "Japan",
    val genre: String? = null,
    val classify: String? = null,
    val sort: String = "Latest",
    val shelfKey: String? = null
) {
    ALL(label = "All"),
    TOP_ANIME(
        label = "Trending",
        channelId = 1006,
        country = "Japan",
        sort = "Latest",
        shelfKey = "Trending Now 🔥"
    ),
    LATEST(
        label = "On-Air",
        channelId = 1006,
        country = "Japan",
        sort = "Latest",
        shelfKey = "On-Air & New Releases ✨"
    ),
    ACTION(
        label = "Action",
        channelId = 1006,
        country = "Japan",
        genre = "Action",
        sort = "Latest",
        shelfKey = "Shonen & Battle Fever ⚡"
    ),
    ADVENTURE(
        label = "Isekai",
        channelId = 1006,
        country = "Japan",
        genre = "Adventure",
        sort = "Latest",
        shelfKey = "Isekai & Epic Odyssey ⚔️"
    ),
    DARK(
        label = "Dark Fantasy",
        channelId = 1006,
        country = "Japan",
        genre = "Horror",
        sort = "Latest",
        shelfKey = "Dark Fantasy & Thrills 👹"
    ),
    SUSPENSE(
        label = "Suspense",
        channelId = 1006,
        country = "Japan",
        genre = "Mystery",
        sort = "Latest",
        shelfKey = "Suspense & Mind Games 🕵️"
    ),
    SCIFI(
        label = "Sci-Fi",
        channelId = 1006,
        country = "Japan",
        genre = "Sci-Fi",
        sort = "Latest",
        shelfKey = "Sci-Fi & Mecha Worlds 🚀"
    ),
    ROMANCE(
        label = "Romance",
        channelId = 1006,
        country = "Japan",
        genre = "Romance",
        sort = "Latest",
        shelfKey = "Campus & Pure Romance 🌸"
    ),
    COMEDY(
        label = "Comedy",
        channelId = 1006,
        country = "Japan",
        genre = "Comedy",
        sort = "Latest",
        shelfKey = "Comedy & Good Vibes 😂"
    ),
    SPORTS(
        label = "Sports",
        channelId = 1006,
        country = "Japan",
        genre = "Sport",
        sort = "Latest",
        shelfKey = "Sports & Game On 🏆"
    ),
    DONGHUA(
        label = "Donghua",
        channelId = 1006,
        country = "China",
        sort = "Latest",
        shelfKey = "Donghua & Asian Hits 🐉"
    ),
    MOVIES(
        label = "Animated Films",
        channelId = 1,
        country = null,
        genre = "Animation",
        sort = "Latest",
        shelfKey = "Animated Blockbusters 🍿"
    ),
    KIDS_CARTOONS(
        label = "Kids & Cartoons",
        channelId = 2,
        country = null,
        genre = "Animation",
        classify = "Hindi dub",
        sort = "Latest",
        shelfKey = "Kids & Cartoons 🧸"
    ),
    WESTERN(
        label = "Western",
        channelId = 1006,
        country = "United States",
        sort = "Latest",
        shelfKey = "Western & Adult Animation 🛸"
    ),
    HINDI_DUB(
        label = "Hindi Dub",
        channelId = 1,
        country = null,
        genre = "Animation",
        classify = "Hindi dub",
        sort = "Latest",
        shelfKey = "Hindi Dubbed Animation 🇮🇳"
    )
}

/**
 * Per-tab rich hub & paginated feed state cached in ViewModel so switching tabs is instant.
 * Supports Hero Carousel + Curated Horizontal Shelves + Endless 3-Column Grid + Language Filters.
 */
data class CategoryFeedState(
    val heroItems: List<Anime> = emptyList(),
    val shelves: Map<String, List<Anime>> = emptyMap(),
    val items: List<Anime> = emptyList(),
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val languageFilter: LanguageCatalogFilter = LanguageCatalogFilter(),
    val tvFilter: TvCatalogFilter = TvCatalogFilter(),
    val shortTvSort: String = "All" // "Latest", "Hottest", "All"
)
