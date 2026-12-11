import SwiftUI
import UIKit

/// Defines the converter's semantic colors and sizes, using Dynamic Type for text.
enum ConverterTheme {
    enum Colors {
        static let canvas = adaptive(0xF8F4EC, dark: 0x191716)
        static let surface = adaptive(0xFFFCF6, dark: 0x25211F)
        static let ink = adaptive(0x2B211B, dark: 0xF4ECE4)
        static let muted = adaptive(0x5E4E42, dark: 0xD0BFB0)
        static let primary = adaptive(0x774916, dark: 0xF4C76B)
        static let selection = adaptive(0xF1E2CA, dark: 0x48382A)
        static let onSelection = adaptive(0x523212, dark: 0xF8E3C9)
        static let outline = adaptive(0x897A6B, dark: 0x9E8975)
        static let result = rgb(0x302521)
        static let onResult = rgb(0xFFF5E7)
        static let resultSelection = rgb(0x48382A)
        static let accent = rgb(0xF4C76B)
        static let onAccent = rgb(0x2B2012)
        static let error = adaptive(0x813D63, dark: 0xFFC2E0)
        static let errorBackground = adaptive(0xF0DCE6, dark: 0x402637)

        private static func adaptive(_ light: UInt32, dark: UInt32) -> Color {
            Color(uiColor: UIColor { traits in
                uiColor(traits.userInterfaceStyle == .dark ? dark : light)
            })
        }

        private static func rgb(_ value: UInt32) -> Color {
            Color(uiColor: uiColor(value))
        }

        private static func uiColor(_ value: UInt32) -> UIColor {
            UIColor(
                red: CGFloat((value >> 16) & 0xFF) / 255,
                green: CGFloat((value >> 8) & 0xFF) / 255,
                blue: CGFloat(value & 0xFF) / 255,
                alpha: 1
            )
        }
    }

    enum Typography {
        static let screenTitle: Font = .title.weight(.semibold)
        static let tabletTitle: Font = .largeTitle.weight(.semibold)
        static let tabletNumber: Font = .largeTitle.weight(.semibold).monospacedDigit()
        static let input: Font = .title.weight(.semibold).monospacedDigit()
        static let result: Font = .title.weight(.semibold).monospacedDigit()
        static let currency: Font = .body.weight(.semibold)
        static let action: Font = .callout.weight(.semibold)
        static let label: Font = .subheadline.weight(.medium)
        static let compactLabel: Font = .footnote
        static let body: Font = .body
    }

    enum Spacing {
        static let screen: CGFloat = 24
        static let section: CGFloat = 22
        static let ticket: CGFloat = 20
        static let seam: CGFloat = 24
        static let row: CGFloat = 10
        static let fieldInset: CGFloat = 12
        static let compact: CGFloat = 8
        static let label: CGFloat = 3
        static let resultCaption: CGFloat = 12
        static let resultActions: CGFloat = 16
    }

    enum Shape {
        static let card: CGFloat = 28
        static let control: CGFloat = 20
    }

    enum Size {
        static let screenMaxWidth: CGFloat = 520
        static let tabletScreenMaxWidth: CGFloat = 640
        static let quickAmountWidth: CGFloat = 52
        static let currency: CGFloat = 84
        static let touchTarget: CGFloat = 44
        static let action: CGFloat = 48
        static let swap: CGFloat = 48
        static let coin: CGFloat = 126
        static let coinStage: CGFloat = 178
        static let coinHalo: CGFloat = 148
    }
}
