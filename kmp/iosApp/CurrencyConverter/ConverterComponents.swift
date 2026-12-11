import SwiftUI

/// Keeps the swap control aligned with the boundary between the editable and result sections.
struct ConverterTicket<Source: View, Destination: View>: View {
    let rateRequestCount: Int64
    @ViewBuilder let source: () -> Source
    @ViewBuilder let destination: () -> Destination
    let onSwap: () -> Void

    var body: some View {
        ZStack(alignment: Alignment(horizontal: .trailing, vertical: .ticketSeam)) {
            VStack(spacing: 0) {
                source()
                    .padding(.top, ConverterTheme.Spacing.ticket)
                    .padding(.bottom, ConverterTheme.Spacing.seam)
                    .padding(.horizontal, ConverterTheme.Spacing.ticket)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .foregroundStyle(ConverterTheme.Colors.ink)
                    .background(ConverterTheme.Colors.surface)
                    .alignmentGuide(.ticketSeam) { $0[.bottom] }
                    .accessibilitySortPriority(3)

                destination()
                    .padding(.top, ConverterTheme.Spacing.seam)
                    .padding(.bottom, ConverterTheme.Spacing.ticket)
                    .padding(.horizontal, ConverterTheme.Spacing.ticket)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .foregroundStyle(ConverterTheme.Colors.onResult)
                    .background(ConverterTheme.Colors.result)
                    .accessibilitySortPriority(1)
            }
            .clipShape(RoundedRectangle(cornerRadius: ConverterTheme.Shape.card))

            ConverterSwapButton(rateRequestCount: rateRequestCount, action: onSwap)
                .padding(
                    .trailing,
                    ConverterTheme.Spacing.ticket + (ConverterTheme.Size.currency - ConverterTheme.Size.swap) / 2
                )
                .alignmentGuide(.ticketSeam) { $0[VerticalAlignment.center] }
                .accessibilitySortPriority(2)
        }
        .accessibilityElement(children: .contain)
    }
}

private extension VerticalAlignment {
    enum ConverterTicketSeam: AlignmentID {
        static func defaultValue(in dimensions: ViewDimensions) -> CGFloat {
            dimensions[VerticalAlignment.center]
        }
    }

    static let ticketSeam = VerticalAlignment(ConverterTicketSeam.self)
}

/// Places amount validation alongside the input and keeps the keyboard state in the screen.
struct ConverterAmountField: View {
    @Environment(\.locale) private var locale
    @Binding var amount: String
    let focus: FocusState<Bool>.Binding
    let error: String?
    let font: Font

    private var underline: Color {
        if error != nil { return ConverterTheme.Colors.error }
        return focus.wrappedValue ? ConverterTheme.Colors.primary : ConverterTheme.Colors.outline
    }

    var body: some View {
        VStack(alignment: .leading, spacing: ConverterTheme.Spacing.label) {
            Text("source_currency")
                .font(ConverterTheme.Typography.label)
                .foregroundStyle(ConverterTheme.Colors.muted)

            TextField(
                "amount",
                text: $amount,
                prompt: Text(0.formatted(.number.precision(.fractionLength(2)).locale(locale)))
                    .foregroundColor(ConverterTheme.Colors.muted)
            )
            .accessibilityIdentifier("converterAmount")
            .font(font)
            .keyboardType(.decimalPad)
            .focused(focus)
            .padding(.bottom, ConverterTheme.Spacing.label)
            .frame(minHeight: ConverterTheme.Size.touchTarget, alignment: .bottomLeading)
            .overlay(alignment: .bottom) {
                Rectangle()
                    .fill(underline)
                    .frame(height: focus.wrappedValue ? 2 : 1)
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }

            if let error {
                Text(error)
                    .font(ConverterTheme.Typography.compactLabel)
                    .foregroundStyle(ConverterTheme.Colors.error)
            }
        }
    }
}

struct ConverterCurrencySelector: View {
    enum Style {
        case source
        case destination
    }

    let title: LocalizedStringKey
    let code: String
    let identifier: String
    let style: Style
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: ConverterTheme.Spacing.compact) {
                Text(code).font(ConverterTheme.Typography.currency)
                Image(systemName: "chevron.down")
                    .font(ConverterTheme.Typography.compactLabel.weight(.semibold))
                    .accessibilityHidden(true)
            }
            .fixedSize(horizontal: true, vertical: false)
            .padding(.horizontal, ConverterTheme.Spacing.fieldInset)
            .padding(.vertical, ConverterTheme.Spacing.compact)
            .frame(minWidth: ConverterTheme.Size.currency, minHeight: ConverterTheme.Size.touchTarget)
            .foregroundStyle(style == .source ? ConverterTheme.Colors.onSelection : ConverterTheme.Colors.onResult)
            .background(
                style == .source ? ConverterTheme.Colors.selection : ConverterTheme.Colors.resultSelection,
                in: RoundedRectangle(cornerRadius: ConverterTheme.Shape.control)
            )
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .accessibilityValue(code)
        .accessibilityIdentifier(identifier)
    }
}

