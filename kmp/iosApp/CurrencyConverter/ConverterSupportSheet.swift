import SwiftUI

/// Shows how the converter handles data and gives users a way to contact support.
struct ConverterSupportSheet: View {
    @Environment(\.dismiss) private var dismiss
    private let contact = "stefanbusiness95@gmail.com"
    private let policyPage = URL(string: "https://currency-converter-help.neongrant3.chatgpt.site/#privacy")

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: ConverterTheme.Spacing.section) {
                    policySection("privacy_rates_title", text: "privacy_rates_body")
                    policySection("privacy_device_title", text: "privacy_device_body")
                    if let policyPage {
                        Link(destination: policyPage) {
                            Text("privacy_online")
                                .frame(minHeight: ConverterTheme.Size.touchTarget, alignment: .leading)
                                .contentShape(Rectangle())
                        }
                        .accessibilityIdentifier("converterPrivacyPolicyLink")
                    }
                    VStack(alignment: .leading, spacing: ConverterTheme.Spacing.label) {
                        Text("support_title")
                            .font(ConverterTheme.Typography.label)
                            .foregroundStyle(ConverterTheme.Colors.ink)
                            .accessibilityAddTraits(.isHeader)
                        Text("support_body")
                            .foregroundStyle(ConverterTheme.Colors.muted)
                        if let email = URL(string: "mailto:\(contact)") {
                            Link(contact, destination: email)
                                .frame(minHeight: ConverterTheme.Size.touchTarget, alignment: .leading)
                        }
                    }
                }
                .font(ConverterTheme.Typography.body)
                .padding(ConverterTheme.Spacing.screen)
                .frame(maxWidth: ConverterTheme.Size.screenMaxWidth, alignment: .leading)
                .frame(maxWidth: .infinity)
            }
            .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
            .navigationTitle("privacy_support")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("close") { dismiss() }
                }
            }
        }
    }

    private func policySection(_ title: LocalizedStringKey, text: LocalizedStringKey) -> some View {
        VStack(alignment: .leading, spacing: ConverterTheme.Spacing.label) {
            Text(title)
                .font(ConverterTheme.Typography.label)
                .foregroundStyle(ConverterTheme.Colors.ink)
                .accessibilityAddTraits(.isHeader)
            Text(text)
                .foregroundStyle(ConverterTheme.Colors.muted)
        }
    }
}
