import Charts
import CurrencyShared
import SwiftUI

struct RateHistoryPair: Identifiable {
    let fromCode: String
    let toCode: String
    var id: String { "\(fromCode)-\(toCode)" }
}

struct RateHistoryScreen: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.locale) private var locale
    @StateObject private var model: RateHistoryScreenModel
    @State private var selectedDate: Date?

    private let pair: RateHistoryPair

    init(pair: RateHistoryPair, converter: ConverterScreenModel) {
        self.pair = pair
        _model = StateObject(wrappedValue: RateHistoryScreenModel(pair: pair, converter: converter))
    }

    private var points: [HistoryChartPoint] { model.points }

    private var selectedPoint: HistoryChartPoint? {
        points.first { $0.date == selectedDate } ?? points.last
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: ConverterTheme.Spacing.section) {
                    Text(String(format: String(localized: "rate_history_pair"), locale: locale, pair.fromCode, pair.toCode))
                        .font(ConverterTheme.Typography.screenTitle)
                        .accessibilityAddTraits(.isHeader)

                    if let latest = points.last {
                        history(latest: latest)
                    } else if model.state.isLoading {
                        ProgressView("rate_history_loading")
                    } else {
                        Text("rate_history_empty")
                            .foregroundStyle(ConverterTheme.Colors.muted)
                    }

                    if model.state.refreshFailed {
                        Button("rate_history_retry", action: model.refresh)
                            .frame(minHeight: ConverterTheme.Size.touchTarget)
                    }
                }
                .foregroundStyle(ConverterTheme.Colors.ink)
                .padding(ConverterTheme.Spacing.screen)
                .frame(maxWidth: ConverterTheme.Size.screenMaxWidth, alignment: .leading)
                .frame(maxWidth: .infinity)
            }
            .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
            .environment(\.timeZone, .gmt)
            .navigationTitle("rate_history")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("close") { dismiss() }
                }
            }
        }
        .onAppear(perform: model.refresh)
    }

    private func history(latest: HistoryChartPoint) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            VStack(alignment: .leading, spacing: 4) {
                Text(rateText(latest.rate))
                    .font(ConverterTheme.Typography.input)
                    .accessibilityIdentifier("rateHistoryLatest")
                Text(rateCaption(latest))
                    .font(ConverterTheme.Typography.label)
                    .foregroundStyle(ConverterTheme.Colors.muted)
                    .accessibilityIdentifier("rateHistoryDate")
                if let change = model.state.change?.doubleValue {
                    let formatted = change.formatted(.percent.precision(.fractionLength(2))
                        .sign(strategy: .always(includingZero: false)).locale(locale))
                    Text(String(format: String(localized: "rate_history_change"), locale: locale, formatted))
                        .font(ConverterTheme.Typography.label)
                }
            }

            if let first = points.first {
                Text("\(first.date, format: dateStyle) – \(latest.date, format: dateStyle)")
            }
            chart
                .frame(minHeight: 225)

            if let selectedPoint, selectedPoint.date != latest.date {
                VStack(alignment: .leading, spacing: 4) {
                    Text(selectedPoint.date, format: dateStyle)
                        .font(ConverterTheme.Typography.compactLabel)
                    Text(rateText(selectedPoint.rate))
                        .font(ConverterTheme.Typography.currency.monospacedDigit())
                }
                .accessibilityElement(children: .combine)
                .accessibilityIdentifier("rateHistorySelection")
            }

            if model.state.isLoading {
                ProgressView("rate_history_loading")
                    .font(ConverterTheme.Typography.compactLabel)
            }
        }
        .font(ConverterTheme.Typography.compactLabel)
        .padding(ConverterTheme.Spacing.ticket)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(ConverterTheme.Colors.surface, in: RoundedRectangle(cornerRadius: ConverterTheme.Shape.card))
    }

    private var chart: some View {
        Chart(points) { point in
            if points.count > 1 {
                LineMark(x: .value("rate_history_date_axis", point.date), y: .value("rate_history_rate_axis", point.rate))
                    .foregroundStyle(ConverterTheme.Colors.primary)
                    .accessibilityLabel(point.date.formatted(dateStyle))
                    .accessibilityValue(rateText(point.rate))
            }
            if selectedPoint?.date == point.date {
                PointMark(x: .value("rate_history_date_axis", point.date), y: .value("rate_history_rate_axis", point.rate))
                    .foregroundStyle(ConverterTheme.Colors.primary)
                    .symbolSize(65)
            }
        }
        .chartYScale(domain: .automatic(includesZero: false))
        .chartXAxis {
            AxisMarks(values: .automatic(desiredCount: 3)) {
                AxisTick()
                AxisValueLabel(format: .dateTime.month(.abbreviated).day())
            }
        }
        .chartOverlay { proxy in
            GeometryReader { geometry in
                Color.clear
                    .contentShape(Rectangle())
                    .gesture(SpatialTapGesture().onEnded { tap in
                        let anchor: Anchor<CGRect>?
                        if #available(iOS 17, *) {
                            anchor = proxy.plotFrame
                        } else {
                            anchor = proxy.plotAreaFrame
                        }
                        guard let anchor else { return }
                        let frame = geometry[anchor]
                        guard
                            frame.contains(tap.location),
                            let date: Date = proxy.value(atX: tap.location.x - frame.minX)
                        else {
                            return
                        }
                        selectedDate = points.min {
                            abs($0.date.timeIntervalSince(date)) < abs($1.date.timeIntervalSince(date))
                        }?.date
                    })
                    .accessibilityHidden(true)
            }
        }
        .accessibilityIdentifier("rateHistoryChart")
    }

    private var dateStyle: Date.FormatStyle {
        Date.FormatStyle(date: .abbreviated, time: .omitted, locale: locale, timeZone: .gmt)
    }

    private func rateCaption(_ point: HistoryChartPoint) -> String {
        let format = model.state.isSaved ? String(localized: "saved_rate_date") : String(localized: "rate_date")
        return String(format: format, locale: locale, point.date.formatted(dateStyle))
    }

    private func rateText(_ rate: Double) -> String {
        "\(rate.formatted(.number.precision(.significantDigits(1...6)).locale(locale))) \(pair.toCode)"
    }
}

private struct HistoryChartPoint: Identifiable {
    let date: Date
    let rate: Double
    var id: Date { date }
}

/// Owns the shared history subscription and maps server dates to chart points in UTC.
@MainActor
private final class RateHistoryScreenModel: ObservableObject {
    @Published private(set) var state: RateHistoryUiState
    private let history: IosRateHistory

    private static let dateFormatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .iso8601)
        formatter.timeZone = .gmt
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter
    }()

    init(pair: RateHistoryPair, converter: ConverterScreenModel, now: Date = .now) {
        var calendar = Calendar(identifier: .iso8601)
        calendar.timeZone = .gmt
        let firstDate = calendar.date(byAdding: .day, value: -29, to: now) ?? now
        history = converter.rateHistory(
            for: pair,
            firstDate: Self.dateFormatter.string(from: firstDate),
            lastDate: Self.dateFormatter.string(from: now)
        )
        state = history.viewModel.currentState
        history.observeState { [weak self] state in self?.state = state }
    }

    var points: [HistoryChartPoint] {
        state.points.compactMap { point in
            Self.dateFormatter.date(from: point.date).map { HistoryChartPoint(date: $0, rate: point.rate) }
        }
    }

    func refresh() { history.viewModel.refresh() }

    deinit { history.close() }
}
