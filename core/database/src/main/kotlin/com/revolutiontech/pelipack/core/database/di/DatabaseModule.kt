package com.revolutiontech.pelipack.core.database.di

import android.content.Context
import androidx.room.Room
import com.revolutiontech.pelipack.core.database.PelipackDatabase
import com.revolutiontech.pelipack.core.database.RoomTransactionRunner
import com.revolutiontech.pelipack.core.database.SeedTemplatesCallback
import com.revolutiontech.pelipack.core.database.TransactionRunner
import com.revolutiontech.pelipack.core.database.dao.PackingListDao
import com.revolutiontech.pelipack.core.database.dao.TemplateDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context, clock: Clock): PelipackDatabase = Room
        .databaseBuilder(context, PelipackDatabase::class.java, PelipackDatabase.NAME)
        .addCallback(SeedTemplatesCallback(context.resources, clock))
        .build()

    @Provides
    fun providePackingListDao(database: PelipackDatabase): PackingListDao = database.packingListDao()

    @Provides
    fun provideTemplateDao(database: PelipackDatabase): TemplateDao = database.templateDao()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface DatabaseBindingsModule {
    @Binds
    fun bindTransactionRunner(runner: RoomTransactionRunner): TransactionRunner
}
