# Currency Converter App Store draft

## Listing

| Field | Draft value |
| --- | --- |
| App name | Currency Converter by Stefan |
| Subtitle | Check prices abroad |
| Primary category | Travel |
| Secondary category | Utilities |
| Primary language | English (U.S.) |
| Price | Free |
| Platform | iPhone and iPad |

The iPhone and iPad app uses bundle ID `com.stefanbayne.currencyconverter` and displays Currency Converter on the Home Screen. [App Store Connect record](https://appstoreconnect.apple.com/apps/6843688162/distribution/info)

## Version 0.3.0

The iOS and iPadOS candidate is build `6`. On December 11, 2026, App Store Connect showed `0.3.0` as **Ready for Review**. The draft submission lists `0.3.0` (build `6`) as its one item ready to submit. App Store Connect showed `0.2.0` (build `4`) as **Ready for Distribution**. TestFlight also has `0.2.0` build `5`.

### What’s New

Save a destination’s exchange rate before you travel and check common prices offline. Scan a price tag, choose the price, and confirm the currencies before converting. Open Rate History to see 30 days of published rates and revisit a saved chart offline.

### App Review notes

Currency Converter is a free travel calculator for iPhone and iPad. It requires no account or location permission. Use an internet connection for the initial rate and rate history requests.

1. On first launch, tap **Start converting**. Select **Europe**, then tap **Explore**. Tap a currency pin or the download icon beside **Euro area**. Tap **Save for Offline** and open **Offline Prices**. The preview shows common euro amounts converted to the calculator’s **From** currency.
2. Open the calculator. Choose **CAD** and **EUR**, enter **20**, and tap **Convert**. Tap **Rate History** under the result and tap an earlier point. The chart shows the rate and its date.
3. Tap **Scan Price Tag**, then **Open Camera**. Allow camera access if prompted. Photograph a tag with a price such as **EUR 12.99**. Choose the price if there are several, confirm the amount and currencies, and tap **Use Price**. You can also enter the amount by hand. Tap **Convert** to calculate the result.
4. After saving a rate and opening a chart online, disconnect and relaunch the app. Return to the same destination and currency pair to reopen the offline prices and saved chart.

The app reads the photo on the device and discards it after recognition. It sends only currency codes and, for history, the date range to Frankfurter over HTTPS. Conversion calculations run on the device. **Privacy & Support** is below the calculator.

### Release checks

- Build `6` was archived from `185ba0c` on `master` using Xcode 27.2 and the iOS 27.2 SDK. Xcode exported a local Apple Distribution-signed IPA. Its signature, bundle ID, version, camera permission text, privacy manifest, and matching dSYM passed local checks.
- Xcode uploaded `0.3.0` build `6` on December 11, 2026. App Store Connect processed the build and accepted it in the `0.3.0` draft.
- The archived Release app passed five checks on a physical iPhone 17 Pro running iOS 27.3. It converted 20 CAD to 12.88 EUR, copied the result, and restored the selected pair after relaunch. It opened Rate History in both directions and selected an earlier point, saved and reopened EUR → GBP Offline Prices, opened the scanner camera, and applied a manually entered scanner amount.
- Stefan confirmed that scanning a price tag with the live camera worked on the installed build `6`.
- Verified the public privacy policy in Chrome on December 11, 2026. It covers optional camera access, on-device photo processing, saved data, and the date range sent for Rate History. [Privacy policy](https://currency-converter-help.neongrant3.chatgpt.site/#privacy)
- The iPad Pro 13-inch (M5) simulator running iPadOS 27.0 passed five Release checks. These covered live conversion, landscape browsing, Rate History, saving and reopening Offline Prices, and manual scanner entry.
- Shared host tests, Android release assembly, and Android release lint passed. The Android emulator also reopened a saved chart in airplane mode during development.
- App Store Connect has seven 1206 × 2622 iPhone screenshots and seven 2064 × 2752 iPad screenshots from build `6`. They include a conversion, Rate History, Offline Prices, Scan Price Tag, both map views, and the currency picker. The draft has the updated What’s New and App Review notes, and automatic release is selected. [Apple screenshot specifications](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications/)

### Before submission

- Open the draft submission and choose **Submit for Review** when ready.

## Version 0.2.0

Build `4` was archived from `fad4815` on `master` with Xcode 27.2 and exported with Apple Distribution signing. Xcode confirmed the upload, and App Store Connect accepted build `4` for the version. App Store Connect showed version `0.2.0` as **Ready for Distribution** on December 11, 2026.

- The physical iPhone 17 Pro running iOS 27.3 passed the region confirmation, currency preview, live 20 CAD to 12.86 EUR conversion, copy confirmation, and saved pair checks.
- The iPhone 17 Pro Max simulator on iOS 26.5 and iPad Pro 13-inch simulator on iPadOS 27.0 passed the same walkthrough. The iPad also passed the landscape map check.
- The shared tests passed, including the saved-rate fallback when the network request fails.
- App Store Connect has four updated iPhone medium display screenshots and four updated iPad 13-inch screenshots. The large iPhone display set is in the release package. App Review Information has `App-Review-Walkthrough.mp4`, recorded on the physical iPhone with build `4`. It shows the returning launch, region confirmation, currency preview, and live conversion.

### What’s New draft

Explore 158 currencies across six shaded terrain maps. Select a region, then tap Explore to see its currencies. Tap a map pin to preview a currency. Copy or share a conversion result, and use saved rates when you lose your connection.

## Previous release candidate

Version `0.1.0`, build `3`, was archived with Xcode 27.2 from commit `ccae022` on `master`. The archive used `CURRENT_PROJECT_VERSION=3` as a build setting override. Xcode exported the App Store-signed IPA after refreshing the provisioning profile. App Store Connect received build `3` and shows it as Ready to Submit.

The release configuration passed the portrait walkthrough on iPhone 17 Pro and iPad Pro 13-inch (M5) simulators running iOS and iPadOS 26.5. Both opened Europe from Explorer, converted 20 CAD to 12.89 EUR at the December 10, 2026 Frankfurter rate, and restored CAD to EUR after relaunch. The iPhone was locked during the initial capture attempt. A later build `3` recording on the iPhone 17 Pro covered Explorer, regional lists, and live conversions.

### Keywords

```
exchange,rates,money,calculator,foreign,dollar,euro,pound,yen,cad,usd,jpy,gbp,eur,trip,budget,price
```

### Description

How much is that meal, train ticket, or market find in your own currency? Choose from 158 currencies and enter the price.

• Explore six shaded terrain maps or search by name or code in the calculator. The maps and currency lists are available offline.

• Tap 5, 10, 20, 50, or 100 to check a common price, or enter your own amount.

• Swap the currencies, check the rate date, and copy or share your result.

Currency Converter uses Frankfurter reference rates for estimates. Convert once online to save the rate for that pair. If your connection drops, you can convert using the saved rate and see its date below the result.

## App Review notes

This is a free currency calculator for travelers. You can browse currencies offline. A currency pair needs one successful online conversion before the app can use its saved rate offline.

1. Open the app. On first launch, tap **Start converting** to open the map.
2. Select **Europe** on the map or in the region list, then tap the yellow **Explore** button. Choose **Euro area**. Set the source to **CAD**, tap **20**, and tap **Convert**. The result shows an amount in EUR, the Frankfurter rate date, and buttons to copy or share the result.
3. Close the app and turn off the internet connection. Reopen the app and tap **Continue with** for CAD → EUR. Enter a new amount and tap **Convert**. The result shows **Saved rate** and the date from the online conversion.
4. Tap **Privacy & Support** below the calculator to read the policy or contact support.

The app requires no account. The app sends the selected currency codes to Frankfurter over HTTPS. It calculates the converted amount on the device. Frankfurter permits commercial use of the default blended rates. [Frankfurter documentation](https://frankfurter.dev/#faq)

## Screenshot sequence

1. A completed CAD to EUR conversion with the rate date, Copy, and Share.
2. The world map with Europe selected and the Explore button visible.
3. The Europe map with the Euro area preview.
4. The currency picker.

The release package has PNGs at 1320 × 2868 for iPhone large display, 1206 × 2622 for iPhone medium display, and 2064 × 2752 for iPad 13-inch. [Apple screenshot specifications](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications/)

## Listing URLs

- [Support](https://currency-converter-help.neongrant3.chatgpt.site/#support)
- [Privacy policy](https://currency-converter-help.neongrant3.chatgpt.site/#privacy)

The iOS app opens the policy and contact information from **Privacy & Support** below Convert. [Apple platform version information](https://developer.apple.com/help/app-store-connect/reference/app-information/platform-version-information/) · [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/#privacy)
