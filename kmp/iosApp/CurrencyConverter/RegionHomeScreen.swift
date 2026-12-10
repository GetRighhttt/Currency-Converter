import CurrencyShared
import SwiftUI

struct RegionHomeScreen: View {
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @StateObject private var model = ConverterScreenModel()
    @State private var selectedRegion: CurrencyRegion?
    @State private var showsConverter = false

    private let regions = Array(CurrencyRegion.entries)
    private let mapInset: CGFloat = 8

    private var controlInset: CGFloat { ConverterTheme.Spacing.screen - mapInset }

    private var activeRegion: CurrencyRegion? {
        selectedRegion ?? regions.first { region in
            region.currencies.contains { $0.currency.code == model.state.toCode }
        }
    }

    var body: some View {
        NavigationStack {
            ConverterPage(maxContentWidth: ConverterTheme.Size.tabletScreenMaxWidth, horizontalInset: mapInset) {
                VStack(spacing: -16) {
                    worldMap
                    regionDrawer
                        .padding(.horizontal, 6)
                }
                Button {
                    showsConverter = true
                } label: {
                    HStack(spacing: 14) {
                        Image(systemName: "arrow.left.arrow.right")
                            .frame(width: 36, height: 36)
                            .background(ConverterTheme.Colors.onAccent.opacity(0.10), in: Circle())
                            .accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 3) {
                            Text("continue_conversion")
                                .font(ConverterTheme.Typography.compactLabel)
                            Text(verbatim: "\(model.state.fromCode) → \(model.state.toCode)")
                                .font(ConverterTheme.Typography.currency)
                        }
                        Spacer(minLength: 4)
                        Image(systemName: "chevron.forward")
                            .font(.footnote.weight(.semibold))
                            .accessibilityHidden(true)
                    }
                    .padding(14)
                    .foregroundStyle(ConverterTheme.Colors.onAccent)
                    .background(ConverterTheme.Colors.accent, in: RoundedRectangle(cornerRadius: 20))
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("continueConverter")
                .padding(.horizontal, controlInset)
            }
            .navigationTitle("converter_title")
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(isPresented: $showsConverter) {
                ConverterScreen(model: model)
            }
            .sheet(item: $selectedRegion) { region in
                RegionalCurrencySheet(region: region) { currency in
                    model.actions.selectToCurrency(code: currency)
                    selectedRegion = nil
                    showsConverter = true
                }
            }
        }
    }

