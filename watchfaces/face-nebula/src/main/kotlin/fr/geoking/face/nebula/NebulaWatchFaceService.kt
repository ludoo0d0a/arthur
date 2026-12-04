package fr.geoking.face.nebula

import fr.geoking.arthur.genart.watchface.GenartWatchFaceService
import fr.geoking.arthur.genart.watchface.WatchFaceScreenshotCatalog

class NebulaWatchFaceService : GenartWatchFaceService() {
    override val config =
        WatchFaceScreenshotCatalog.entries.first { it.slug == "nebula" }.config
}
