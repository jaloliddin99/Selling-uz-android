package uz.promo.selling.di

import uz.promo.selling.data.repository.DefaultSearchAlerts
import uz.promo.selling.domain.repository.SearchAlerts
import uz.promo.selling.data.repository.DeviceListingDrafts
import uz.promo.selling.domain.drafts.ListingDrafts
import uz.promo.selling.data.repository.DraftAccount
import uz.promo.selling.data.repository.SessionDraftAccount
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
    abstract fun bindDraftAccount(account: SessionDraftAccount): DraftAccount

    @Binds
    abstract fun bindListingDrafts(repository: DeviceListingDrafts): ListingDrafts

    @Binds
    abstract fun bindSearchAlerts(repository: DefaultSearchAlerts): SearchAlerts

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
