package com.pracely.android.feature.review

import android.app.Activity
import com.google.android.gms.tasks.Task
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import timber.log.Timber
import kotlin.coroutines.resume

/**
 * Opens Google Play's own rating card. Play decides whether it really appears and never says.
 * Returns false when Play is unavailable, so a later delivery can try again.
 */
suspend fun launchInAppReview(activity: Activity): Boolean {
    val manager = ReviewManagerFactory.create(activity)
    val info = manager.requestReviewFlow().resultOrNull() ?: return false
    // Not awaited: the card can stay open for as long as the user likes.
    manager.launchReviewFlow(activity, info)
    return true
}

private suspend fun <T : Any> Task<T>.resultOrNull(): T? = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!task.isSuccessful) Timber.d(task.exception, "In-app review unavailable")
        continuation.resume(if (task.isSuccessful) task.result else null)
    }
}
