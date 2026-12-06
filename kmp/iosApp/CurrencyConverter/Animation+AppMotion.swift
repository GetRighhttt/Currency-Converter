import SwiftUI

/// Defines converter motion curves and the poses used by the coin timelines.
extension Animation {
    static let currencySwapTurn = easeInOut(duration: 0.9)
    static let currencyCoinHaloReturn = spring(response: 0.38, dampingFraction: 0.55)
}

extension TimelineSchedule where Self == AnimationTimelineSchedule {
    static func coinFrames(paused: Bool) -> Self { .animation(paused: paused) }
}

struct IntroCoinMotion {
    static let haloPeakScale = 1.13

    let angle: Double
    let scale: Double
    let offset: Double

    init(date: Date, reduceMotion: Bool) {
        let seconds = date.timeIntervalSinceReferenceDate
        let cycle = reduceMotion ? 0 : seconds.truncatingRemainder(dividingBy: 2.4) / 2.4
        let lift = sin(cycle * .pi)
        angle = cycle * 360
        scale = 1 + 0.03 * lift
        offset = -8 * lift
    }
}

struct LoadingCoinMotion {
    struct Pose {
        let angle: Double
        let rise: Double
    }

    let leading: Pose
    let trailing: Pose

    init(date: Date, reduceMotion: Bool) {
        let seconds = date.timeIntervalSinceReferenceDate

        func angle(period: TimeInterval) -> Double {
            reduceMotion ? 0 : seconds.truncatingRemainder(dividingBy: period) / period * 360
        }

        func rise(period: TimeInterval, phase: Double) -> Double {
            guard !reduceMotion else { return 0 }
            let cycle = seconds.truncatingRemainder(dividingBy: period) / period
            return (1 - cos(cycle * 2 * .pi + phase)) * 2
        }

        leading = Pose(angle: angle(period: 1.1), rise: rise(period: 0.84, phase: 0))
        trailing = Pose(angle: -angle(period: 1.4), rise: rise(period: 1.04, phase: .pi))
    }
}
