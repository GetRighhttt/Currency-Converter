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
    static let splashDuration: Duration = .milliseconds(500)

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

extension View {
    func mapSelectionPulse(isSelected: Bool) -> some View {
        modifier(MapSelectionPulse(isSelected: isSelected))
    }
}

private struct MapSelectionPulse: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    let isSelected: Bool

    func body(content: Content) -> some View {
        content.background {
            if isSelected {
                if reduceMotion || scenePhase != .active {
                    ring(progress: 0)
                } else {
                    TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { context in
                        let period = 1.8
                        let seconds = context.date.timeIntervalSinceReferenceDate
                        ring(progress: seconds.truncatingRemainder(dividingBy: period) / period)
                    }
                }
            }
        }
    }

    private func ring(progress: Double) -> some View {
        let diameter = 22 + 20 * progress
        return Circle()
            .stroke(ConverterTheme.Colors.accent.opacity(0.65 * (1 - progress)), lineWidth: 2)
            .frame(width: diameter, height: diameter)
            .allowsHitTesting(false)
            .accessibilityHidden(true)
    }
}

/// Draws the unselected dots together so each map uses one animation timeline.
struct UnselectedMapPins: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    let centers: [CGPoint]
    let diameter: CGFloat
    var haloDiameter: CGFloat? = nil
    var peakGrowth: Double = 0.12
    let isVisible: Bool

    var body: some View {
        let animates = isVisible && !reduceMotion && scenePhase == .active
        TimelineView(.animation(minimumInterval: 1.0 / 30.0, paused: !animates)) { timeline in
            Canvas { context, _ in
                let cycle = timeline.date.timeIntervalSinceReferenceDate / 1.8
                for (index, center) in centers.enumerated() {
                    if let haloDiameter {
                        context.fill(circle(at: center, diameter: haloDiameter), with: .color(.black.opacity(0.32)))
                    }
                    let progress = cycle + Double(index) * 0.19
                    let scale = animates ? 1 + peakGrowth * (1 - cos(2 * .pi * progress)) / 2 : 1
                    let size = diameter * scale
                    context.fill(circle(at: center, diameter: size), with: .color(ConverterTheme.Colors.accent))
                    context.stroke(circle(at: center, diameter: size - 1), with: .color(.black.opacity(0.55)))
                }
            }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private func circle(at center: CGPoint, diameter: CGFloat) -> Path {
        Path(ellipseIn: CGRect(
            x: center.x - diameter / 2,
            y: center.y - diameter / 2,
            width: diameter,
            height: diameter
        ))
    }
}
