package com.pracely.courier.api

import com.pracely.domain.courier.CourierProvider
import com.pracely.domain.model.TrackingNumber
import com.pracely.domain.model.TrackingSnapshot
import com.pracely.domain.result.DomainError
import com.pracely.domain.result.Outcome

/**
 * Shared helpers for courier adapters. No business parsing yet.
 */
abstract class BaseCourierProvider : CourierProvider {
    protected fun notImplemented(): Outcome<TrackingSnapshot> =
        Outcome.Failure(DomainError.Unsupported("${id.value} adapter not implemented yet"))

    protected fun normalizeTracking(trackingNumber: TrackingNumber): String =
        trackingNumber.value.trim()
}
