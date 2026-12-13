# Currency Converter for Android and iOS

On first launch, tap the coin to make its halo pulse. Start converting opens the world map. On later cold launches, the coin spins for half a second before the map opens. Select a region using a map pin or a list entry. Both show the selection, and the yellow Explore button names the region before you open it. On the regional map, tap a pin to preview its currency. When you open the home screen without picking a region, Continue with opens the calculator with the last selected pair.

Enter an amount or choose a preset, select two currencies, and tap Convert. Search the picker by name or code. After a conversion, Copy puts the converted amount and currency code on the clipboard. Share opens the system share sheet with both amounts and the rate date when available. Changing an input clears the result and cancels any rate request in progress.

On iOS, tap **Scan Price Tag** to open the scanner page. Tap **Open Camera** to photograph one tag or enter the amount by hand. Choose a price if the tag shows more than one, check the amount and both currencies, and tap **Use Price** to fill the calculator.

Photos are read on the device. Recognition has a five-second limit after capture. If it takes too long, the scanner stops waiting and lets you retry or enter the amount manually. A finished scan with no prices shows a separate message. Closing the scanner cancels the scan, and late results cannot replace a newer scan or a manually entered amount.

The Android app uses Jetpack Compose and the iOS app uses SwiftUI. Both render state from the shared Kotlin ViewModel. Shared domain code validates the amount and applies the rate. The data layer decodes Frankfurter responses and maps them to domain quotes. The app remembers the last selected pair when it reopens, with an empty amount field.

The iOS [PriceTagScanModel](iosApp/CurrencyConverter/PriceTagScanModel.swift) owns scan state, its deadline, and cancellation; [PriceTagTextRecognition](iosApp/CurrencyConverter/PriceTagTextRecognition.swift) runs Vision recognition off the main actor. Shared [price parsing](shared/src/commonMain/kotlin/com/stefanbayne/currencyconverter/domain/PriceTagAmounts.kt) handles localized digits, currency codes, and ambiguous decimal or grouping separators.

Scanner tasks use `Task.scoped(to:operation:onSuccess:onFailure:)` with a ViewModel-owned `ViewModelTaskScope`. The scope tracks tasks and cancels outstanding work during cleanup or when released. Main-actor success and failure callbacks keep weak ViewModel captures visible; cancellation skips both callbacks. The screen still calls the model’s cleanup when dismissed.

## Theme and components

Both apps center the intro and calculator in the available space. They scroll when the keyboard or larger text reduces that space. The amount and source currency sit in the upper part of the card, and the converted amount and target currency sit in the charcoal section. The rate date or status appears below the card, followed by Copy and Share when a result is available. In a regular-width iPad window, the form is wider and the heading and amounts use larger type.

Update the corresponding theme on both platforms when changing the palette, typography, spacing, or shapes. Keep calculator components in the platform component files. Compare both apps on physical devices before choosing type sizes. Compose uses sp and SwiftUI uses Dynamic Type so text follows the user's font setting.

- Android theme and controls are in [ConverterTheme.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterTheme.kt) and [ConverterComponents.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterComponents.kt).
- iOS theme and controls are in [ConverterTheme.swift](iosApp/CurrencyConverter/ConverterTheme.swift) and [ConverterComponents.swift](iosApp/CurrencyConverter/ConverterComponents.swift).

Android motion helpers are in [ConverterAnimationExtensions.kt](androidApp/src/main/kotlin/com/stefanbayne/currencyconverter/ConverterAnimationExtensions.kt). The intro uses the [MotionLayout scene](androidApp/src/main/res/xml/intro_coin_motion.xml) and the loading coins use XML animations. SwiftUI curves and coin poses are in [Animation+AppMotion.swift](iosApp/CurrencyConverter/Animation+AppMotion.swift). The views decide when to start and stop each animation. Both launch icons use the gold coin from the intro.

