import CurrencyShared
import SwiftUI

struct RegionHomeScreen: View {
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @StateObject private var model = ConverterScreenModel()
    @State private var selectedRegion: CurrencyRegion?
    @State private var showsRegion = false
    @State private var showsConverter = false

    private let regions = Array(CurrencyRegion.entries)
    private let mapInset: CGFloat = 4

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
                        .padding(.horizontal, 10)
                }
                Button {
                    if selectedRegion != nil {
                        showsRegion = true
                    } else {
                        showsConverter = true
                    }
                } label: {
                    HStack(spacing: 14) {
                        Image(systemName: selectedRegion == nil ? "arrow.left.arrow.right" : "map")
                            .frame(width: 36, height: 36)
                            .background(ConverterTheme.Colors.onAccent.opacity(0.10), in: Circle())
                            .accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 3) {
                            Text(selectedRegion == nil ? "continue_conversion" : "explore_region")
                                .font(ConverterTheme.Typography.compactLabel)
                            Group {
                                if let selectedRegion {
                                    Text(selectedRegion.title)
                                } else {
                                    Text(verbatim: "\(model.state.fromCode) → \(model.state.toCode)")
                                }
                            }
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
            .navigationDestination(isPresented: $showsRegion) {
                if let selectedRegion {
                    RegionalCurrencyScreen(region: selectedRegion, model: model)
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
                let artWidth = geometry.size.width * 1.05
                let artHeight = artWidth * 580 / 1200
                ZStack {
                    Image("WorldMap")
                        .resizable()
                        .accessibilityHidden(true)
                    UnselectedMapPins(
                        centers: regions.filter { $0 != activeRegion }.map {
                            CGPoint(x: artWidth * $0.mapX, y: artHeight * $0.mapY)
                        },
                        diameter: 13,
                        haloDiameter: 22,
                        isVisible: !showsRegion && !showsConverter
                    )
                    ForEach(regions, id: \.name) { region in
                        let isActive = region == activeRegion
                        Button {
                            selectedRegion = region
                        } label: {
                            ZStack {
                                if isActive {
                                    Circle()
                                        .fill(ConverterTheme.Colors.accent)
                                        .overlay { Circle().strokeBorder(.black.opacity(0.55), lineWidth: 1) }
                                        .frame(width: 13, height: 13)
                                        .background {
                                            Circle()
                                                .fill(ConverterTheme.Colors.accent.opacity(0.34))
                                                .frame(width: 30, height: 30)
                                        }
                                        .mapSelectionPulse(isSelected: !showsRegion && !showsConverter)
                                } else {
                                    Color.clear
                                }
                            }
                            .frame(width: 44, height: 44)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(region.title)
                        .accessibilityAddTraits(isActive ? .isSelected : [])
                        .accessibilityIdentifier("mapRegion_\(region.name)")
                        .position(
                            x: artWidth * region.mapX,
                            y: artHeight * region.mapY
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
                                x: min(max(artWidth * activeRegion.mapX, labelInset), artWidth - labelInset),
                                y: max(13, artHeight * activeRegion.mapY - 27)
                            )
                            .allowsHitTesting(false)
                            .accessibilityHidden(true)
                    }
                }
                .frame(width: artWidth, height: artHeight)
                .position(x: geometry.size.width / 2, y: geometry.size.height / 2)
            }
            .aspectRatio(1200.0 / 680.0, contentMode: .fit)
            .clipped()
        }
        .padding(.bottom, 20)
        .background(Color(red: 28 / 255, green: 48 / 255, blue: 53 / 255))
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

extension CurrencyRegion: @retroactive Identifiable {
    public var id: String { name }

    var title: LocalizedStringKey {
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
