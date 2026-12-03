package fr.geoking.arthur.shared.source

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class PinterestSourceTest {
    @Test
    fun loadsArtworkFromPartnerSearchFixtures() = runBlocking {
        val fixtures = mapOf(
            PinterestSource.partnerSearchUrl() to """
                {
                  "items": [
                    {
                      "id": "1234567890",
                      "title": "Golden Hour Mountains",
                      "alt_text": "Peaks at sunset",
                      "link": "https://www.pinterest.com/pin/1234567890/",
                      "media": {
                        "media_type": "image",
                        "images": {
                          "1200x": {
                            "width": 1200,
                            "height": 800,
                            "url": "https://i.pinimg.com/1200x/ab/cd/ef/abcdef.jpg"
                          },
                          "600x": {
                            "width": 600,
                            "height": 400,
                            "url": "https://i.pinimg.com/600x/ab/cd/ef/abcdef.jpg"
                          }
                        }
                      }
                    }
                  ],
                  "bookmark": "next-page-token"
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url -> fixtures.getValue(url) },
            random = ZeroRandom,
        )
        val art = source.load()
        assertEquals(1, art.size)
        assertEquals("pinterest-1234567890", art[0].id)
        assertEquals("Golden Hour Mountains", art[0].title)
        assertEquals("Pinterest", art[0].attribution)
        assertEquals(
            "https://i.pinimg.com/1200x/ab/cd/ef/abcdef.jpg",
            art[0].remoteUrl,
        )
        assertEquals(PinterestSource.ID, art[0].sourceId)
        assertEquals("https://www.pinterest.com/pin/1234567890/", art[0].externalUrl)
    }

    @Test
    fun fallsBackToUserSearchWhenPartnerFails() = runBlocking {
        val term = RemoteCategoryMapping.stockQuery(
            StockPhotoCategory.Nature,
            RemoteProvider.Pinterest,
        )
        val fixtures = mapOf(
            PinterestSource.userSearchUrl(term) to """
                {
                  "items": [
                    {
                      "id": "99",
                      "title": "User Pin",
                      "media": {
                        "images": {
                          "600x": {"url": "https://i.pinimg.com/600x/u.jpg"}
                        }
                      }
                    }
                  ]
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url ->
                if ("partner" in url) error("partner denied")
                fixtures.getValue(url)
            },
            random = ZeroRandom,
        )
        val art = source.load()
        assertEquals(listOf("pinterest-99"), art.map { it.id })
    }

    @Test
    fun fallsBackToOwnedPinsListWhenSearchesFail() = runBlocking {
        val fixtures = mapOf(
            PinterestSource.pinsListUrl() to """
                {
                  "items": [
                    {
                      "id": "55",
                      "title": "Owned Pin",
                      "media": {
                        "images": {
                          "600x": {"url": "https://i.pinimg.com/600x/o.jpg"}
                        }
                      }
                    }
                  ]
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url ->
                when {
                    "partner" in url || "/search/pins" in url -> error("search denied")
                    else -> fixtures.getValue(url)
                }
            },
            random = ZeroRandom,
        )
        val art = source.load()
        assertEquals(listOf("pinterest-55"), art.map { it.id })
    }

    @Test
    fun fallsBackToBoardPinsWhenSearchesAndOwnedListFail() = runBlocking {
        val fixtures = mapOf(
            PinterestSource.pinsListUrl() to """{"items":[]}""",
            PinterestSource.boardsUrl() to """
                {"items":[{"id":"board-1","name":"Nature"}]}
            """.trimIndent(),
            PinterestSource.boardPinsUrl("board-1") to """
                {
                  "items": [
                    {
                      "id": "77",
                      "title": "Board Pin",
                      "media": {
                        "images": {
                          "orig": {"url": "https://i.pinimg.com/originals/b.jpg"}
                        }
                      }
                    }
                  ]
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url ->
                when {
                    "partner" in url || "/search/pins" in url -> error("search denied")
                    else -> fixtures.getValue(url)
                }
            },
            random = ZeroRandom,
        )
        val art = source.load()
        assertEquals("pinterest-77", art.single().id)
        assertEquals("https://i.pinimg.com/originals/b.jpg", art.single().remoteUrl)
    }

    @Test
    fun blankAccessTokenUsesOfflineFallback() = runBlocking {
        var called = false
        val cached = listOf(
            fr.geoking.arthur.shared.domain.Artwork(
                id = "pinterest-1",
                title = "Cached",
                sourceId = PinterestSource.ID,
                kind = fr.geoking.arthur.shared.domain.ArtworkKind.Photo,
                localPath = "/tmp/cached.jpg",
            ),
        )
        val source = PinterestSource(
            accessToken = "",
            offlineFallback = { cached },
            httpGet = {
                called = true
                error("should not call")
            },
        )
        assertEquals(cached, source.load())
        assertEquals(false, called)
    }

    @Test
    fun resolveCredentialsPrefersProdThenSandbox() {
        assertEquals(
            "prod-token" to PinterestSource.DEFAULT_API_BASE,
            PinterestSource.resolveCredentials("prod-token", "sandbox-token"),
        )
        assertEquals(
            "sandbox-token" to PinterestSource.SANDBOX_API_BASE,
            PinterestSource.resolveCredentials("", "sandbox-token"),
        )
        assertEquals(
            "" to PinterestSource.DEFAULT_API_BASE,
            PinterestSource.resolveCredentials("", ""),
        )
    }

    @Test
    fun searchUrlIncludesTermAndCountry() {
        assertEquals(
            "https://api.pinterest.com/v5/search/partner/pins" +
                "?term=ocean&country_code=US&limit=10",
            PinterestSource.searchUrl("ocean"),
        )
        assertEquals(
            "https://api.pinterest.com/v5/search/partner/pins" +
                "?term=street%20art&country_code=FR&limit=10&bookmark=tok",
            PinterestSource.searchUrl(
                term = "street art",
                countryCode = "FR",
                bookmark = "tok",
            ),
        )
    }

    @Test
    fun skipsPinsWithoutImageUrl() = runBlocking {
        val fixtures = mapOf(
            PinterestSource.partnerSearchUrl() to """
                {"items":[{"id":"1","title":"No media","media":{"media_type":"image"}}]}
            """.trimIndent(),
            PinterestSource.userSearchUrl(
                RemoteCategoryMapping.stockQuery(StockPhotoCategory.Nature, RemoteProvider.Pinterest),
            ) to """{"items":[]}""",
            PinterestSource.pinsListUrl() to """{"items":[]}""",
            PinterestSource.boardsUrl() to """{"items":[]}""",
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url -> fixtures.getValue(url) },
            random = ZeroRandom,
        )
        assertEquals(emptyList(), source.load())
    }

    @Test
    fun advancesPartnerBookmarkOnSecondLoad() = runBlocking {
        val firstUrl = PinterestSource.partnerSearchUrl()
        val secondUrl = PinterestSource.partnerSearchUrl(bookmark = "page-2")
        val fixtures = mapOf(
            firstUrl to """
                {
                  "items": [
                    {
                      "id": "1",
                      "title": "A",
                      "media": {
                        "images": {
                          "600x": {"url": "https://i.pinimg.com/600x/a.jpg"}
                        }
                      }
                    }
                  ],
                  "bookmark": "page-2"
                }
            """.trimIndent(),
            secondUrl to """
                {
                  "items": [
                    {
                      "id": "2",
                      "title": "B",
                      "media": {
                        "images": {
                          "600x": {"url": "https://i.pinimg.com/600x/b.jpg"}
                        }
                      }
                    }
                  ]
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url -> fixtures.getValue(url) },
            random = ZeroRandom,
        )
        assertEquals("pinterest-1", source.load().single().id)
        assertEquals("pinterest-2", source.load().single().id)
    }

    @Test
    fun loadLimitCapsReturnedArtwork() = runBlocking {
        val fixtures = mapOf(
            PinterestSource.partnerSearchUrl() to """
                {
                  "items": [
                    {
                      "id": "1",
                      "title": "A",
                      "media": {"images": {"600x": {"url": "https://i.pinimg.com/600x/a.jpg"}}}
                    },
                    {
                      "id": "2",
                      "title": "B",
                      "media": {"images": {"600x": {"url": "https://i.pinimg.com/600x/b.jpg"}}}
                    },
                    {
                      "id": "3",
                      "title": "C",
                      "media": {"images": {"600x": {"url": "https://i.pinimg.com/600x/c.jpg"}}}
                    }
                  ]
                }
            """.trimIndent(),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            httpGet = { url -> fixtures.getValue(url) },
            random = ZeroRandom,
        )
        assertEquals(2, source.load(limit = 2).size)
    }

    @Test
    fun consecutiveLoadsVaryViaBookmarkPaging() = runBlocking {
        fun pins(ids: IntRange, bookmark: String? = null): String {
            val items = ids.joinToString(",") { n ->
                """
                {
                  "id": "$n",
                  "title": "Pin $n",
                  "media": {"images": {"600x": {"url": "https://i.pinimg.com/600x/$n.jpg"}}}
                }
                """.trimIndent()
            }
            val bm = bookmark?.let { ""","bookmark":"$it"""" } ?: ""
            return """{"items":[$items]$bm}"""
        }
        val fixtures = mapOf(
            PinterestSource.partnerSearchUrl() to pins(1..4, bookmark = "page-2"),
            PinterestSource.partnerSearchUrl(bookmark = "page-2") to pins(5..8),
        )
        val source = PinterestSource(
            accessToken = "test-token",
            limit = 4,
            httpGet = { url -> fixtures.getValue(url) },
            random = ZeroRandom,
        )
        val first = source.load().map { it.id }.toSet()
        val second = source.load().map { it.id }.toSet()
        assertEquals(setOf("pinterest-1", "pinterest-2", "pinterest-3", "pinterest-4"), first)
        assertEquals(setOf("pinterest-5", "pinterest-6", "pinterest-7", "pinterest-8"), second)
        assertTrue(first.intersect(second).isEmpty())
    }
}
