package fr.geoking.arthur.source

import fr.geoking.arthur.BuildConfig
import fr.geoking.arthur.shared.domain.Artwork
import fr.geoking.arthur.shared.source.DeviantArtSource
import fr.geoking.arthur.shared.source.PexelsSource
import fr.geoking.arthur.shared.source.PinterestSource
import fr.geoking.arthur.shared.source.StockPhotoCategory
import fr.geoking.arthur.shared.source.UnsplashSource
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Live e2e against Pexels / Unsplash / Pinterest / DeviantArt: load catalog, download
 * a few sample images each, write under `androidApp/build/e2e-samples/stock/` for manual
 * inspection.
 *
 * Skips when API keys are blank. Opt-in so default CI does not hit rate limits:
 * `./gradlew :androidApp:testFullDebugUnitTest -Pe2eStockPhotos=true --tests '*StockPhotoSourceE2eTest'`
 */
class StockPhotoSourceE2eTest {

    private lateinit var client: HttpClient
    private lateinit var samplesDir: File

    @Before
    fun setUp() {
        assumeTrue(
            "Pass -Pe2eStockPhotos=true (or E2E_STOCK_PHOTOS=1) to run live stock-photo e2e",
            e2eEnabled(),
        )
        client = HttpClient(OkHttp)
        samplesDir = File("build/e2e-samples/stock").also { it.mkdirs() }
    }

    @After
    fun tearDown() {
        if (::client.isInitialized) client.close()
    }

    @Test
    fun pexels_loadsCatalogAndDownloadsFewPictures() = runBlocking {
        val apiKey = BuildConfig.PEXELS_API_KEY
        assumeTrue("PEXELS_API_KEY missing in local.properties / CI secrets", apiKey.isNotBlank())

        val source = PexelsSource(
            apiKey = apiKey,
            limit = SAMPLE_COUNT,
            httpGet = { url ->
                client.get(url) {
                    header(HttpHeaders.Authorization, apiKey)
                }.bodyAsText()
            },
        )
        val art = source.load()
        assertTrue("Pexels catalog empty", art.isNotEmpty())
        downloadFewPictures(art, labelPrefix = "Pexels")
    }

    @Test
    fun unsplash_loadsCatalogAndDownloadsFewPictures() = runBlocking {
        val accessKey = BuildConfig.UNSPLASH_ACCESS_KEY
        assumeTrue(
            "UNSPLASH_ACCESS_KEY missing in local.properties / CI secrets",
            accessKey.isNotBlank(),
        )

        val source = UnsplashSource(
            accessKey = accessKey,
            limit = SAMPLE_COUNT,
            httpGet = { url ->
                client.get(url) {
                    header(HttpHeaders.Authorization, "Client-ID $accessKey")
                    header("Accept-Version", "v1")
                }.bodyAsText()
            },
        )
        val art = source.load()
        assertTrue("Unsplash catalog empty", art.isNotEmpty())
        downloadFewPictures(art, labelPrefix = "Unsplash")
    }

    @Test
    fun pinterest_loadsCatalogAndDownloadsFewPictures() = runBlocking {
        val (accessToken, apiBase) = pinterestCredentials()
        assumeTrue(
            "PINTEREST_ACCESS_TOKEN or PINTEREST_ACCESS_SANDBOX_TOKEN missing",
            accessToken.isNotBlank(),
        )
        assertPinterestTokenWorks(accessToken, apiBase)

        val source = pinterestSource(accessToken, apiBase, limit = SAMPLE_COUNT)
        val art = source.load()
        assertTrue(
            "Pinterest catalog empty after auth OK — partner search may be denied and the " +
                "token account has no searchable pins/boards. Save pins on the account or " +
                "request partner search access.",
            art.isNotEmpty(),
        )
        downloadFewPictures(art, labelPrefix = "Pinterest")
    }

    @Test
    fun pinterest_consecutiveLoadsReturnRandomVariedPins() = runBlocking {
        val (accessToken, apiBase) = pinterestCredentials()
        assumeTrue(
            "PINTEREST_ACCESS_TOKEN or PINTEREST_ACCESS_SANDBOX_TOKEN missing",
            accessToken.isNotBlank(),
        )
        assertPinterestTokenWorks(accessToken, apiBase)

        var categoryIndex = 0
        val categories = listOf(
            StockPhotoCategory.Nature,
            StockPhotoCategory.Ocean,
            StockPhotoCategory.City,
            StockPhotoCategory.Sky,
        )
        val source = PinterestSource(
            accessToken = accessToken,
            apiBase = apiBase,
            category = { categories[categoryIndex % categories.size] },
            limit = 5,
            httpGet = { url ->
                client.get(url) {
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                }.bodyAsText()
            },
        )

        val first = source.load()
        assertTrue(
            "Pinterest first load empty — check PINTEREST_ACCESS_TOKEN / SANDBOX (401 = regenerate)",
            first.isNotEmpty(),
        )
        categoryIndex++
        val second = source.load()
        assertTrue("Pinterest second load empty", second.isNotEmpty())

        val firstIds = first.map { it.id }.toSet()
        val secondIds = second.map { it.id }.toSet()
        // Bookmark / category rotation should usually diverge; allow overlap but not identity.
        assertNotEquals(
            "Pinterest consecutive loads returned the exact same pin set — expected variety " +
                "via bookmark paging or category rotation",
            firstIds,
            secondIds,
        )

        downloadFewPictures(second, labelPrefix = "Pinterest-varied", count = 2)
        println(
            "Pinterest variety OK: first=${firstIds.size} second=${secondIds.size} " +
                "overlap=${firstIds.intersect(secondIds).size}",
        )
    }