private struct ConverterSwapButton: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var turn = 0.0
    let rateRequestCount: Int64
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: "arrow.up.arrow.down")
                .font(ConverterTheme.Typography.action)
                .rotationEffect(.degrees(turn))
                .frame(width: ConverterTheme.Size.swap, height: ConverterTheme.Size.swap)
                .foregroundStyle(ConverterTheme.Colors.onAccent)
                .background(ConverterTheme.Colors.accent, in: Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel("swap_currencies")
        .accessibilityIdentifier("converterSwap")
        .onChange(of: rateRequestCount) { _ in
            guard !reduceMotion else { return }
            withAnimation(.currencySwapTurn) { turn += 360 }
        }
    }
}

struct ConverterPrimaryButton: View {
    let title: LocalizedStringKey
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(ConverterTheme.Typography.action)
                .padding(.vertical, ConverterTheme.Spacing.compact)
                .frame(maxWidth: .infinity, minHeight: ConverterTheme.Size.action)
        }
        .buttonStyle(ConverterPrimaryButtonStyle())
    }
}

private struct ConverterPrimaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .foregroundStyle(ConverterTheme.Colors.onAccent)
            .background(
                ConverterTheme.Colors.accent,
                in: Capsule()
            )
            .opacity(isEnabled ? (configuration.isPressed ? 0.82 : 1) : 0.5)
    }
}


/// Offers fixed amounts for checking common prices without opening the keyboard.
struct QuickAmounts: View {
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    let values: [String]
    let amount: String
    let onSelect: (String) -> Void

    var body: some View {
        VStack(spacing: ConverterTheme.Spacing.label) {
            Text("quick_amounts")
                .font(ConverterTheme.Typography.compactLabel)
                .foregroundStyle(ConverterTheme.Colors.muted)
            if dynamicTypeSize.isAccessibilitySize {
                VStack(spacing: ConverterTheme.Spacing.row) {
                    chips(values)
                }
            } else {
                ViewThatFits(in: .horizontal) {
                    row(values)
                    VStack(spacing: ConverterTheme.Spacing.row) {
                        row(Array(values.prefix(3)))
                        row(Array(values.dropFirst(3)))
                    }
                }
            }
        }
        .padding(.top, 6)
    }

    private func row(_ amounts: [String]) -> some View {
        HStack(spacing: ConverterTheme.Spacing.row) {
            chips(amounts)
        }
    }

    private func chips(_ amounts: [String]) -> some View {
        ForEach(amounts, id: \.self) { value in
            let chosen = value == amount
            Button {
                onSelect(value)
            } label: {
                Text(value)
                    .font(ConverterTheme.Typography.action)
                    .fixedSize(horizontal: true, vertical: false)
                    .padding(.horizontal, ConverterTheme.Spacing.row)
                    .frame(minWidth: ConverterTheme.Size.quickAmountWidth, minHeight: ConverterTheme.Size.action)
                    .foregroundStyle(chosen ? ConverterTheme.Colors.onAccent : ConverterTheme.Colors.onSelection)
                    .background(chosen ? ConverterTheme.Colors.accent : ConverterTheme.Colors.selection, in: Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(chosen ? .isSelected : [])
        }
    }
}


/// Spins and bobs the decorative loading coins beside the status text.
struct CoinLoadingIndicator: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        TimelineView(.coinFrames(paused: reduceMotion || scenePhase != .active)) { context in
            let motion = LoadingCoinMotion(date: context.date, reduceMotion: reduceMotion)
            HStack(alignment: .bottom, spacing: 0) {
                coin(size: 17, angle: motion.leading.angle, rise: motion.leading.rise)
                coin(size: 14, angle: motion.trailing.angle, rise: motion.trailing.rise)
            }
            .frame(height: 22, alignment: .bottom)
        }
        .accessibilityHidden(true)
    }

    private func coin(size: CGFloat, angle: Double, rise: Double) -> some View {
        Image("CoinMark")
            .resizable()
            .scaledToFit()
            .frame(width: size, height: size)
            .rotationEffect(.degrees(angle))
            .offset(y: -rise)
    }
}
