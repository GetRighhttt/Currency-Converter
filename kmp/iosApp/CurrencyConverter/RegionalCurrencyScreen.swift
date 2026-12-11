import CurrencyShared
import SwiftUI

struct RegionalCurrencyScreen: View {
    let region: CurrencyRegion
    @ObservedObject var model: ConverterScreenModel
    @State private var previewCode: String?
    @State private var showsConverter = false

    private var selectedCode: String { previewCode ?? model.state.toCode }

    var body: some View {
        List {
            Section {
                regionalMap
                    .listRowInsets(EdgeInsets())
                    .listRowSeparator(.hidden)
                    .listRowBackground(Color.clear)
                if let preview = region.currencies.first(where: { $0.currency.code == previewCode }) {
                    currencyRow(preview)
                        .accessibilityIdentifier("regionCurrencyPreview")

                        .listRowBackground(ConverterTheme.Colors.selection)
                }
            }
            Section {
                ForEach(region.currencies, id: \.currency.code) { choice in
                    currencyRow(choice)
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
        guard let nearest = region.currencies.min(by: { distance(to: $0) < distance(to: $1) }),
              distance(to: nearest) <= 22 else { return nil }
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