    @Test
    fun deviantart_loadsCatalogAndDownloadsFewPictures() = runBlocking {
        val clientId = BuildConfig.DEVIANTART_CLIENT_ID
        val clientSecret = BuildConfig.DEVIANTART_CLIENT_SECRET
        assumeTrue(
            "DEVIANTART credentials missing in local.properties / CI secrets",
            clientId.isNotBlank() && clientSecret.isNotBlank(),
        )

        val source = DeviantArtSource(
            clientId = { clientId },
            clientSecret = { clientSecret },
            limit = SAMPLE_COUNT,
            httpGet = { url -> client.get(url).bodyAsText() },
        )
        val art = source.load()
        assertTrue("DeviantArt catalog empty", art.isNotEmpty())
        downloadFewPictures(art, labelPrefix = "DeviantArt")
    }

    private fun pinterestCredentials(): Pair<String, String> =
        PinterestSource.resolveCredentials(
            prodToken = BuildConfig.PINTEREST_ACCESS_TOKEN,
            sandboxToken = BuildConfig.PINTEREST_ACCESS_SANDBOX_TOKEN,
        )

    private fun pinterestSource(
        accessToken: String,
        apiBase: String,
        limit: Int,
    ) = PinterestSource(
        accessToken = accessToken,
        apiBase = apiBase,
        limit = limit,
        httpGet = { url ->
            client.get(url) {
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }.bodyAsText()
        },
    )

    private suspend fun assertPinterestTokenWorks(accessToken: String, apiBase: String) {
        // Official first call: https://developers.pinterest.com/docs/getting-started/make-an-api-call/
        val pinsUrl = PinterestSource.pinsListUrl(pageSize = 5, apiBase = apiBase)
        val response = client.get(pinsUrl) {
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            header(HttpHeaders.ContentType, "application/json")
        }
        val body = runCatching { response.bodyAsText() }.getOrDefault("")
        assertTrue(
            "Pinterest auth failed HTTP ${response.status.value} on $pinsUrl: ${body.take(220)}. " +
                "Use pina_ via PINTEREST_ACCESS_TOKEN (prod) or PINTEREST_ACCESS_SANDBOX_TOKEN " +
                "(sandbox host). OAuth: http/pinterest-oauth.http; trial: http/pinterest-trial.http. " +
                "Update local.properties + rebuild.",
            response.status.value in 200..299,
        )
    }

    /** Download up to [count] catalog stills and assert each is a real image file. */
    private suspend fun downloadFewPictures(
        art: List<Artwork>,
        labelPrefix: String,
        count: Int = SAMPLE_COUNT,
    ) {
        val withUrl = art.filter { !it.remoteUrl.isNullOrBlank() }
        assertTrue("$labelPrefix: no artworks with remoteUrl", withUrl.isNotEmpty())
        val samples = withUrl.take(count.coerceAtLeast(1))
        assertTrue(
            "$labelPrefix: expected at least ${samples.size.coerceAtMost(count)} downloadable " +
                "pictures, catalog had ${withUrl.size}",
            samples.isNotEmpty(),
        )
        for (sample in samples) {
            val bytes = client.get(sample.remoteUrl!!).bodyAsBytes()
            assertImageBytes(bytes, label = "$labelPrefix ${sample.id}")
            val out = writeSample("${sample.id}.jpg", bytes)
            println("$labelPrefix sample → ${out.absolutePath} (${bytes.size} bytes) ${sample.title}")
        }
        println("$labelPrefix downloaded ${samples.size} picture(s)")
    }

    private fun writeSample(name: String, bytes: ByteArray): File {
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(samplesDir, safe)
        file.writeBytes(bytes)
        return file
    }

    private fun assertImageBytes(bytes: ByteArray, label: String) {
        assertTrue("$label: empty download", bytes.size >= MIN_IMAGE_BYTES)
        val isJpeg = bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isPng = bytes.size >= 4 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isWebp = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte()
        assertTrue("$label: not a JPEG/PNG/WebP (size=${bytes.size})", isJpeg || isPng || isWebp)
    }

    companion object {
        private const val MIN_IMAGE_BYTES = 8_000
        private const val SAMPLE_COUNT = 3

        private fun e2eEnabled(): Boolean {
            val prop = System.getProperty("e2e.stockPhotos").orEmpty()
            if (prop.equals("true", ignoreCase = true) || prop == "1") return true
            val env = System.getenv("E2E_STOCK_PHOTOS").orEmpty()
            return env.equals("true", ignoreCase = true) || env == "1"
        }
    }
}
