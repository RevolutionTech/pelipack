package com.packinglist.core.database.di

import android.content.Context
import androidx.room.Room
import com.packinglist.core.database.PackingListDatabase
import com.packinglist.core.database.RoomTransactionRunner
import com.packinglist.core.database.SeedTemplatesCallback
import com.packinglist.core.database.TransactionRunner
import com.packinglist.core.database.dao.PackingListDao
import com.packinglist.core.database.dao.TemplateDao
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
    fun provideDatabase(@ApplicationContext context: Context, clock: Clock): PackingListDatabase = Room
        .databaseBuilder(context, PackingListDatabase::class.java, PackingListDatabase.NAME)
        .addCallback(SeedTemplatesCallback(context.resources, clock))
        .build()

    @Provides
    fun providePackingListDao(database: PackingListDatabase): PackingListDao = database.packingListDao()

    @Provides
    fun provideTemplateDao(database: PackingListDatabase): TemplateDao = database.templateDao()
}

@Module
@InstallIn(SingletonComponent::class)
internal interface DatabaseBindingsModule {
    @Binds
    fun bindTransactionRunner(runner: RoomTransactionRunner): TransactionRunner
}
