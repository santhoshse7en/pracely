package com.pracely.baselineprofile

import android.os.Build
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code that opening the app, adding a package and reading it need, so Android can
 * compile it at install time.
 *
 * The packages it adds are made up. They use DTDC, which the app never contacts unless a proxy is
 * set in `local.properties`, so generate the profile without one.
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() = rule.collect(
        packageName = PACKAGE,
        includeInStartupProfile = true,
    ) {
        pressHome()
        startActivityAndWait()
        find(HOME)
        find(TRACK)
    }

    @Test
    fun addAndReadPackage() = rule.collect(packageName = PACKAGE) {
        allowNotifications()
        pressHome()
        startActivityAndWait()

        find(HOME)
        find(TRACK).click()
        find(By.clazz("android.widget.EditText")).text = madeUpNumber()
        // The button moves when the courier is found, so press it once the screen has settled.
        find(By.text("Recognized automatically"))
        device.waitForIdle()
        find(TRACK).click()

        // The package screen opens by itself.
        find(By.desc("More options"))
        scrollDownAndUp()
        device.pressBack()

        find(HOME)
        scrollDownAndUp()
    }

    /** Adding a package asks for this, and the question would cover the app. */
    private fun MacrobenchmarkScope.allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            device.executeShellCommand("pm grant $PACKAGE android.permission.POST_NOTIFICATIONS")
        }
    }

    private fun MacrobenchmarkScope.find(selector: BySelector): UiObject2 =
        checkNotNull(device.wait(Until.findObject(selector), WAIT_MILLIS)) { "Not on screen: $selector" }

    /** Swipes rather than looking for a list: a new package can fit on the screen, with nothing to scroll. */
    private fun MacrobenchmarkScope.scrollDownAndUp() {
        val middle = device.displayWidth / 2
        val low = device.displayHeight * 2 / 3
        val high = device.displayHeight / 3
        device.swipe(middle, low, middle, high, SWIPE_STEPS)
        device.waitForIdle()
        device.swipe(middle, high, middle, low, SWIPE_STEPS)
        device.waitForIdle()
    }

    /** Different every time, because the app refuses to add the same number twice. */
    private fun madeUpNumber(): String = "D" + System.currentTimeMillis().toString().takeLast(8)

    private companion object {
        const val PACKAGE = "com.pracely.android"
        const val WAIT_MILLIS = 10_000L
        const val SWIPE_STEPS = 10

        /** Only Home has it. The button below is on the Add screen too. */
        val HOME: BySelector = By.desc("Search packages")
        val TRACK: BySelector = By.text("Track package")
    }
}
