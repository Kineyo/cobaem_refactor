package com.cobaem.app.core.data.update

data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"
}

enum class UpdateReason {
    NEW_VERSION,
    SHA256_MISMATCH,
    UP_TO_DATE,
    LOCAL_NEWER,
    REMOTE_SHA_UNAVAILABLE
}

data class UpdateEvaluation(
    val shouldUpdate: Boolean,
    val reason: UpdateReason,
    val localSemVer: SemVer?,
    val remoteSemVer: SemVer?
)

object UpdateVersionEvaluator {
    private val HEX64_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val SHA_IN_TEXT_REGEX = Regex("([0-9a-fA-F]{64})")
    private val SHA_LABEL_BODY_REGEX = Regex(
        pattern = "sha-?256[\\s:=*`]+(?:sha256:)?([0-9a-fA-F]{64})",
        option = RegexOption.IGNORE_CASE
    )
    private val SEMVER_REGEX = Regex("^(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?$")

    fun normalizeVersionLabel(raw: String): String {
        val trimmed = raw.trim()
        val withoutV = if (trimmed.startsWith("v", ignoreCase = true) &&
            trimmed.length > 1 &&
            trimmed[1].isDigit()
        ) {
            trimmed.substring(1)
        } else {
            trimmed
        }
        return withoutV
            .substringBefore('-')
            .substringBefore('+')
            .trim()
    }

    fun parseSemVer(raw: String): SemVer? {
        val core = normalizeVersionLabel(raw)
        val match = SEMVER_REGEX.matchEntire(core) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        val patch = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        return SemVer(major, minor, patch)
    }

    fun normalizeSha256(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var s = raw.trim()
        if (s.startsWith("sha256:", ignoreCase = true)) {
            s = s.substring(7).trim()
        }
        return if (HEX64_REGEX.matches(s)) s.lowercase() else null
    }

    fun extractSha256FromChecksumText(text: String, apkFileName: String? = null): String? {
        val lines = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toList()
        if (lines.isEmpty()) return null

        if (!apkFileName.isNullOrBlank()) {
            val matchingLine = lines.firstOrNull { line ->
                line.contains(apkFileName, ignoreCase = true)
            }
            if (matchingLine != null) {
                val hash = SHA_IN_TEXT_REGEX.find(matchingLine)?.groupValues?.get(1)
                if (hash != null) return hash.lowercase()
            }
        }

        // Direct single hash line or first sha256sum entry
        for (line in lines) {
            val direct = normalizeSha256(line)
            if (direct != null) return direct
            val match = SHA_IN_TEXT_REGEX.find(line)?.groupValues?.get(1)
            if (match != null) return match.lowercase()
        }
        return null
    }

    fun extractSha256FromReleaseBody(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return SHA_LABEL_BODY_REGEX.find(body)?.groupValues?.get(1)?.lowercase()
    }

    fun evaluateUpdate(
        localVersionName: String,
        remoteTag: String,
        localSha256: String?,
        remoteSha256: String?
    ): UpdateEvaluation {
        val localVer = parseSemVer(localVersionName)
        val remoteVer = parseSemVer(remoteTag)
        val lSha = normalizeSha256(localSha256)
        val rSha = normalizeSha256(remoteSha256)

        if (localVer != null && remoteVer != null) {
            return when {
                remoteVer > localVer -> UpdateEvaluation(
                    shouldUpdate = true,
                    reason = UpdateReason.NEW_VERSION,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                remoteVer < localVer -> UpdateEvaluation(
                    shouldUpdate = false,
                    reason = UpdateReason.LOCAL_NEWER,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                lSha != null && rSha != null && lSha != rSha -> UpdateEvaluation(
                    shouldUpdate = true,
                    reason = UpdateReason.SHA256_MISMATCH,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                lSha != null && rSha != null -> UpdateEvaluation(
                    shouldUpdate = false,
                    reason = UpdateReason.UP_TO_DATE,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                else -> UpdateEvaluation(
                    shouldUpdate = false,
                    reason = UpdateReason.REMOTE_SHA_UNAVAILABLE,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
            }
        }

        // Fallback for non-SemVer tags
        val localNorm = normalizeVersionLabel(localVersionName)
        val remoteNorm = normalizeVersionLabel(remoteTag)
        return if (localNorm.equals(remoteNorm, ignoreCase = true)) {
            when {
                lSha != null && rSha != null && lSha != rSha -> UpdateEvaluation(
                    shouldUpdate = true,
                    reason = UpdateReason.SHA256_MISMATCH,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                lSha != null && rSha != null -> UpdateEvaluation(
                    shouldUpdate = false,
                    reason = UpdateReason.UP_TO_DATE,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
                else -> UpdateEvaluation(
                    shouldUpdate = false,
                    reason = UpdateReason.REMOTE_SHA_UNAVAILABLE,
                    localSemVer = localVer,
                    remoteSemVer = remoteVer
                )
            }
        } else {
            UpdateEvaluation(
                shouldUpdate = true,
                reason = UpdateReason.NEW_VERSION,
                localSemVer = localVer,
                remoteSemVer = remoteVer
            )
        }
    }
}
