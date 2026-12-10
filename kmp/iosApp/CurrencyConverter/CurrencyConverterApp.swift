import CurrencyShared
import SwiftUI

@main
struct CurrencyConverterApp: App {
    @AppStorage("intro_seen") private var introSeen = false

    var body: some Scene {
        WindowGroup {
            Group {
                if introSeen {
                    RegionHomeScreen()
                } else {
                    ConverterIntro { introSeen = true }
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

    deinit {
        converter.close()
    }
}
