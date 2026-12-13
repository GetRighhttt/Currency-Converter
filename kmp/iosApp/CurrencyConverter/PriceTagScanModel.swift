//
//  PriceTagScanModel.swift
//  CurrencyConverter
//
//  Created by Stefan Bayne on 12/13/26.
//

import AVFoundation
import CurrencyShared
import ImageIO
import SwiftUI
import UIKit

/// Owns camera authorization and one bounded scan; only the active generation can publish results.
@MainActor
final class PriceTagScanModel: ObservableObject {
    let actions: ConverterViewModel
    @Published var amount = ""
    @Published var fromCode: String
    @Published var toCode: String
    @Published private(set) var candidates: [ScannedPrice] = []
    @Published private(set) var selectedCandidate: Int?
    @Published private(set) var notice: LocalizedStringKey?
    @Published private(set) var isReading = false
    @Published private(set) var requestingCamera = false

    private let taskScope = ViewModelTaskScope()
    private var recognition: Task<Void, Never>?
    private var deadline: Task<Void, Never>?
    private var generation = UUID()
    private let recognitionLimit: Duration
    private let recognize: (CGImage, CGImagePropertyOrientation) async -> [String]

    /// Injects recognition and its deadline for lifecycle verification; production scans allow five seconds.
    init(
        state: ConverterUiState, actions: ConverterViewModel,
        recognitionLimit: Duration = .seconds(5),
        recognize: @escaping (CGImage, CGImagePropertyOrientation) async -> [String] = PriceTagTextRecognition.lines
    ) {
        self.recognitionLimit = recognitionLimit
        self.recognize = recognize
        self.actions = actions
        fromCode = state.fromCode
        toCode = state.toCode
    }

    var canApply: Bool { !isReading && actions.canUseScannedPrice(amount: amount) }

    /// Discards permission completions after cancellation or dismissal of this scan session.
    func canOpenCamera() async -> Bool {
        guard
            !Task.isCancelled,
            !requestingCamera,
            !isReading
        else {
            return false
        }
        let requestID = generation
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
            let allowed = await AVCaptureDevice.requestAccess(for: .video)
            guard !Task.isCancelled, generation == requestID else { return false }
            if allowed { return true }
        default:
            break
        }
        notice = "scan_camera_denied"
        return false
    }

    /// Bounds each capture to five seconds by default; late OCR results never update a newer scan.
    func read(_ image: UIImage) {
        stopReading()
        candidates = []
        selectedCandidate = nil
        amount = ""
        notice = nil
        guard let pixels = image.cgImage else {
            notice = "scan_no_prices"
            return
        }
        let requestID = generation
        let orientation = image.imageOrientation.visionOrientation
        let recognize = recognize
        isReading = true
        startDeadline(for: requestID)
        recognition = Task.scoped(
            to: taskScope,
            operation: {
                await recognize(pixels, orientation)
            },
            onSuccess: { [weak self] lines in
                guard let self, self.generation == requestID else { return }
                self.completeRecognition(with: lines)
            },
            onFailure: { [weak self] _ in
                guard let self, self.generation == requestID else { return }
                self.stopReading()
                self.notice = "scan_no_prices"
            }
        )
    }

    /// Invalidates pending recognition and camera permission results without discarding manual edits.
    func stopReading() {
        generation = UUID()
        taskScope.cancelAll()
        deadline = nil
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

    /// Keeps the UI deadline independent of synchronous Vision work that may finish after cancellation.
    private func startDeadline(for requestID: UUID) {
        deadline = Task.scoped(to: taskScope) { [weak self, recognitionLimit] in
            do { try await Task.sleep(for: recognitionLimit) } catch { return }
            guard
                let self,
                self.generation == requestID,
                self.isReading
            else {
                return
            }
            self.stopReading()
            self.notice = "scan_timed_out"
        }
    }

    private func completeRecognition(with lines: [String]) {
        deadline?.cancel()
        deadline = nil
        recognition = nil
        isReading = false
        candidates = actions.scannedPrices(lines: lines)
        if candidates.count == 1 {
            select(0)
        } else if candidates.isEmpty {
            notice = "scan_no_prices"
        }
    }
}
