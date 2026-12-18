package uz.promo.selling.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uz.promo.selling.data.location.BrowseLocationProvider
import uz.promo.selling.data.location.DefaultLocationTracker
import uz.promo.selling.data.repository.DefaultBrowseRepository
import uz.promo.selling.data.repository.DefaultListingPhotoPreparer
import uz.promo.selling.domain.repository.ListingPhotoPreparer
import uz.promo.selling.domain.repository.BrowseLocation
import uz.promo.selling.domain.repository.BrowseRepository
import uz.promo.selling.data.repository.NetworkRepositoryImpl
import uz.promo.selling.domain.repository.LocationTracker
import uz.promo.selling.domain.repository.NetworkRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds
    abstract fun bindListingPhotoPreparer(preparer: DefaultListingPhotoPreparer): ListingPhotoPreparer

    @Binds
    abstract fun bindBrowseRepository(repository: DefaultBrowseRepository): BrowseRepository

    @Binds
    abstract fun bindBrowseLocation(provider: BrowseLocationProvider): BrowseLocation

    @Binds
    @Singleton
    abstract fun bindRepository(
        repositoryImpl: NetworkRepositoryImpl
    ): NetworkRepository

    @Binds
    @Singleton
    abstract fun bindLocationTracker(
        defaultLocationTracker: DefaultLocationTracker
    ): LocationTracker


}
