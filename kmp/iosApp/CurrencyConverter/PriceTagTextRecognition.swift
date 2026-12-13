//
//  PriceTagTextRecognition.swift
//  CurrencyConverter
//
//  Created by Stefan Bayne on 12/11/26.
//

import ImageIO
import Vision

/// Runs synchronous Vision recognition off the caller’s actor and forwards task cancellation.
enum PriceTagTextRecognition {
    static func lines(in pixels: CGImage, orientation: CGImagePropertyOrientation) async -> [String] {
        let request = CancellablePriceTagRequest()
        let recognition = Task.detached(priority: .userInitiated) {
            guard !Task.isCancelled else { return [String]() }
            let visionRequest = request.value
            visionRequest.recognitionLevel = .accurate
            visionRequest.usesLanguageCorrection = false
            let handler = VNImageRequestHandler(cgImage: pixels, orientation: orientation)
            do {
                try Task.checkCancellation()
                try handler.perform([visionRequest])
                try Task.checkCancellation()
                return visionRequest.results?.compactMap { $0.topCandidates(1).first?.string } ?? []
            } catch {
                return []
            }
        }
        return await withTaskCancellationHandler {
            await recognition.value
        } onCancel: {
            request.value.cancel()
            recognition.cancel()
        }
    }
}

/// Shares only the request cancellation handle with the task's cancellation callback.
/// Request configuration and result access remain confined to the recognition worker.
private final class CancellablePriceTagRequest: @unchecked Sendable {
    let value = VNRecognizeTextRequest()
}
