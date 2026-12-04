package fr.geoking.face.fireflies

import fr.geoking.arthur.genart.watchface.GenartWatchFaceService
import fr.geoking.arthur.genart.watchface.WatchFaceScreenshotCatalog

class FirefliesWatchFaceService : GenartWatchFaceService() {
    override val config =
        WatchFaceScreenshotCatalog.entries.first { it.slug == "fireflies" }.config
}
