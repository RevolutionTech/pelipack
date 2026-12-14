package com.packinglist.core.data.di

import com.packinglist.core.data.repository.OfflinePackingListRepository
import com.packinglist.core.data.repository.OfflineTemplateRepository
import com.packinglist.core.data.repository.PackingListRepository
import com.packinglist.core.data.repository.TemplateRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface DataModule {
    @Binds
    fun bindPackingListRepository(repository: OfflinePackingListRepository): PackingListRepository

    @Binds
    fun bindTemplateRepository(repository: OfflineTemplateRepository): TemplateRepository
}
