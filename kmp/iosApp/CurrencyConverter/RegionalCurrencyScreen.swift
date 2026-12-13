import CurrencyShared
import SwiftUI

struct RegionalCurrencyScreen: View {
    @Environment(\.locale) private var locale
    let region: CurrencyRegion
    @ObservedObject var model: ConverterScreenModel
    @State private var previewCode: String?
    @State private var showsConverter = false

    private var selectedCode: String { previewCode ?? model.state.toCode }

    var body: some View {
        ScrollViewReader(content: currencyList)
    }

    private func currencyList(_ scroll: ScrollViewProxy) -> some View {
        List {
            Section {
                regionalMap
                    .listRowInsets(EdgeInsets())
                    .listRowSeparator(.hidden)
                    .listRowBackground(Color.clear)
                    .id("regionalCurrencyMap")
                if let preview = region.currencies.first(where: { $0.currency.code == previewCode }) {
                    currencyRow(preview)
                        .accessibilityIdentifier("regionCurrencyPreview")
                        .listRowBackground(ConverterTheme.Colors.selection)
                    if let rate = model.actions.offlineRate(localCode: preview.currency.code) {
                        offlineRateRow(rate)
                            .id(rate.localCode + rate.homeCode)
                            .listRowBackground(ConverterTheme.Colors.surface)
                    }
                }
            }
            Section {
                ForEach(region.currencies, id: \.currency.code) { choice in
                    HStack(spacing: 4) {
                        currencyRow(choice)
                        if choice.currency.code != model.state.fromCode {
                            Button {
                                previewCode = choice.currency.code
                                scroll.scrollTo("regionalCurrencyMap", anchor: .top)
                            } label: {
                                Image(systemName: "arrow.down.circle")
                                    .frame(width: ConverterTheme.Size.touchTarget,
                                           height: ConverterTheme.Size.touchTarget)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(.borderless)
                            .accessibilityLabel(Text("offline_prices") + Text(verbatim: ", \(choice.destination)"))
                            .accessibilityIdentifier("regionOffline_\(choice.currency.code)")
                        }
                    }
                    .listRowBackground(choice.currency.code == selectedCode
                                       ? ConverterTheme.Colors.selection : ConverterTheme.Colors.surface)
                }
            } header: {
                let count = region.currencies.count
                let format = String(localized: "region_currency_plural")
                Text(String.localizedStringWithFormat(format, count))
            }
        }
        .listStyle(.insetGrouped)
        .scrollContentBackground(.hidden)
        .frame(maxWidth: ConverterTheme.Size.tabletScreenMaxWidth)
        .frame(maxWidth: .infinity)
        .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
        .navigationTitle(region.title)
        .navigationBarTitleDisplayMode(.inline)
        .navigationDestination(isPresented: $showsConverter) {
            ConverterScreen(model: model)
        }
    }

    private func offlineRateRow(_ rate: OfflineRateUiState) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(verbatim: "\(rate.localCode) → \(rate.homeCode)")
                .font(ConverterTheme.Typography.compactLabel.monospaced())
                .foregroundStyle(ConverterTheme.Colors.muted)

            if let date = rate.rateDate {
                Text(String(format: String(localized: "saved_rate_date"), date))
                    .font(ConverterTheme.Typography.label)
                DisclosureGroup("offline_prices") {
                    ForEach(rate.prices, id: \.localAmount) { price in
                        let local = price.localAmount.formatted(.number.locale(locale))
                        let home = price.homeAmount.formatted(
                            .number.precision(.fractionLength(0...2)).locale(locale)
                        )
                        Text(verbatim: "\(local) \(rate.localCode) = \(home) \(rate.homeCode)")
                            .font(ConverterTheme.Typography.label.monospacedDigit())
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.top, 6)
                    }
                }
                .accessibilityIdentifier("offlinePrices")
            } else {
                Button {
                    model.actions.saveForOffline(localCode: rate.localCode)
                } label: {
                    Label(rate.isSaving ? "saving_offline_rate" : "save_for_offline",
                          systemImage: "arrow.down.circle")
                        .font(ConverterTheme.Typography.action)
                        .frame(minHeight: ConverterTheme.Size.touchTarget, alignment: .leading)
                }
                .buttonStyle(.borderless)
                .disabled(rate.isSaving)
                .accessibilityIdentifier("saveForOffline")

                if rate.saveFailed {
                    Text("offline_save_failed")
                        .font(ConverterTheme.Typography.compactLabel)
                        .foregroundStyle(ConverterTheme.Colors.error)
                }
            }
        }
        .foregroundStyle(ConverterTheme.Colors.ink)
        .padding(.vertical, 6)
    }

    private var regionalMap: some View {
        GeometryReader { geometry in
            ZStack {
                Image("Region\(region.mapAssetName)")
                    .resizable()
                UnselectedMapPins(
                    centers: region.currencies.filter { $0.currency.code != selectedCode }.map {
                        point(for: $0, in: geometry.size)
                    },
                    diameter: 7,
                    peakGrowth: 0.20,
                    isVisible: !showsConverter
                )
                if let selected = region.currencies.first(where: { $0.currency.code == selectedCode }) {
                    Circle()
                        .fill(ConverterTheme.Colors.accent)
                        .overlay { Circle().strokeBorder(.black.opacity(0.55), lineWidth: 1) }
                        .frame(width: 14, height: 14)
                        .mapSelectionPulse(isSelected: !showsConverter)
                        .position(point(for: selected, in: geometry.size))
                }
            }
            .contentShape(Rectangle())
            .gesture(SpatialTapGesture().onEnded { tap in
                previewCode = nearestCurrency(to: tap.location, in: geometry.size)?.currency.code
            })
        }
        .aspectRatio(1.5, contentMode: .fit)
        .clipShape(RoundedRectangle(cornerRadius: ConverterTheme.Shape.card))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(region.title)
        .accessibilityIdentifier("regionalCurrencyMap")
    }

    private func point(for choice: RegionalCurrency, in size: CGSize) -> CGPoint {
        CGPoint(x: choice.mapX * size.width, y: choice.mapY * size.height)
    }

    private func nearestCurrency(to location: CGPoint, in size: CGSize) -> RegionalCurrency? {
        func distance(to choice: RegionalCurrency) -> CGFloat {
            let pin = point(for: choice, in: size)
            return hypot(pin.x - location.x, pin.y - location.y)
        }
        guard
            let nearest = region.currencies.min(by: { distance(to: $0) < distance(to: $1) }),
            distance(to: nearest) <= 22
        else {
            return nil
        }
        return nearest
    }

    private func currencyRow(_ choice: RegionalCurrency) -> some View {
        let isSelected = choice.currency.code == selectedCode
        return Button {
            model.actions.selectToCurrency(code: choice.currency.code)
            previewCode = nil
            showsConverter = true
        } label: {
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 3) {
                    Text(choice.destination)
                        .font(ConverterTheme.Typography.currency)
                        .foregroundStyle(ConverterTheme.Colors.ink)
                    Text(choice.currency.name)
                        .font(ConverterTheme.Typography.compactLabel)
                        .foregroundStyle(ConverterTheme.Colors.muted)
                }
                Spacer(minLength: 6)
                Text(choice.currency.code)
                    .font(ConverterTheme.Typography.currency.monospaced())
                    .foregroundStyle(ConverterTheme.Colors.onSelection)
                    .padding(.horizontal, 9)
                    .padding(.vertical, 5)
                    .background(ConverterTheme.Colors.selection, in: RoundedRectangle(cornerRadius: 7))
                Image(systemName: "chevron.forward")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(ConverterTheme.Colors.muted)
                    .accessibilityHidden(true)
            }
            .padding(.vertical, 6)
            .frame(minHeight: 44)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
        .accessibilityIdentifier("regionCurrency_\(choice.currency.code)")
    }
}
