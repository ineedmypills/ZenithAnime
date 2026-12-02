package com.pilldev.zenith.domain.repository

import arrow.core.Either
import com.pilldev.zenith.domain.model.DomainError
import com.pilldev.zenith.domain.model.ProviderCatalogIndex

public interface ProviderCatalogRepository {
    public suspend fun fetchCatalog(indexUrl: String): Either<DomainError, ProviderCatalogIndex>
}
