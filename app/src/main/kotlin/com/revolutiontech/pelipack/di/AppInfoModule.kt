package com.revolutiontech.pelipack.di

import com.revolutiontech.pelipack.BuildConfig
import com.revolutiontech.pelipack.core.data.AppInfo
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The installed version, for Settings and export files (product spec S-1, S-2). */
@Module
@InstallIn(SingletonComponent::class)
object AppInfoModule {
    @Provides
    fun provideAppInfo(): AppInfo = object : AppInfo {
        override val versionName: String = BuildConfig.VERSION_NAME
    }
}
