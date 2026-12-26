package io.github.saidur1004.kothakey.ime

/**
 * Thread-safe, in-memory Voice Commit handoff store with strict 20s TTL and
 * field/package matching so voice transcripts NEVER leak into Password/OTP or wrong apps.
 */
data class PendingVoiceCommit(
    val targetPackageName: String?,
    val targetFieldId: Int,
    val targetInputType: Int,
    val createdAtMs: Long,
    val text: String,
)

sealed interface VoiceCommitResolution {
    data object None : VoiceCommitResolution
    data object BlockedSensitive : VoiceCommitResolution
    data class AutoInsert(val text: String) : VoiceCommitResolution
    data class ShowPasteChip(val text: String) : VoiceCommitResolution
}

object PendingVoiceCommitStore {
    const val DEFAULT_TTL_MS: Long = 20_000L

    @Volatile
    private var pending: PendingVoiceCommit? = null

    fun stage(commit: PendingVoiceCommit) {
        if (commit.text.isBlank()) return
        pending = commit
    }

    fun clear() {
        pending = null
    }

    fun peekValid(nowMs: Long, ttlMs: Long = DEFAULT_TTL_MS): PendingVoiceCommit? {
        val current = pending ?: return null
        if ((nowMs - current.createdAtMs) > ttlMs) {
            pending = null
            return null
        }
        return current
    }

    fun resolveForField(
        packageName: String?,
        fieldId: Int,
        inputType: Int,
        isSensitiveField: Boolean,
        nowMs: Long,
        ttlMs: Long = DEFAULT_TTL_MS,
    ): VoiceCommitResolution {
        val current = peekValid(nowMs, ttlMs) ?: return VoiceCommitResolution.None
        if (isSensitiveField) {
            return VoiceCommitResolution.BlockedSensitive
        }

        val samePackage = !current.targetPackageName.isNullOrEmpty() &&
            current.targetPackageName == packageName
        val sameField = (current.targetFieldId != 0 && current.targetFieldId == fieldId) ||
            (current.targetInputType == inputType)

        return if (samePackage && sameField) {
            pending = null
            VoiceCommitResolution.AutoInsert(current.text)
        } else {
            VoiceCommitResolution.ShowPasteChip(current.text)
        }
    }

    fun consumePasteChip(nowMs: Long, ttlMs: Long = DEFAULT_TTL_MS): String? {
        val current = peekValid(nowMs, ttlMs) ?: return null
        pending = null
        return current.text
    }
}
