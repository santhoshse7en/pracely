# Checks to run on Windows before 2.0.0

These couldn't be done on the Mac, either because its network inspects secure traffic (Zscaler) or because they need a phone and real packages. Everything here is for the `develop` branch, after [pull request 6](https://github.com/santhoshse7en/pracely/pull/6) is merged into it.

**Use a network without Zscaler or a company VPN.** Otherwise the same certificate errors appear and the results mean nothing.

**Keep real tracking numbers out of this file**, and out of screenshots, issues and commits. Write "Ekart: pass", not the number.

| Part | What it settles | Needs | Blocks 2.0.0? |
|---|---|---|---|
| 1. Full check | The project builds with Gradle 9.9.4 | PC | Yes, unless CI is green |
| 2. Courier formats | Courier websites still answer as expected | PC | Yes |
| 3. Real packages | Ekart and Trackon really update | PC, phone, real numbers | Yes |
| 4. Journey map | The map loads | PC, phone | Yes |
| 5. Update and phone checks | Updating from 1.0.6 keeps everything, and the app behaves on a phone | PC, phone | Yes |
| 6. Internal testing | The real Google Play update works | Phone, 2.0.0 uploaded | Yes, before Production |

Parts 1 to 5 can be done once that pull request is merged. Only part 6 has to wait until 2.0.0 is on Internal testing.

## Set up (once)

Install Git and Android Studio, then add Android SDK platform 37 in Android Studio's SDK Manager. Run everything below in **PowerShell**.

```powershell
git clone -c core.autocrlf=false -b develop https://github.com/santhoshse7en/pracely.git
cd pracely
```

`core.autocrlf=false` keeps the line endings as they are in the repository, so the formatting check doesn't trip over them.

Tell Gradle where Java and the Android SDK are. These are the usual locations; change them if yours differ:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path += ";$env:ANDROID_HOME\platform-tools"
```

They last until you close the window. Don't set a DTDC proxy in `local.properties`: the store build doesn't use one.

## 1. Full check with Gradle 9.9.4

On the Mac this passed with Gradle 9.6.1 only, because the 9.9.4 download was blocked.

```powershell
.\gradlew.bat spotlessCheck test detekt :app:lintRelease :app:assembleDebug :app:assembleRelease --continue
```

- [ ] It downloads Gradle 9.9.4 and ends with `BUILD SUCCESSFUL`

You can skip this part if [CI](https://github.com/santhoshse7en/pracely/actions/workflows/ci.yml) is green for the same commit, because it runs the same checks.

## 2. Courier formats

This asks 10 couriers about made-up numbers. No real number is needed.

```powershell
$env:PRACELY_LIVE_COURIER_CHECK = "true"
.\gradlew.bat :courier:testDebugUnitTest --tests '*LiveCourierFormatTest' --rerun
Get-Content courier\build\reports\courier-formats.md
Remove-Item Env:PRACELY_LIVE_COURIER_CHECK
```

Read the table even if the build succeeds. A courier marked **Not checked** doesn't fail the build.

- [ ] No courier says **Changed**
- [ ] No courier says **Not checked**. If one does, try again later or on another network

Copy the table into the results at the end. This doesn't replace part 3: it can't see a problem that only affects real packages.

## 3. Real packages on a phone

Turn on USB debugging on the phone, connect it and install the debug build. It installs next to the Play version and doesn't touch its data.

```powershell
.\gradlew.bat :app:assembleDebug
adb devices
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Use the phone's mobile data. Add a current package for each courier, refresh it, and compare it with the courier's own website.

| Courier | Courier detected or offered | Status matches website | Timeline matches website | Priority |
|---|---|---|---|---|
| Ekart | [ ] | [ ] | [ ] | **Must**: moved to a new address, no real package found yet |
| Trackon | [ ] | [ ] | [ ] | **Must**: never confirmed with a real package |
| Shadowfax | [ ] | [ ] | [ ] | Should: worked on a phone in December; repeat on the final version |
| Delhivery | [ ] | [ ] | [ ] | Should: worked on a phone in December; repeat on the final version |
| Blue Dart | [ ] | [ ] | [ ] | Should: worked on a phone in December; repeat on the final version |
| Zopoxo | [ ] | [ ] | [ ] | Should: paste its tracking link. Pracely picks the courier carrying the parcel, or Zopoxo when the number doesn't show it |

