package fr.geoking.face.silk

import fr.geoking.arthur.genart.watchface.GenartWatchFaceService
import fr.geoking.arthur.genart.watchface.WatchFaceScreenshotCatalog

class SilkWatchFaceService : GenartWatchFaceService() {
    override val config =
        WatchFaceScreenshotCatalog.entries.first { it.slug == "silk" }.config
}
