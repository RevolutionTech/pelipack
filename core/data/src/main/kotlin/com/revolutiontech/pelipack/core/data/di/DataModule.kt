package com.revolutiontech.pelipack.core.data.di

import com.revolutiontech.pelipack.core.data.repository.OfflinePackingListRepository
import com.revolutiontech.pelipack.core.data.repository.OfflineTemplateRepository
import com.revolutiontech.pelipack.core.data.repository.PackingListRepository
import com.revolutiontech.pelipack.core.data.repository.TemplateRepository
import com.revolutiontech.pelipack.core.data.transfer.DataTransferRepository
import com.revolutiontech.pelipack.core.data.transfer.OfflineDataTransferRepository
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

    @Binds
    fun bindDataTransferRepository(repository: OfflineDataTransferRepository): DataTransferRepository
}