If you have no current Ekart or Trackon package, mark it "not tested". Its claim then has to come out of the [store listing](STORE_LISTING.md) before release.

- [ ] A pasted Myntra delivery message adds the package with the arrival date it promises
- [ ] A number typed in small letters shows in capitals, and adding it again says it's already there
- [ ] DTDC, India Post, ST Courier and Xpressbees open the courier's website instead of claiming to update in the app

## 4. Journey map

On the same phone, open a package that has scans from at least two places.

- [ ] **See on map** opens the map with its streets and place names, and the clock and battery stay readable
- [ ] In airplane mode, a map that can't load says so and offers to try again

## 5. Update from 1.0.6 and phone checks

This uses the `benchmark` build: the release build, signed with this PC's debug key so it can be installed directly.

**If the phone has Pracely from Google Play, save its data first.** The test build can't install over it, because the signing keys differ, and uninstalling deletes its packages. In the app, use **Settings → Export data** and check that the file is saved outside the app. Then uninstall Pracely. A spare phone avoids this.

Build both versions on the same PC, so that both get the same key:

```powershell
git switch --detach 76a3cae
.\gradlew.bat :app:assembleBenchmark
Copy-Item app\build\outputs\apk\benchmark\app-benchmark.apk ..\pracely-old.apk
git switch develop
.\gradlew.bat :app:assembleBenchmark
Copy-Item app\build\outputs\apk\benchmark\app-benchmark.apk ..\pracely-new.apk
```

`76a3cae` is the 1.0.6 release. Install it:

```powershell
adb install ..\pracely-old.apk
```

Open it and add a few packages, or import your backup. Rename one and make one a favorite. Then update without uninstalling:

```powershell
adb install -r ..\pracely-new.apk
```

Until the version is raised, both builds say 1.0.6. The new logo shows that the update worked.

**Update**

- [ ] The app opens, and every package, name, favorite and timeline is still there
- [ ] The new icon and launch screen appear

**Privacy**

- [ ] Airplane mode: a package refreshed earlier still opens
- [ ] Restart the phone: the packages are still there
- [ ] **Settings → Hide lock screen details** hides them in a real notification
- [ ] **Export data**, then **Delete all data**, then **Import data** brings everything back
- [ ] No tracking number in the log. Refresh a package, then run this with its number; it should print nothing:

```powershell
adb logcat -d | Select-String -SimpleMatch "TRACKING_NUMBER"
```

**Feel**

- [ ] TalkBack: add a package, open it, go back
- [ ] Largest text size: Home and the package screen are still usable
- [ ] Home scrolls smoothly, and Back from a package feels right
- [ ] Notifications arrive for real changes only

**Cold start**: run this 6 times, ignore the first, and note the middle `TotalTime` of the other 5.

```powershell
adb shell am force-stop com.pracely.android
adb shell am start-activity -W -n com.pracely.android/.MainActivity
```

- [ ] The middle value is 500 ms or less. This measures the first frame only
- [ ] The app can be used within about 1 second

When you finish, export if you want to keep anything, uninstall the test build and install Pracely from Google Play again. Then import your backup. Both versions use the same backup format, but keep your original file until you have checked the packages.

## 6. After 2.0.0 is on Internal testing

This is short, because part 5 covers the rest. Use a phone that has 1.0.6 **from Google Play** with a few packages saved, and export a backup first.

- [ ] Google Play offers 2.0.0 and updates without uninstalling
- [ ] Every package is still there, and one refreshes
- [ ] About shows 2.0.0

## Results

Fill this in and send it back.

| | |
|---|---|
| Date | |
| Commit (`git rev-parse --short HEAD`) | |
| Phone and Android version | |
| 1. Full check | |
| 2. Courier formats | |
| 3. Ekart | |
| 3. Trackon | |
| 3. Other couriers | |
| 4. Journey map | |
| 5. Update from 1.0.6 | |
| 5. Privacy and feel | |
| 5. Cold start, middle value | |
| 6. Google Play update | |

For anything that failed, add what you saw and any error text, with tracking numbers removed.