    private var worldMap: some View {
        VStack(spacing: 0) {
            Text("choose_region")
                .font(ConverterTheme.Typography.screenTitle)
                .multilineTextAlignment(.center)
                .foregroundStyle(ConverterTheme.Colors.onResult)
                .accessibilityAddTraits(.isHeader)
                .padding(.horizontal, ConverterTheme.Spacing.ticket)
                .padding(.top, 20)
                .padding(.bottom, 6)
            GeometryReader { geometry in
                ZStack {
                    Image("WorldMap")
                        .resizable()
                        .accessibilityHidden(true)
                    ForEach(regions, id: \.name) { region in
                        let isActive = region == activeRegion
                        Button {
                            selectedRegion = region
                        } label: {
                            Circle()
                                .fill(ConverterTheme.Colors.accent)
                                .overlay { Circle().strokeBorder(.white.opacity(0.55), lineWidth: 1) }
                                .frame(width: 13, height: 13)
                                .background {
                                    Circle()
                                        .fill(isActive ? ConverterTheme.Colors.accent.opacity(0.34) : .black.opacity(0.22))
                                        .frame(width: isActive ? 30 : 22, height: isActive ? 30 : 22)
                                }
                                .frame(width: 44, height: 44)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(region.title)
                        .accessibilityAddTraits(isActive ? .isSelected : [])
                        .accessibilityIdentifier("mapRegion_\(region.name)")
                        .position(
                            x: geometry.size.width * region.mapX,
                            y: geometry.size.height * region.mapY
                        )
                    }
                    if let activeRegion, !dynamicTypeSize.isAccessibilitySize {
                        let labelInset: CGFloat = 70
                        Text(activeRegion.title)
                            .font(ConverterTheme.Typography.compactLabel.weight(.semibold))
                            .foregroundStyle(ConverterTheme.Colors.onAccent)
                            .padding(.horizontal, 9)
                            .padding(.vertical, 5)
                            .background(ConverterTheme.Colors.accent, in: Capsule())
                            .position(
                                x: min(max(geometry.size.width * activeRegion.mapX, labelInset),
                                       geometry.size.width - labelInset),
                                y: max(13, geometry.size.height * activeRegion.mapY - 27)
                            )
                            .allowsHitTesting(false)
                            .accessibilityHidden(true)
                    }
                }
            }
            .aspectRatio(1200.0 / 580.0, contentMode: .fit)
        }
        .padding(.bottom, 20)
        .background(Color(red: 34 / 255, green: 48 / 255, blue: 43 / 255))
        .clipShape(RoundedRectangle(cornerRadius: ConverterTheme.Shape.card))
    }

    private var regionDrawer: some View {
        let columns = dynamicTypeSize.isAccessibilitySize ? 1 : 2
        return VStack(alignment: .leading, spacing: 6) {
            Text("regions")
                .font(.title2.weight(.semibold))
                .foregroundStyle(ConverterTheme.Colors.ink)
                .accessibilityAddTraits(.isHeader)
                .padding(.horizontal, 10)
            LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: columns), spacing: 4) {
                ForEach(regions, id: \.name) { region in
                    regionButton(region)
                }
            }
        }
        .padding(14)
        .background(ConverterTheme.Colors.surface, in: RoundedRectangle(cornerRadius: ConverterTheme.Shape.card))
        .overlay {
            RoundedRectangle(cornerRadius: ConverterTheme.Shape.card)
                .strokeBorder(ConverterTheme.Colors.outline.opacity(0.24))
                .allowsHitTesting(false)
        }
    }

    private func regionButton(_ region: CurrencyRegion) -> some View {
        let isActive = region == activeRegion
        let count = region.currencies.count
        let countFormat = count == 1 ? String(localized: "region_currency_singular")
            : String(localized: "region_currency_plural")
        return Button {
            selectedRegion = region
        } label: {
            HStack(spacing: 6) {
                VStack(alignment: .leading, spacing: 3) {
                    Text(region.title)
                        .font(ConverterTheme.Typography.label)
                        .foregroundStyle(ConverterTheme.Colors.ink)
                    Text(String.localizedStringWithFormat(countFormat, count))
                        .font(ConverterTheme.Typography.compactLabel)
                        .foregroundStyle(ConverterTheme.Colors.muted)
                }
                .multilineTextAlignment(.leading)
                Spacer(minLength: 0)
                Image(systemName: "chevron.forward")
                    .font(.caption2.weight(.semibold))
                    .foregroundStyle(ConverterTheme.Colors.muted)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 7)
            .frame(minHeight: 54)
            .background(isActive ? ConverterTheme.Colors.selection : Color.clear,
                        in: RoundedRectangle(cornerRadius: 12))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isActive ? .isSelected : [])
        .accessibilityIdentifier("listRegion_\(region.name)")
    }
}

private struct RegionalCurrencySheet: View {
    @Environment(\.dismiss) private var dismiss
    let region: CurrencyRegion
    let onSelect: (String) -> Void

    var body: some View {
        NavigationStack {
            List(region.currencies, id: \.currency.code) { choice in
                Button {
                    onSelect(choice.currency.code)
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
                    }
                    .padding(.vertical, 6)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .listRowBackground(ConverterTheme.Colors.surface)
                .accessibilityIdentifier("regionCurrency_\(choice.currency.code)")
            }
            .scrollContentBackground(.hidden)
            .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
            .navigationTitle(region.title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("close") { dismiss() }
                }
            }
        }
    }
}

extension CurrencyRegion: @retroactive Identifiable {
    public var id: String { name }

    fileprivate var title: LocalizedStringKey {
        switch self {
        case .northAmerica: "region_north_america"
        case .southAmerica: "region_south_america"
        case .europe: "region_europe"
        case .africa: "region_africa"
        case .asia: "region_asia"
        case .oceania: "region_oceania"
        default: "choose_region"
        }
    }
}
