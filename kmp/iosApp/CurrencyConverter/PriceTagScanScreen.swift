import AVFoundation
import CurrencyShared
import SwiftUI
import UIKit

struct PriceTagScanScreen: View {
    @Environment(\.dismiss) private var dismiss
    @FocusState private var editsAmount: Bool
    @StateObject private var model: PriceTagScanModel
    @State private var showsCamera = false
    @State private var picker: CurrencyPicker?

    init(state: ConverterUiState, actions: ConverterViewModel) {
        _model = StateObject(wrappedValue: PriceTagScanModel(state: state, actions: actions))
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Button {
                        editsAmount = false
                        Task { await openCamera() }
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
                        model.stopReading()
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

@MainActor
private final class PriceTagScanModel: ObservableObject {
    let actions: ConverterViewModel
    @Published var amount = ""
    @Published var fromCode: String
    @Published var toCode: String
    @Published private(set) var candidates: [ScannedPrice] = []
    @Published private(set) var selectedCandidate: Int?
    @Published private(set) var notice: LocalizedStringKey?
    @Published private(set) var isReading = false
    @Published private(set) var requestingCamera = false

    private var recognition: Task<Void, Never>?

    init(state: ConverterUiState, actions: ConverterViewModel) {
        self.actions = actions
        fromCode = state.fromCode
        toCode = state.toCode
    }

    var canApply: Bool { !isReading && actions.canUseScannedPrice(amount: amount) }

    func canOpenCamera() async -> Bool {
        guard !requestingCamera else { return false }
        guard UIImagePickerController.isSourceTypeAvailable(.camera) else {
            notice = "scan_camera_unavailable"
            return false
        }

        requestingCamera = true
        defer { requestingCamera = false }

        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            return true
        case .notDetermined:
            if await AVCaptureDevice.requestAccess(for: .video) { return true }
        default:
            break
        }
        notice = "scan_camera_denied"
        return false
    }

    func read(_ image: UIImage) {
        stopReading()
        guard let pixels = image.cgImage else {
            notice = "scan_no_prices"
            return
        }
        let orientation = image.imageOrientation.visionOrientation
        notice = nil
        isReading = true
        recognition = Task {
            let lines = await PriceTagTextRecognition.lines(in: pixels, orientation: orientation)
            guard !Task.isCancelled else { return }
            isReading = false
            candidates = actions.scannedPrices(lines: lines)
            selectedCandidate = nil
            amount = ""
            if candidates.count == 1 {
                select(0)
            } else if candidates.isEmpty {
                notice = "scan_no_prices"
            }
        }
    }

    func stopReading() {
        recognition?.cancel()
        recognition = nil
        isReading = false
    }

    func select(_ index: Int) {
        let price = candidates[index]
        selectedCandidate = index
        amount = price.amount
        if let code = price.currencyCode { fromCode = code }
    }

    func apply() -> Bool {
        actions.useScannedPrice(amount: amount, fromCode: fromCode, toCode: toCode)
    }
}
