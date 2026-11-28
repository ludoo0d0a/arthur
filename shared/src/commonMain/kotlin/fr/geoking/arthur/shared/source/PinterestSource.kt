package fr.geoking.arthur.shared.source

import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.domain.ArtworkKind
import fr.geoking.arthur.shared.domain.Source
import fr.geoking.arthur.shared.error.ErrorCategory
import fr.geoking.arthur.shared.error.ErrorClassifier
import fr.geoking.arthur.shared.error.ErrorLogger
import kotlin.random.Random
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pinterest Remote Source for ambient photography (API v5).
 *
 * Docs: [API v5 introduction](https://developers.pinterest.com/docs/api/v5/introduction).
 *
 * Load cascade (first non-empty wins):
 * 1. **Partner search** `GET /v5/search/partner/pins` — public keyword search (beta; not all apps)
 * 2. **User pin search** `GET /v5/search/pins` — pins owned/saved by the token account
 * 3. **Random board pins** `GET /v5/boards` → `GET /v5/boards/{id}/pins`
 *
 * [httpGet] must send `Authorization: Bearer <accessToken>`. Blank [accessToken] uses
 * [offlineFallback]. Pins are attribution-only — link back to the Pin page.
 *
 * Each [load] advances partner/user bookmarks and picks a random board when falling
 * back, so ambient rotations stay varied.
 */
class PinterestSource(
    private val httpGet: suspend (url: String) -> String,
    private val accessToken: String,
    private val category: () -> StockPhotoCategory = { StockPhotoCategory.Nature },
    private val countryCode: () -> String = { DEFAULT_COUNTRY },
    private val offlineFallback: () -> List<Artwork> = { emptyList() },
    private val onLoaded: (List<Artwork>) -> Unit = {},
    private val limit: Int = DEFAULT_LIMIT,
    private val random: Random = Random.Default,
    private val errorLogger: ErrorLogger? = null,
) : Source {
    override val id: String = ID
    override val displayName: String = "Pinterest"

    private var partnerBookmark: String? = null
    private var userSearchBookmark: String? = null

    override suspend fun load(): List<Artwork> = loadInternal(limit)

    override suspend fun load(limit: Int): List<Artwork> = loadInternal(limit)

    private suspend fun loadInternal(resultLimit: Int): List<Artwork> {
        if (accessToken.isBlank()) {
            errorLogger?.log(
                sourceId = ID,
                category = ErrorCategory.Authentication,
                message = "API access token for $displayName is missing or blank",
            )
            return offlineFallback()
        }
        val term = RemoteCategoryMapping.stockQuery(category(), RemoteProvider.Pinterest)
        val art = runCatching {
            val mapped = loadPartnerPins(term)
                ?: loadUserSearchPins(term)
                ?: loadRandomBoardPins()
                ?: emptyList()
            RemoteSample.sample(mapped, resultLimit.coerceAtLeast(1), random)
        }.onFailure { e ->
            if (e is kotlinx.coroutines.CancellationException) throw e
            errorLogger?.log(
                sourceId = ID,
                category = ErrorClassifier.classify(null, e),
                message = "Failed to load $displayName catalog",
                details = e.stackTraceToString().take(300),
                throwable = e,
            )
        }.getOrDefault(emptyList())
        if (art.isNotEmpty()) {
            onLoaded(art)
            return art
        }
        return offlineFallback()
    }

    private suspend fun loadPartnerPins(term: String): List<Artwork>? {
        val payload = runCatching {
            httpGet(
                partnerSearchUrl(
                    term = term,
                    countryCode = countryCode(),
                    bookmark = partnerBookmark,
                    limit = PARTNER_PAGE_LIMIT,
                ),
            )
        }.getOrElse { return null }
        val page = runCatching { json.decodeFromString<PinterestSearchPage>(payload) }.getOrElse { return null }
        partnerBookmark = page.bookmark?.takeIf { it.isNotBlank() }
        val mapped = page.items.mapNotNull { it.toArtwork() }
        return mapped.takeIf { it.isNotEmpty() }
    }

    private suspend fun loadUserSearchPins(term: String): List<Artwork>? {
        val payload = runCatching {
            httpGet(
                userSearchUrl(
                    query = term,
                    bookmark = userSearchBookmark,
                    pageSize = USER_PAGE_SIZE,
                ),
            )
        }.getOrElse { return null }
        val page = runCatching { json.decodeFromString<PinterestSearchPage>(payload) }.getOrElse { return null }
        userSearchBookmark = page.bookmark?.takeIf { it.isNotBlank() }
        val mapped = page.items.mapNotNull { it.toArtwork() }
        return mapped.takeIf { it.isNotEmpty() }
    }

    private suspend fun loadRandomBoardPins(): List<Artwork>? {
        val boardsPayload = runCatching {
            httpGet(boardsUrl(pageSize = BOARD_PAGE_SIZE))
        }.getOrElse { return null }
        val boards = runCatching {
            json.decodeFromString<PinterestBoardsPage>(boardsPayload).items
        }.getOrElse { return null }
        if (boards.isEmpty()) return null
        val board = boards[random.nextInt(boards.size)]
        val boardId = board.id?.takeIf { it.isNotBlank() } ?: return null
        val pinsPayload = runCatching {
            httpGet(boardPinsUrl(boardId, pageSize = USER_PAGE_SIZE))
        }.getOrElse { return null }
        val pins = runCatching {
            json.decodeFromString<PinterestSearchPage>(pinsPayload).items
        }.getOrElse { return null }
        val mapped = pins.mapNotNull { it.toArtwork() }
        return mapped.takeIf { it.isNotEmpty() }
    }

    private fun PinterestSummaryPin.toArtwork(): Artwork? {
        val pinId = id?.takeIf { it.isNotBlank() } ?: return null
        val imageUrl = imageUrlFromMedia(media) ?: return null
        val title = title?.takeIf { it.isNotBlank() }
            ?: altText?.takeIf { it.isNotBlank() }
            ?: "Pinterest $pinId"
        return Artwork(
            id = "pinterest-$pinId",
            title = title,
            attribution = "Pinterest",
            sourceId = ID,
            kind = ArtworkKind.Photo,
            remoteUrl = imageUrl,
            description = description.orEmpty(),
            license = "Pinterest — verify reuse rights before redistribution",
            externalUrl = link?.takeIf { it.isNotBlank() }
                ?: "https://www.pinterest.com/pin/$pinId/",
        )
    }

    companion object {
        const val ID = "pinterest"
        const val DEFAULT_LIMIT = 20
        const val DEFAULT_COUNTRY = "US"

        /** Partner search docs advertise a small page (top 10). */
        const val PARTNER_PAGE_LIMIT = 10
        const val USER_PAGE_SIZE = 25
        const val BOARD_PAGE_SIZE = 25

        private val json = Json { ignoreUnknownKeys = true }

        private val preferredImageKeys = listOf(
            "orig",
            "originals",
            "1200x",
            "736x",
            "600x",
            "564x",
            "474x",
            "400x300",
            "236x",
            "150x150",
        )

        fun partnerSearchUrl(
            term: String = RemoteCategoryMapping.stockQuery(
                StockPhotoCategory.Nature,
                RemoteProvider.Pinterest,
            ),
            countryCode: String = DEFAULT_COUNTRY,
            bookmark: String? = null,
            limit: Int = PARTNER_PAGE_LIMIT,
        ): String {
            val encodedTerm = encodeQuery(term)
            val base = "https://api.pinterest.com/v5/search/partner/pins" +
                "?term=$encodedTerm&country_code=$countryCode&limit=$limit"
            return appendBookmark(base, bookmark)
        }

        /** @deprecated Use [partnerSearchUrl]; kept for existing tests. */
        fun searchUrl(
            term: String = RemoteCategoryMapping.stockQuery(
                StockPhotoCategory.Nature,
                RemoteProvider.Pinterest,
            ),
            countryCode: String = DEFAULT_COUNTRY,
            bookmark: String? = null,
            limit: Int = PARTNER_PAGE_LIMIT,
        ): String = partnerSearchUrl(term, countryCode, bookmark, limit)

        fun userSearchUrl(
            query: String,
            bookmark: String? = null,
            pageSize: Int = USER_PAGE_SIZE,
        ): String {
            val base = "https://api.pinterest.com/v5/search/pins" +
                "?query=${encodeQuery(query)}&page_size=$pageSize"
            return appendBookmark(base, bookmark)
        }

        fun boardsUrl(pageSize: Int = BOARD_PAGE_SIZE): String =
            "https://api.pinterest.com/v5/boards?page_size=$pageSize"

        fun boardPinsUrl(boardId: String, pageSize: Int = USER_PAGE_SIZE): String =
            "https://api.pinterest.com/v5/boards/$boardId/pins?page_size=$pageSize"

        private fun encodeQuery(value: String): String =
            value.replace(" ", "%20")

        private fun appendBookmark(base: String, bookmark: String?): String {
            val bm = bookmark?.takeIf { it.isNotBlank() } ?: return base
            return "$base&bookmark=${encodeQuery(bm)}"
        }

        internal fun imageUrlFromMedia(media: JsonObject?): String? {
            if (media == null) return null
            val images = media["images"]?.jsonObject ?: return null
            for (key in preferredImageKeys) {
                val url = images[key]?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                if (!url.isNullOrBlank()) return url
            }
            return images.values.firstNotNullOfOrNull { value ->
                runCatching {
                    value.jsonObject["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                }.getOrNull()
            }
        }
    }
}

@Serializable
internal data class PinterestSearchPage(
    val items: List<PinterestSummaryPin> = emptyList(),
    val bookmark: String? = null,
)

@Serializable
internal data class PinterestBoardsPage(
    val items: List<PinterestBoard> = emptyList(),
    val bookmark: String? = null,
)

@Serializable
internal data class PinterestBoard(
    val id: String? = null,
    val name: String? = null,
)

@Serializable
internal data class PinterestSummaryPin(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    @SerialName("alt_text")
    val altText: String? = null,
    val link: String? = null,
    val media: JsonObject? = null,
)
