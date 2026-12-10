# Currency Converter MVP

On first launch, the coin turns clockwise while two bubbles orbit counterclockwise. Tap the coin to make its halo pulse. Start converting becomes available after 1.5 seconds and opens the region map. The drawer under the map shows how many currencies each region has. The map and drawer highlight the current destination region. Select a region from either place, then choose a currency to set the calculator’s destination. Continue with opens the calculator with the selected pair. The initial pair is CAD and USD. Enter an amount or pick 5, 10, 20, 50, or 100, choose or swap currencies, and tap Convert. Search currencies by code or name. A same-currency conversion works offline. Changing inputs clears the result and cancels any request in progress. The round Swap control turns once when a rate request starts. Two small coins bob and spin until the request completes, and loading stays visible for at least one second. If the service limits requests, the app asks the traveler to wait a moment before trying again.

The Android app uses Jetpack Compose and the iOS app uses SwiftUI. Both render state from the shared Kotlin ViewModel. Shared domain code validates the amount and applies the rate. The data layer decodes Frankfurter responses and maps them to domain quotes. The app remembers the last selected pair when it reopens, with an empty amount field.

## Theme and components

Both apps center the intro and calculator in the available space. They scroll when the keyboard or larger text reduces that space. The calculator uses one conversion card. In a regular-width iPad window, the form is wider and the heading and amounts use larger type. The amount uses an underline and sits beside the source currency in the upper section. The result, target currency, and rate date sit in the charcoal section. The swap control sits between the currency selectors, and the amber Convert button sits below the card. The picker opens as a searchable sheet.

Update the corresponding theme on both platforms when changing the palette, typography, spacing, or shapes. Keep calculator components in the platform component files. Compare both apps on physical devices before choosing type sizes. Compose uses sp and SwiftUI uses Dynamic Type so text follows the user's font setting.

- Android theme and controls are in [ConverterTheme.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterTheme.kt) and [ConverterComponents.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterComponents.kt).
- iOS theme and controls are in [ConverterTheme.swift](iosApp/CurrencyConverter/ConverterTheme.swift) and [ConverterComponents.swift](iosApp/CurrencyConverter/ConverterComponents.swift).

Android motion helpers are in [ConverterAnimationExtensions.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterAnimationExtensions.kt). The intro uses the [MotionLayout scene](androidApp/src/main/res/xml/intro_coin_motion.xml) and the loading coins use XML animations. SwiftUI curves and coin poses are in [Animation+AppMotion.swift](iosApp/CurrencyConverter/Animation+AppMotion.swift). The views decide when to start and stop each animation. Both launch icons use the gold coin from the intro.

The home map is bundled with both apps. The land outlines come from [Natural Earth’s public-domain 1:110m land data](https://github.com/nvkelso/natural-earth-vector/blob/v5.1.2/geojson/ne_110m_land.geojson).

## Exchange rates

[Frankfurter v2](https://frankfurter.dev/#faq) permits commercial use of its default blended rates and requires no API key. The app sends the two currency codes over HTTPS and multiplies the amount on-device. It shows the date returned by Frankfurter. These are reference rates, and the public service has no uptime guarantee.

After a rate lookup succeeds, the app saves the rate and its date on the device for that currency pair. If a later request fails because of a connection problem, the app uses the saved rate and shows its date under the result. Convert once online in the direction you plan to use offline.

The picker lists current currencies from the previous calculator. The euro replaces the retired Croatian kuna and Bulgarian lev.

## Build and test

Use JDK 21 and Android SDK 36. From the repository root, run:

```sh
./gradlew -p kmp :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

Open `kmp/` in Android Studio to run the Android app. For iOS, open `iosApp/CurrencyConverter.xcodeproj` in Xcode and run the CurrencyConverter scheme. Xcode builds the shared Kotlin framework with the repository Gradle wrapper. This MVP was built with Xcode 27.1 for a physical iPhone. Use an Apple silicon Mac for simulator builds. Physical-device builds require a development team and a provisioning profile for the bundle ID.

On a fresh install, watch the coin and bubbles through more than one turn, tap the coin, then tap Start converting. Reopen the app and confirm it opens at the region map. Open Europe from a map pin and select EUR. Check that the calculator uses EUR as the destination, then return home. Open Asia from the region list and select JPY. Return home and check that Continue with opens the calculator with the selected pair. Choose CAD and USD and convert 100. Check that the result has a rate date. Search for EUR, swap the pair, and check that the previous result clears. Select the same currency on both sides and check that the conversion works without a rate request. Try an empty and a negative input, then enter a valid amount and retry. At larger text sizes, check that the calculator and picker remain readable and scroll where needed.

Convert between two different currencies online. Close the app, turn off the connection, and reopen it. Check that Continue with shows the selected pair and opens the calculator. Enter a new amount and tap Convert. The result should show “Saved rate” and the date from the online conversion.

## App Store path

The exchange-rate API is separate from build delivery. Apple accepts signed builds through Xcode Organizer or Transporter. Its [Build Uploads API](https://developer.apple.com/documentation/appstoreconnectapi/build-uploads) is an option for automation. See [Apple’s build upload instructions](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds/) and [current SDK requirements](https://developer.apple.com/support/upcoming-requirements/).

Before TestFlight or submission, confirm the bundle ID and signing team in App Store Connect and choose the next build number. Publish a privacy policy, link it in the app and App Store Connect, and verify the privacy answers and manifest requirements against the archive. Frankfurter documents its handling of request data in its FAQ. Review the submitted feature set against Apple’s minimum-functionality guideline for a standalone app. [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/)
