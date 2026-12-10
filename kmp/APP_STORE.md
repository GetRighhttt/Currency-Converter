# Currency Converter App Store draft

## Listing

| Field | Draft value |
| --- | --- |
| App name | Currency Converter (preferred, pending App Store Connect availability) |
| Subtitle | Check prices abroad |
| Primary category | Travel |
| Secondary category | Utilities |
| Primary language | English (U.S.) |
| Price | Free |
| Platform | iPhone and iPad |

The iPhone and iPad app uses bundle ID `com.stefanbayne.currencyconverter` and displays Currency Converter on the Home Screen. Update the App Store name on the existing record. [App Store Connect record](https://appstoreconnect.apple.com/apps/6843688162/distribution/info) · [Apple’s app information guide](https://developer.apple.com/help/app-store-connect/reference/app-information/app-information/)

## Release candidate

Version `0.1.0`, build `3`, was archived with Xcode 27.2 from commit `ccae022` on `master`. The archive used `CURRENT_PROJECT_VERSION=3` as a build setting override. Xcode exported the App Store-signed IPA after refreshing the provisioning profile. Check the current draft and build number in App Store Connect before upload.

The release configuration passed the portrait walkthrough on iPhone 17 Pro and iPad Pro 13-inch (M5) simulators running iOS and iPadOS 26.5. Both opened Europe from Explorer, converted 20 CAD to 12.89 EUR at the December 10, 2026 Frankfurter rate, and restored CAD to EUR after relaunch. The physical iPhone accepted the build but was locked during capture. The release walkthrough covered the online conversion and saved pair.

### Keywords

```
exchange,rates,money,calculator,foreign,dollar,euro,pound,yen,cad,usd,jpy,gbp,eur,trip,budget,price
```

### Description

How much is that meal, train ticket, or market find in your own currency? Pick a region on the map, choose a currency, and enter the price.

• Browse currencies by region or search by name or code in the calculator.

• Tap 5, 10, 20, 50, or 100 to check a common price, or enter your own amount.

• Swap the currencies with one tap and see the date of the exchange rate beneath your result.

Currency Converter uses Frankfurter reference rates for estimates. Convert once online to save the rate for that pair. If your connection drops, you can convert using the saved rate and see its date below the result.

## App Review notes

This is a free currency calculator for travelers. You can browse currencies offline. A currency pair needs one successful online conversion before the app can use its saved rate offline.

1. Open the app. On first launch, tap **Start converting** to open the map.
2. Select **Europe** on the map or in the region list, then choose **Euro area**. Leave **CAD** as the source, tap **20**, and tap **Convert**. The result shows an amount in EUR and the Frankfurter rate date.
3. Close the app and turn off the internet connection. Reopen the app and tap **Continue with** for CAD → EUR. Enter a new amount and tap **Convert**. The result shows **Saved rate** and the date from the online conversion.
4. Tap **Privacy & Support** below the calculator to read the policy or contact support.

The app requires no account. The app sends the selected currency codes to Frankfurter over HTTPS. It calculates the converted amount on the device. Frankfurter permits commercial use of the default blended rates. [Frankfurter documentation](https://frankfurter.dev/#faq)

## Screenshot sequence

1. Show a completed CAD to EUR conversion with the rate date visible.
2. Show Explorer with the map and region list.
3. Show the Europe currency list.

The screenshot package has three 1206 × 2622 iPhone 17 Pro PNGs for the Dynamic Island medium display slot and three 2064 × 2752 iPad Pro PNGs for the 13-inch slot. Both sets use portrait orientation. [Apple screenshot specifications](https://developer.apple.com/help/app-store-connect/reference/app-information/screenshot-specifications/)

## Listing URLs

- [Support](https://currency-converter-help.neongrant3.chatgpt.site/#support)
- [Privacy policy](https://currency-converter-help.neongrant3.chatgpt.site/#privacy)

The iOS app opens the policy and contact information from **Privacy & Support** below Convert. [Apple platform version information](https://developer.apple.com/help/app-store-connect/reference/app-information/platform-version-information/) · [App Review Guidelines](https://developer.apple.com/app-store/review/guidelines/#privacy)
