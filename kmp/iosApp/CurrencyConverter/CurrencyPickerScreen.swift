import CurrencyShared
import SwiftUI

enum CurrencyPicker: String, Identifiable {
    case source
    case target

    var id: Self { self }
    var label: LocalizedStringKey { self == .source ? "source_currency" : "target_currency" }
    var title: LocalizedStringKey { self == .source ? "select_source" : "select_target" }
}

/// Keeps the active search query for the presented currency picker.
struct CurrencyPickerScreen: View {
    @Environment(\.dismiss) private var dismiss
    @State private var query = ""

    let picker: CurrencyPicker
    let selection: String
    let actions: ConverterViewModel

    var body: some View {
        NavigationStack {
            let currencies = actions.searchCurrencies(query: query)
            List(currencies, id: \.code) { currency in
                let isSelected = currency.code == selection
                Button {
                    select(currency.code)
                } label: {
                    HStack(spacing: ConverterTheme.Spacing.compact) {
                        Text(currency.code)
                            .font(ConverterTheme.Typography.currency.monospaced())
                        Text("·").accessibilityHidden(true)
                        Text(currency.name)
                            .font(ConverterTheme.Typography.body)
                        Spacer()
                        if isSelected {
                            Image(systemName: "checkmark")
                                .accessibilityHidden(true)
                        }
                    }
                    .foregroundStyle(isSelected ? ConverterTheme.Colors.onSelection : ConverterTheme.Colors.ink)
                    .padding(.vertical, ConverterTheme.Spacing.label)
                }
                .accessibilityAddTraits(isSelected ? .isSelected : [])
                .listRowBackground(isSelected ? ConverterTheme.Colors.selection : ConverterTheme.Colors.surface)
            }
            .scrollContentBackground(.hidden)
            .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
            .overlay {
                if currencies.isEmpty {
                    Text("no_currencies")
                        .foregroundStyle(ConverterTheme.Colors.muted)
                }
            }
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "currency_search")
            .navigationTitle(picker.title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("close") { dismiss() }
                }
            }
        }
    }

    private func select(_ code: String) {
        switch picker {
        case .source: actions.selectFromCurrency(code: code)
        case .target: actions.selectToCurrency(code: code)
        }
        dismiss()
    }
}
