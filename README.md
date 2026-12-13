# Currency Converter

![Gold dollar and silver euro coins over a relief map with an arc linking North America and Europe](docs/currency-converter-header.jpg)

The [Kotlin Multiplatform app](kmp/README.md) runs on Android, iPhone, and iPad. Browse 158 currencies on the map or search by name or code. Enter an amount or choose a preset, convert it using a Frankfurter reference rate, and copy or share the result.

Save a destination rate to check common prices offline, or open Rate History for 30 days of published rates. On iPhone and iPad, photograph a price tag, confirm the amount and currencies, and use the price in the calculator. Photo recognition has a five-second limit; after a timeout, you can try another photo or enter the amount manually.

## Explore currencies

Select a region on the world map or in the list, then tap the yellow Explore button to see its currencies. Tap a pin to preview its currency, then open the calculator. The shaded terrain maps and currency catalog are bundled with the app, and a rate saved for a currency pair can be used offline.

<p>
  <img src="docs/screenshots/kmp/world-map.png" width="240" alt="World terrain map and six currency regions on iPhone" />
  <img src="docs/screenshots/kmp/regional-map.png" width="240" alt="Africa terrain map with Cabo Verde selected on iPhone" />
</p>

## Light and dark mode

<table>
  <thead>
    <tr><th>Device</th><th>Light</th><th>Dark</th></tr>
  </thead>
  <tbody>
    <tr>
      <th scope="row">iPhone</th>
      <td><img src="docs/screenshots/kmp/iphone-light.png" width="240" alt="iPhone calculator in light mode" /></td>
      <td><img src="docs/screenshots/kmp/iphone-dark.png" width="240" alt="iPhone calculator in dark mode" /></td>
    </tr>
    <tr>
      <th scope="row">Android</th>
      <td><img src="docs/screenshots/kmp/android-light.png" width="240" alt="Android calculator in light mode" /></td>
      <td><img src="docs/screenshots/kmp/android-dark.png" width="240" alt="Android calculator in dark mode" /></td>
    </tr>
    <tr>
      <th scope="row">iPad</th>
      <td><img src="docs/screenshots/kmp/ipad-light.png" width="240" alt="iPad calculator in light mode" /></td>
      <td><img src="docs/screenshots/kmp/ipad-dark.png" width="240" alt="iPad calculator in dark mode" /></td>
    </tr>
  </tbody>
</table>

## Original Android app

The original app in `app/` uses XML layouts and APILayer exchange rates.

<p align="center">
  <img src="docs/screenshots/converter.png" width="46%" alt="Calculator showing the amount, currency controls, and conversion result" />
  <img src="docs/screenshots/currency-picker.png" width="46%" alt="Currency picker showing search results by currency name and code" />
</p>

### Features

- The app opens to the calculator with CAD and USD selected.
- Search for currencies by name or code and swap the selected pair in one tap.
- Exchange rates come from the APILayer Exchange Rates Data API. Same-currency conversions work offline.
- Results clear when the amount or currency pair changes. The calculator shows amount errors beside the field and connection errors in the result area.
- Light and dark themes support Android font scaling and announce result updates to screen readers.

### Built with

- Kotlin and XML layouts
- Material Components and ConstraintLayout
- MVVM with a repository layer
- StateFlow and Kotlin coroutines
- Retrofit, OkHttp, and Gson
- Dagger Hilt with KSP
- Jetpack Navigation with Safe Args and View Binding
- Gradle Kotlin DSL and R8

### Requirements

- Android Studio with JDK 25
- Android SDK 37
- An APILayer Exchange Rates Data API key
- Android 8.0 (API 26) or newer for the target device

### Setup

1. Clone the repository:

   ```bash
   git clone git@github.com:GetRighhttt/Currency-Converter.git
   cd Currency-Converter
   ```

2. Add your credentials to the ignored `local.properties` file:

   ```properties
   MY_KEY=your_api_key
   BASE_URL=https://api.apilayer.com/exchangerates_data/
   ```

   Gradle properties (`-PMY_KEY` and `-PBASE_URL`) and environment variables with the same names are also supported for CI builds.

3. Open the project in Android Studio and run the app, or build it from the command line:

   ```bash
   ./gradlew assembleDebug
   ```

The ignored `local.properties` file keeps credentials out of Git. An API key embedded in a client app can still be extracted. Use a backend service if the key must remain confidential.

### Verification

Run the unit tests and Android lint checks:

```bash
./gradlew test lintDebug
```

## Contact

Questions or comments: stefanbusiness95@gmail.com
