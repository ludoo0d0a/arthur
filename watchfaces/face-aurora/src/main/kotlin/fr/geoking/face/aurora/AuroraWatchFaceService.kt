package fr.geoking.face.aurora

import fr.geoking.arthur.genart.watchface.GenartWatchFaceService
import fr.geoking.arthur.genart.watchface.WatchFaceScreenshotCatalog

class AuroraWatchFaceService : GenartWatchFaceService() {
    override val config =
        WatchFaceScreenshotCatalog.entries.first { it.slug == "aurora" }.config
}
