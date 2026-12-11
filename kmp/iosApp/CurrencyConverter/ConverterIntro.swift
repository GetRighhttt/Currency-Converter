import SwiftUI

/// Centers the intro and calculator in the safe area and allows both to scroll at larger sizes.
struct ConverterPage<Content: View>: View {
    var maxContentWidth = ConverterTheme.Size.screenMaxWidth
    var horizontalInset = ConverterTheme.Spacing.screen
    @ViewBuilder let content: () -> Content

    var body: some View {
        GeometryReader { geometry in
            ScrollView {
                VStack(spacing: ConverterTheme.Spacing.section, content: content)
                    .padding(.horizontal, horizontalInset)
                    .padding(.vertical, ConverterTheme.Spacing.screen)
                    .frame(maxWidth: maxContentWidth)
                    .frame(maxWidth: .infinity, minHeight: geometry.size.height)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
    }
}

/// Explains the converter on first launch and offers a tappable coin introduction.
struct ConverterIntro: View {
    @State private var canStart = false
    let onStart: () -> Void

    var body: some View {
        ConverterPage {
            CoinStage()
            VStack(spacing: ConverterTheme.Spacing.row) {
                Text("intro_title")
                    .font(ConverterTheme.Typography.screenTitle)
                    .foregroundStyle(ConverterTheme.Colors.ink)
                    .accessibilityAddTraits(.isHeader)
                Text("intro_copy")
                    .font(ConverterTheme.Typography.body)
                    .foregroundStyle(ConverterTheme.Colors.muted)
            }
            .multilineTextAlignment(.center)
            ConverterPrimaryButton(title: "intro_start", action: onStart)
                .disabled(!canStart)
        }
        .task {
            guard !canStart else { return }
            try? await Task.sleep(for: .milliseconds(1500))
            guard !Task.isCancelled else { return }
            canStart = true
        }
    }
}

struct ConverterSplash: View {
    let onFinish: () -> Void

    var body: some View {
        CoinStage(isInteractive: false)
            .accessibilityHidden(true)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(ConverterTheme.Colors.canvas.ignoresSafeArea())
            .task {
                try? await Task.sleep(for: IntroCoinMotion.splashDuration)
                guard !Task.isCancelled else { return }
                onFinish()
            }
    }
}

private struct CoinStage: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var pulse = 0
    @State private var haloScale = 1.0
    var isInteractive = true

    var body: some View {
        TimelineView(.coinFrames(paused: reduceMotion || scenePhase != .active)) { context in
            let motion = IntroCoinMotion(date: context.date, reduceMotion: reduceMotion)
            ZStack {
                Circle()
                    .fill(ConverterTheme.Colors.accent.opacity(0.16))
                    .frame(width: ConverterTheme.Size.coinHalo, height: ConverterTheme.Size.coinHalo)
                    .scaleEffect(haloScale)
                orbitingBubbles
                    .rotationEffect(.degrees(-motion.angle))
                let coin = Image("CoinMark")
                    .resizable()
                    .scaledToFit()
                    .frame(width: ConverterTheme.Size.coin, height: ConverterTheme.Size.coin)
                    .rotationEffect(.degrees(motion.angle))
                    .scaleEffect(motion.scale)
                    .offset(y: motion.offset)
                if isInteractive {
                    Button {
                        pulse += 1
                    } label: {
                        coin
                    }
                    .buttonStyle(.plain)
                    .disabled(reduceMotion)
                    .accessibilityHidden(reduceMotion)
                    .accessibilityLabel("pulse_coin")
                    .accessibilityIdentifier("introCoin")
                } else {
                    coin
                }
            }
            .frame(width: ConverterTheme.Size.coinStage, height: ConverterTheme.Size.coinStage)
        }
        .task(id: pulse) {
            guard pulse > 0, !reduceMotion else { return }
            haloScale = IntroCoinMotion.haloPeakScale
            await Task.yield()
            guard !Task.isCancelled else { return }
            withAnimation(.currencyCoinHaloReturn) { haloScale = 1 }
        }
    }

    private var orbitingBubbles: some View {
        ZStack {
            Circle()
                .fill(ConverterTheme.Colors.accent.opacity(0.30))
                .frame(width: 18, height: 18)
                .offset(x: 71, y: -34)
            Circle()
                .fill(ConverterTheme.Colors.accent.opacity(0.36))
                .frame(width: 11, height: 11)
                .offset(x: -77, y: 29)
        }
        .frame(width: ConverterTheme.Size.coinStage, height: ConverterTheme.Size.coinStage)
        .accessibilityHidden(true)
    }
}
