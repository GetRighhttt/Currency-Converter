//
//  PriceTagScanScreen.swift
//  CurrencyConverter
//
//  Created by Stefan Bayne on 12/11/26.
//

import CurrencyShared
import SwiftUI

struct PriceTagScanScreen: View {
    @Environment(\.dismiss) private var dismiss
    @FocusState private var editsAmount: Bool
    @StateObject private var model: PriceTagScanModel
    @State private var showsCamera = false
    @State private var picker: CurrencyPicker?
    @State private var cameraRequest: Task<Void, Never>?

    init(state: ConverterUiState, actions: ConverterViewModel) {
        _model = StateObject(wrappedValue: PriceTagScanModel(state: state, actions: actions))
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Button {
                        editsAmount = false
                        cameraRequest?.cancel()
                        cameraRequest = Task { await openCamera() }
                    } label: {
                        Label("scan_open_camera", systemImage: "camera")
                    }
                    .disabled(model.isReading || model.requestingCamera)
                    .accessibilityIdentifier("openPriceTagCamera")

                    if let notice = model.notice {
                        Text(notice)
                            .foregroundStyle(ConverterTheme.Colors.muted)
                    }

                    if model.isReading {
                        ProgressView("reading_price_tag")
                    }
                }

                if model.candidates.count > 1 {
                    Section("scan_candidate_prices") {
                        ForEach(model.candidates.indices, id: \.self) { index in
                            let price = model.candidates[index]
                            Button {
                                editsAmount = false
                                model.select(index)
                            } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(price.amount)
                                            .font(ConverterTheme.Typography.currency.monospacedDigit())
                                        if price.original != price.amount {
                                            Text(price.original)
                                                .font(ConverterTheme.Typography.compactLabel)
                                                .foregroundStyle(ConverterTheme.Colors.muted)
                                        }
                                    }
                                    Spacer(minLength: 8)
                                    if model.selectedCandidate == index {
                                        Image(systemName: "checkmark").accessibilityHidden(true)
                                    }
                                }
                            }
                            .accessibilityAddTraits(model.selectedCandidate == index ? .isSelected : [])
                        }
                    }
                }

                Section("scan_confirm_price") {
                    TextField("amount", text: $model.amount)
                        .keyboardType(.decimalPad)
                        .focused($editsAmount)
                        .accessibilityIdentifier("scannedPriceAmount")
                    currencyRow(.source, code: model.fromCode)
                    currencyRow(.target, code: model.toCode)
                }

                Section {
                    ConverterPrimaryButton(title: "scan_use_price") {
                        if model.apply() { dismiss() }
                    }
                    .disabled(!model.canApply)
                    .accessibilityIdentifier("useScannedPrice")
                }
            }
            .scrollContentBackground(.hidden)
            .background(ConverterTheme.Colors.canvas)
            .navigationTitle("scan_price_tag")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("close") {
                        close()
                        dismiss()
                    }
                }
            }
        }
        .fullScreenCover(isPresented: $showsCamera) {
            PriceTagCamera { image in
                showsCamera = false
                if let image { model.read(image) }
            }
            .ignoresSafeArea()
        }
        .onDisappear {
            // Full-screen capture temporarily hides this view; retain that camera session.
            if !showsCamera { close() }
        }
        .sheet(item: $picker) { side in
            CurrencyPickerScreen(
                title: side == .source ? "scan_price_currency" : "scan_convert_to",
                selection: side == .source ? model.fromCode : model.toCode,
                actions: model.actions
            ) { code in
                switch side {
                case .source: model.fromCode = code
                case .target: model.toCode = code
                }
            }
        }
    }

    private func close() {
        cameraRequest?.cancel()
        cameraRequest = nil
        model.stopReading()
    }

    private func openCamera() async {
        if await model.canOpenCamera(), !Task.isCancelled {
            showsCamera = true
        }
    }

    private func currencyRow(_ side: CurrencyPicker, code: String) -> some View {
        Button {
            editsAmount = false
            picker = side
        } label: {
            LabeledContent {
                Text(code).font(ConverterTheme.Typography.currency.monospaced())
            } label: {
                Text(side == .source ? "scan_price_currency" : "scan_convert_to")
            }
        }
    }
}
