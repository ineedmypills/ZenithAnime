package com.pilldev.zenith.domain.testing

import com.pilldev.zenith.domain.repository.ExtensionRepoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

public class FakeExtensionRepoRepository(
    initialRepos: List<String> = emptyList(),
) : ExtensionRepoRepository {
    private val _repositories = MutableStateFlow(initialRepos)
    override val repositories: StateFlow<List<String>> = _repositories.asStateFlow()

    override suspend fun addRepository(url: String): Boolean {
        if (url.isBlank() || _repositories.value.contains(url)) return false
        _repositories.value = _repositories.value + url
        return true
    }

    override suspend fun removeRepository(url: String): Boolean {
        if (!_repositories.value.contains(url)) return false
        _repositories.value = _repositories.value - url
        return true
    }

    override suspend fun getAllRepositories(): List<String> = _repositories.value
}
