package com.pilldev.zenith.data

import kotlinx.serialization.Serializable

@Serializable
internal data class DriveFile(
    val id: String,
    val name: String,
)

@Serializable
internal data class FileListResponse(
    val files: List<DriveFile>,
)

@Serializable
internal data class GoogleTokenResponse(
    val access_token: String,
    val refresh_token: String? = null,
    val expires_in: Long = 3600L,
    val token_type: String? = null,
)

@Serializable
internal data class GoogleUserInfoResponse(
    val sub: String? = null,
    val name: String? = null,
    val given_name: String? = null,
    val picture: String? = null,
    val email: String? = null,
)
