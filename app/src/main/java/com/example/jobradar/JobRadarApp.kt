package com.example.jobradar

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory

class JobRadarApp : Application(), ImageLoaderFactory {
    /** lazy: база и сеть создаются при первом обращении, а не при старте процесса. */
    val container: AppContainer by lazy { AppContainer(this) }

    /** Логотипы берутся с диска, даже если сайт просит скачать их заново: иначе офлайн их нет. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this).respectCacheHeaders(false).build()
}
