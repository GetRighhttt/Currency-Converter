import CurrencyShared
import SwiftUI

@main
struct CurrencyConverterApp: App {
    @AppStorage("intro_seen") private var introSeen = false
    @State private var splashFinished = false

    var body: some Scene {
        WindowGroup {
            Group {
                if !introSeen {
                    ConverterIntro {
                        splashFinished = true
                        introSeen = true
                    }
                } else if splashFinished {
                    RegionHomeScreen()
                } else {
                    ConverterSplash { splashFinished = true }
                }
            }
            .tint(ConverterTheme.Colors.primary)
        }
    }
}

/// Owns the native observation bridge for the lifetime of the screen.
final class ConverterScreenModel: ObservableObject {
    @Published private(set) var state: ConverterUiState

    private let converter: IosConverter
    var actions: ConverterViewModel { converter.viewModel }

    init(locale: Locale = .current) {
        converter = IosConverter(
            decimalSeparator: locale.decimalSeparator ?? ".",
            groupingSeparator: locale.groupingSeparator ?? ","
        )
        state = converter.viewModel.currentState
        converter.observeState { [weak self] state in
            self?.state = state
        }
    }

    func rateHistory(for pair: RateHistoryPair, firstDate: String, lastDate: String) -> IosRateHistory {
        converter.rateHistory(fromCode: pair.fromCode, toCode: pair.toCode, firstDate: firstDate, lastDate: lastDate)
    }

    deinit {
        converter.close()
    }
}
