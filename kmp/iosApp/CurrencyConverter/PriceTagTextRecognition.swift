import ImageIO
import Vision

/// Runs synchronous Vision recognition off the caller’s actor and forwards task cancellation.
enum PriceTagTextRecognition {
    static func lines(in pixels: CGImage, orientation: CGImagePropertyOrientation) async -> [String] {
        let recognition = Task.detached(priority: .userInitiated) {
            guard !Task.isCancelled else { return [String]() }
            let request = VNRecognizeTextRequest()
            request.recognitionLevel = .accurate
            request.usesLanguageCorrection = false
            let handler = VNImageRequestHandler(cgImage: pixels, orientation: orientation)
            do {
                try handler.perform([request])
                return request.results?.compactMap { $0.topCandidates(1).first?.string } ?? []
            } catch {
                return []
            }
        }
        return await withTaskCancellationHandler {
            await recognition.value
        } onCancel: {
            recognition.cancel()
        }
    }
}
