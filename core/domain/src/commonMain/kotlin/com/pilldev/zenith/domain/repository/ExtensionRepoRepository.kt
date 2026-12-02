package com.pilldev.zenith.domain.repository

import kotlinx.coroutines.flow.StateFlow

public interface ExtensionRepoRepository {
    public val repositories: StateFlow<List<String>>

    public suspend fun addRepository(url: String): Boolean

    public suspend fun removeRepository(url: String): Boolean

    public suspend fun getAllRepositories(): List<String>
}
