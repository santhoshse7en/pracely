package com.pracely.android.ui.clipboard

import com.pracely.domain.repository.ShipmentReadRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The copied package Home offers to track. Kept for as long as the app runs, not per screen,
 * so an offer the user used or dismissed doesn't return when Home is opened again.
 */
@Singleton
class ClipboardOffers @Inject constructor(
    private val suggester: ClipboardSuggester,
    private val readRepository: ShipmentReadRepository,
) {

    private val _current = MutableStateFlow<ClipboardSuggestion?>(null)
    val current: StateFlow<ClipboardSuggestion?> = _current.asStateFlow()

    private var lastReadCopyAt: Long? = null

    /** From the last text read. Kept apart from [current] so a check cut short can finish later. */
    private var pending: ClipboardSuggestion? = null

    /**
     * Each copied text is read once, and only if it was copied recently, so Android's
     * "pasted from your clipboard" message doesn't show on every visit.
     */
    suspend fun check(copied: CopiedItem?, nowEpochMillis: Long = System.currentTimeMillis()) {
        pending = when {
            copied == null -> null
            copied.copiedAtEpochMillis == lastReadCopyAt -> pending
            nowEpochMillis - copied.copiedAtEpochMillis > MAX_AGE_MS -> null
            else -> {
                lastReadCopyAt = copied.copiedAtEpochMillis
                copied.read()?.takeIf { it.length <= MAX_LENGTH }
                    ?.let { suggester.suggestUnprompted(it, copied.copiedAtEpochMillis) }
            }
        }
        val isTracked = pending?.let {
            readRepository.findByTrackingNumber(it.trackingNumber, courierId = null) != null
        } ?: false
        if (isTracked) pending = null
        // Read again here, because the user may have dismissed it during the lookup.
        _current.value = pending
    }

    fun dismiss() {
        pending = null
        _current.value = null
    }

    private companion object {
        const val MAX_AGE_MS = 60 * 60 * 1_000L
        const val MAX_LENGTH = 2_000
    }
}