Both apps bundle the world map and six regional maps. Each regional marker represents a currency’s destination or a representative location for a shared currency. The marker positions use [Natural Earth’s map units](https://www.naturalearthdata.com/downloads/10m-cultural-vectors/10m-admin-0-details/). The maps use [Natural Earth I shaded relief](https://www.naturalearthdata.com/downloads/50m-raster-data/50m-natural-earth-1/) at 1:50m, with the terrain cropped to match the marker coordinates.

The selected pin has an expanding ring. Other yellow dots grow and settle on a staggered cycle, with a slightly larger pulse on regional maps. Pin motion follows the device’s motion settings.

The [Atlas artwork](map-art/atlas) preserves the iPhone comparison build’s world and regional maps for a future offline map option.

## Exchange rates

[Frankfurter v2](https://frankfurter.dev/#faq) permits commercial use of its default blended rates and requires no API key. The app sends the two currency codes over HTTPS and multiplies the amount on-device. It shows the date returned by Frankfurter. These are reference rates, and the public service has no uptime guarantee.

After a rate lookup succeeds, the app saves the rate and its date on the device for that currency pair. If a later request fails because of a connection problem, the app uses the saved rate and shows its date under the result.

Before traveling, tap a destination pin or the download icon next to a currency. Tap **Save for Offline** to save the rate from the destination currency to the calculator's **From** currency. Open **Offline Prices** to see what 5, 10, 20, 50, and 100 cost in your home currency. The table and rate date are available the next time you open the destination, even without a connection.

Tap **Rate History** below the calculator result to see the last 30 days of published rates for the selected pair. Tap the chart to see an earlier rate. The app saves the last chart you opened for each direction. When a refresh fails, **Saved rate** shows the date of the newest rate in the saved chart.

The picker and region map share a bundled list of 158 currencies, including 43 in Africa. You can browse and search the catalog offline. New exchange rates use Frankfurter’s free public API.

## Build and test

Use JDK 21 and Android SDK 36. From the repository root, run:

```sh
./gradlew -p kmp :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug
```

Open `kmp/` in Android Studio to run the Android app. For iOS, open `kmp/iosApp/CurrencyConverter.xcodeproj` in Xcode and run the CurrencyConverter scheme. Xcode builds the shared Kotlin framework with the repository Gradle wrapper. Use an Apple silicon Mac for simulator builds. Physical-device builds require a development team and a provisioning profile for the bundle ID.

On a fresh install, watch the coin and bubbles through more than one turn, tap the coin, then tap Start converting. Reopen the app and confirm it opens at the region map. Select Europe from the map, then select Asia from the list. Check that both selections keep you on the home screen and that the yellow button reads Explore Asia. Tap it and select JPY. Check that the calculator uses JPY as the destination. Reopen the app and check that Continue with opens the calculator with the selected pair. Choose CAD and USD and convert 100. Check that the result has a rate date. Search for EUR, swap the pair, and check that the previous result clears. Select the same currency on both sides and check that the conversion works without a rate request. Try an empty and a negative input, then enter a valid amount and retry. At larger text sizes, check that the calculator and picker remain readable and scroll where needed.

Convert between two different currencies online. Close the app, turn off the connection, and reopen it. Check that Continue with shows the selected pair and opens the calculator. Enter a new amount and tap Convert. The result should show “Saved rate” and the date from the online conversion.

On iPhone or iPad, scan a clear price tag and confirm that **Use Price** fills the calculator. Then photograph something without a price. It should show the no-price message when recognition finishes, or stop waiting after five seconds and show the retry message. Enter an amount after a timeout and check that it stays in the field. Close the scanner during recognition, reopen it, and confirm that the previous scan does not appear.

## Release notes and privacy

[App Store draft and release history](APP_STORE.md) records the listing copy and dated delivery checks. Confirm the next build number, signing settings, and current submission state before preparing a release. Archive the app and verify the scanner on a physical device before submitting a new build.

[Privacy and support](PRIVACY.md) describes camera use, on-device photo recognition, saved rates and history, and the data sent for rate requests. The app links to the [public privacy policy](https://currency-converter-help.neongrant3.chatgpt.site/#privacy) from **Privacy & Support**. Support contact: [stefanbusiness95@gmail.com](mailto:stefanbusiness95@gmail.com).
