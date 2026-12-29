package io.github.saidur1004.kothakey.ime

/**
 * Thread-safe, in-memory Voice Commit handoff store with strict 20s TTL and
 * field/package matching so voice transcripts NEVER leak into Password/OTP or wrong apps.
 *
 * Also carries short-TTL (8s) [PendingVoiceStatus] feedback so errors/cancellations/timeouts
 * from [VoiceBridgeActivity] surface clear inline guidance instead of failing silently.
 */
data class PendingVoiceCommit(
    val targetPackageName: String?,
    val targetFieldId: Int,
    val targetInputType: Int,
    val createdAtMs: Long,
    val text: String,
)

enum class VoiceBridgeFailureReason {
    CANCELLED,
    EMPTY_RESULT,
    NO_MATCH,
    NETWORK_OR_OFFLINE_ERROR,
    AUDIO_ERROR,
    UNAVAILABLE,
    TIMEOUT,
}

data class PendingVoiceStatus(
    val reason: VoiceBridgeFailureReason,
    val locale: String,
    val createdAtMs: Long,
)

sealed interface VoiceCommitResolution {
    data object None : VoiceCommitResolution
    data object BlockedSensitive : VoiceCommitResolution
    data class AutoInsert(val text: String) : VoiceCommitResolution
    data class ShowPasteChip(val text: String) : VoiceCommitResolution
}

object PendingVoiceCommitStore {
    const val DEFAULT_TTL_MS: Long = 60_000L
    const val STATUS_TTL_MS: Long = 8_000L

    @Volatile
    private var pending: PendingVoiceCommit? = null

    @Volatile
    private var lastStatus: PendingVoiceStatus? = null

    fun stage(commit: PendingVoiceCommit) {
        val cleaned = commit.text.trim()
        if (cleaned.isEmpty()) return
        pending = commit.copy(text = cleaned)
        lastStatus = null
    }

    fun stageStatus(status: PendingVoiceStatus) {
        lastStatus = status
    }

    fun consumeStatus(nowMs: Long, ttlMs: Long = STATUS_TTL_MS): PendingVoiceStatus? {
        val current = lastStatus ?: return null
        lastStatus = null
        if ((nowMs - current.createdAtMs) > ttlMs) {
            return null
        }
        return current
    }

    fun clear() {
        pending = null
        lastStatus = null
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
            (current.targetFieldId == 0 && fieldId == 0 && current.targetInputType == inputType)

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
