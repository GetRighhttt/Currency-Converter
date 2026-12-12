import CurrencyShared
import SwiftUI
import UIKit

/// Renders shared converter state and owns the keyboard focus and picker presentation.
struct ConverterScreen: View {
    @Environment(\.locale) private var locale
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @FocusState private var amountFocused: Bool
    @ObservedObject var model: ConverterScreenModel
    @State private var picker: CurrencyPicker?
    @State private var showsSupport = false
    @State private var showsPriceTag = false
    @State private var historyPair: RateHistoryPair?

    private var usesTabletLayout: Bool {
        UIDevice.current.userInterfaceIdiom == .pad && horizontalSizeClass == .regular
    }

    var body: some View {
        ConverterPage(
            maxContentWidth: usesTabletLayout ? ConverterTheme.Size.tabletScreenMaxWidth
                : ConverterTheme.Size.screenMaxWidth
        ) {
            Text("converter_title")
                .font(usesTabletLayout ? ConverterTheme.Typography.tabletTitle : ConverterTheme.Typography.screenTitle)
                .foregroundStyle(ConverterTheme.Colors.ink)
                .accessibilityAddTraits(.isHeader)
                .multilineTextAlignment(.center)
            VStack(alignment: .leading, spacing: ConverterTheme.Spacing.resultCaption) {
                ticket
                resultFooter
            }
            Button {
                amountFocused = false
                showsPriceTag = true
            } label: {
                Label("scan_price_tag", systemImage: "camera")
                    .font(ConverterTheme.Typography.action)
                    .frame(minHeight: ConverterTheme.Size.touchTarget)
            }
            .accessibilityIdentifier("scanPriceTag")
            QuickAmounts(values: model.actions.quickAmounts, amount: model.state.amount) { amount in
                amountFocused = false
                model.actions.setAmount(amount: amount)
            }
            ConverterPrimaryButton(title: "convert", action: convert)
                .disabled(model.state.result is ConversionUiResultLoading)
            Button {
                showsSupport = true
            } label: {
                Text("privacy_support")
                    .font(ConverterTheme.Typography.compactLabel)
                    .frame(minHeight: ConverterTheme.Size.touchTarget)
                    .contentShape(Rectangle())
            }
            .accessibilityIdentifier("converterPrivacySupport")
            .sheet(isPresented: $showsSupport) {
                ConverterSupportSheet()
            }
        }
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItemGroup(placement: .keyboard) {
                Spacer()
                Button("done", action: convert)
            }
        }
        .sheet(item: $picker) { selectedPicker in
            CurrencyPickerScreen(
                title: selectedPicker.title,
                selection: selectedPicker == .source ? model.state.fromCode : model.state.toCode,
                actions: model.actions
            ) { code in
                switch selectedPicker {
                case .source: model.actions.selectFromCurrency(code: code)
                case .target: model.actions.selectToCurrency(code: code)
                }
            }
        }
        .fullScreenCover(isPresented: $showsPriceTag) {
            PriceTagScanScreen(state: model.state, actions: model.actions)
        }
        .sheet(item: $historyPair) { pair in
            RateHistoryScreen(pair: pair, converter: model)
        }
        .onReceive(model.$state) { state in
            if let announcement = resultAnnouncement(for: state) {
                UIAccessibility.post(notification: .announcement, argument: announcement)
            }
        }
    }

    private var ticket: some View {
        let row = dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: ConverterTheme.Spacing.row))
            : AnyLayout(HStackLayout(alignment: .center, spacing: ConverterTheme.Spacing.row))
        return ConverterTicket(rateRequestCount: model.state.rateRequestCount) {
            row {
                ConverterAmountField(
                    amount: Binding(get: { model.state.amount }, set: { model.actions.setAmount(amount: $0) }),
                    focus: $amountFocused,
                    error: model.state.amountError.map(amountErrorText),
                    font: usesTabletLayout ? ConverterTheme.Typography.tabletNumber : ConverterTheme.Typography.input
                )
                .frame(maxWidth: .infinity, alignment: .leading)
                currencySelector(.source, code: model.state.fromCode)
            }
        } destination: {
            row {
                resultContent
                    .frame(maxWidth: .infinity, alignment: .leading)
                currencySelector(.target, code: model.state.toCode)
            }
        } onSwap: {
            model.actions.swapCurrencies()
        }
    }

    private func currencySelector(_ destination: CurrencyPicker, code: String) -> some View {
        ConverterCurrencySelector(
            title: destination.label,
            code: code,
            identifier: destination == .source ? "converterSource" : "converterTarget",
            style: destination == .source ? .source : .destination
        ) {
            amountFocused = false
            picker = destination
        }
    }

    private var resultContent: some View {
        VStack(alignment: .leading, spacing: ConverterTheme.Spacing.label) {
            Text("target_currency")
                .font(ConverterTheme.Typography.label)
                .foregroundStyle(ConverterTheme.Colors.onResult.opacity(0.82))

            if let success = model.state.result as? ConversionUiResultSuccess {
                Text(resultAmount(success))
                    .textSelection(.enabled)
                    .accessibilityLabel(resultAnnouncementText(success))
                    .accessibilityIdentifier("converterResult")
                    .font(usesTabletLayout ? ConverterTheme.Typography.tabletNumber : ConverterTheme.Typography.result)
            } else {
                Text(verbatim: "—")
                    .font(usesTabletLayout ? ConverterTheme.Typography.tabletNumber : ConverterTheme.Typography.result)
                    .accessibilityHidden(true)
            }
        }
    }

    private var resultFooter: some View {
        VStack(alignment: .leading, spacing: ConverterTheme.Spacing.resultActions) {
            resultCaption
                .font(ConverterTheme.Typography.label)
                .foregroundStyle(ConverterTheme.Colors.ink)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityIdentifier("converterResultCaption")
            if model.state.fromCode != model.state.toCode {
                Button {
                    amountFocused = false
                    historyPair = RateHistoryPair(fromCode: model.state.fromCode, toCode: model.state.toCode)
                } label: {
                    Label("rate_history", systemImage: "chart.line.uptrend.xyaxis")
                        .font(ConverterTheme.Typography.action)
                        .frame(minHeight: ConverterTheme.Size.touchTarget, alignment: .leading)
                }
                .accessibilityIdentifier("rateHistory")
            }
            if let success = model.state.result as? ConversionUiResultSuccess {
                ConverterResultActions(
                    copyText: resultAnnouncementText(success),
                    shareText: shareText(for: success)
                )
            }
        }
        .padding(.horizontal, ConverterTheme.Spacing.ticket)
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    @ViewBuilder
    private var resultCaption: some View {
        switch model.state.result {
        case let success as ConversionUiResultSuccess:
            if let date = success.rateDate {
                Text(rateCaption(date: date, isSavedRate: success.isSavedRate))
            } else {
                Text("same_currency")
            }
        case let failure as ConversionUiResultFailure:
            Text(conversionErrorText(failure.reason))
                .foregroundStyle(ConverterTheme.Colors.error)
                .padding(10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(ConverterTheme.Colors.errorBackground, in: RoundedRectangle(cornerRadius: 12))
        case is ConversionUiResultLoading:
            HStack(spacing: ConverterTheme.Spacing.compact) {
                CoinLoadingIndicator()
                Text("loading")
            }
        default:
            Text("result_placeholder")
        }
    }

    private func convert() {
        amountFocused = false
        model.actions.convert()
    }

    private func resultAmount(_ success: ConversionUiResultSuccess) -> String {
        success.convertedAmount.formatted(.number.precision(.fractionLength(0...2)).locale(locale))
    }

    private func resultAnnouncementText(_ success: ConversionUiResultSuccess) -> String {
        "\(resultAmount(success)) \(success.toCode)"
    }

    private func shareText(for success: ConversionUiResultSuccess) -> String {
        let amount = model.state.amount.trimmingCharacters(in: .whitespacesAndNewlines)
        let source = "\(amount) \(success.fromCode)"
        let format = String(localized: "share_conversion")
        let conversion = String(format: format, locale: locale, source, resultAnnouncementText(success))
        guard let date = success.rateDate else { return conversion }
        return "\(conversion)\n\(rateCaption(date: date, isSavedRate: success.isSavedRate))"
    }

    private func resultAnnouncement(for state: ConverterUiState) -> String? {
        if let error = state.amountError { return amountErrorText(error) }
        if let success = state.result as? ConversionUiResultSuccess {
            let amount = resultAnnouncementText(success)
            if success.isSavedRate, let date = success.rateDate {
                return "\(amount). \(rateCaption(date: date, isSavedRate: true))"
            }
            return amount
        }
        if let failure = state.result as? ConversionUiResultFailure { return conversionErrorText(failure.reason) }
        return nil
    }

    private func rateCaption(date: String, isSavedRate: Bool) -> String {
        let format = isSavedRate ? String(localized: "saved_rate_date") : String(localized: "rate_date")
        return String(format: format, locale: locale, date)
    }

    private func amountErrorText(_ error: AmountUiError) -> String {
        error == .missing ? String(localized: "amount_missing") : String(localized: "amount_invalid")
    }

    private func conversionErrorText(_ error: ConversionUiError) -> String {
        switch error {
        case .connection: String(localized: "connection_error")
        case .rateLimited: String(localized: "rate_limited")
        default: String(localized: "rate_error")
        }
    }
}

private struct ConverterResultActions: View {
    let copyText: String
    let shareText: String
    @State private var copyConfirmation: UUID?

    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: ConverterTheme.Spacing.row) {
                copyButton
                shareButton
            }
            VStack(alignment: .leading, spacing: 0) {
                copyButton
                shareButton
            }
        }
        .font(ConverterTheme.Typography.action)
        .buttonStyle(.plain)
        .task(id: copyConfirmation) {
            guard copyConfirmation != nil else { return }
            try? await Task.sleep(for: .seconds(2))
            if !Task.isCancelled {
                copyConfirmation = nil
            }
        }
    }

    private var copyButton: some View {
        Button {
            UIPasteboard.general.string = copyText
            copyConfirmation = UUID()
            UIAccessibility.post(notification: .announcement, argument: String(localized: "result_copied"))
        } label: {
            actionLabel(copyConfirmation == nil ? "copy_result" : "result_copied",
                        symbol: copyConfirmation == nil ? "doc.on.doc" : "checkmark")
        }
        .accessibilityIdentifier("converterCopyResult")
    }

    private var shareButton: some View {
        ShareLink(item: shareText) {
            actionLabel("share_result", symbol: "square.and.arrow.up")
        }
        .accessibilityIdentifier("converterShareResult")
    }

    private func actionLabel(_ title: LocalizedStringKey, symbol: String) -> some View {
        Label(title, systemImage: symbol)
            .padding(.horizontal, 13)
            .frame(minHeight: ConverterTheme.Size.touchTarget)
            .foregroundStyle(ConverterTheme.Colors.onSelection)
            .background(ConverterTheme.Colors.selection, in: RoundedRectangle(cornerRadius: 14))
            .contentShape(Rectangle())
    }
}
