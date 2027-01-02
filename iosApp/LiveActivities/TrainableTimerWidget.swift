import ActivityKit
import AppIntents
import SwiftUI
import WidgetKit

@main
struct TrainableTimerWidgets: WidgetBundle {
    var body: some Widget {
        TrainableTimerWidget()
        RoutineHomeWidget()
        WeeklyGoalHomeWidget()
        QuickStartHomeWidget()
        OpenAppLockWidget()
    }
}

struct TrainableTimerWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: TrainableTimerAttributes.self) { context in
            Group {
                if context.attributes.kind == liveKind {
                    LiveCardLockView(activityID: context.activityID, state: context.state, isStale: context.isStale)
                } else {
                    LockScreenTimerView(kind: context.attributes.kind, activityID: context.activityID,
                                        state: context.state, isStale: context.isStale)
                }
            }
            .activityBackgroundTint(TimerPalette.background)
            .activitySystemActionForegroundColor(.white)
        } dynamicIsland: { context in
            if context.attributes.kind == liveKind { return liveIsland(context) }
            let state = context.state
            let kind = context.attributes.kind
            let accent = TimerPalette.accent(state.accentARGB)
            let done = state.isFinished(kind: kind, isStale: context.isStale)
            let clock = state.clock(kind: kind, isStale: context.isStale)
            return DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    IslandHeaderLeading(label: done && !state.finishedText.isEmpty ? state.finishedText : state.title, accent: accent)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    Group {
                        if done { DoneBadge(accent: accent, lineWidth: 2.5) }
                        else { TimerRing(interval: clock, accent: accent) }
                    }
                    .frame(width: 20, height: 20)
                    .frame(height: CardMetrics.islandHeader)
                    .padding(.trailing, CardMetrics.islandInset)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    VStack(alignment: .leading, spacing: CardMetrics.islandSpacing) {
                        HeroRow(title: state.exercise.isEmpty ? state.detail : state.exercise,
                                detail: state.exercise.isEmpty ? "" : state.setLine, height: CardMetrics.islandHeroRow) {
                            TimerHero(kind: kind, state: state, isStale: context.isStale, accent: accent, size: CardMetrics.islandHero)
                        }
                        TimerButtons(kind: kind, activityID: context.activityID, state: state, accent: accent, isStale: context.isStale)
                    }
                    .padding(.horizontal, CardMetrics.islandInset)
                }
            } compactLeading: {
                AppMark()
                    .frame(width: 18, height: 18)
                    .padding(.leading, 2)
            } compactTrailing: {
                // Rest is over: time to lift.
                let over = Image(systemName: kind == emomKind ? "flag.checkered" : "figure.strengthtraining.traditional")
                ByIslandWidth {
                    Group {
                        if done { over } else { TimerCountdown(interval: clock).frame(width: 40, alignment: .trailing) }
                    }
                    .font(.system(.footnote, design: .rounded, weight: .semibold))
                } narrow: {
                    Group {
                        if done { over } else { TimerCountdown(interval: clock) }
                    }
                    .inNarrowIsland()
                }
                .foregroundStyle(accent)
            } minimal: {
                Group {
                    if done { DoneBadge(accent: accent, lineWidth: 2.5) }
                    else { TimerRing(interval: state.clock(kind: kind, isStale: context.isStale), accent: accent) }
                }
                .frame(width: 20, height: 20)
            }
            .keylineTint(accent)
        }
    }
}

// MARK: - One grid for every card

/// Every card and every state is drawn on the same lines, so nothing jumps when the state changes: a small header
/// (what is on, where the workout stands), the big value with two lines of text beside it, the bar, the buttons.
/// The Lock Screen cuts a Live Activity taller than 160 pt: the four rows take about 140.
private enum CardMetrics {
    static let spacing: CGFloat = 8
    static let hero: CGFloat = 38
    static let heroRow: CGFloat = 40
    static let heroBox: CGFloat = 92
    static let button: CGFloat = 30
    static let timeButton: CGFloat = 66
    static let barRow: CGFloat = 14
    /// The expanded Dynamic Island is cut at about 160 pt with the camera's row in it: its rows are a little tighter.
    static let islandSpacing: CGFloat = 6
    static let islandHero: CGFloat = 34
    static let islandHeroRow: CGFloat = 36
    static let islandBarRow: CGFloat = 12
    static let islandHeader: CGFloat = 24
    static let islandInset: CGFloat = 10
    static let islandNarrow: CGFloat = 28
}

/// "Rest · Exercise 2 of 6" on the left (the first word in the theme colour), something small on the right.
private struct CardHeader<Trailing: View>: View {
    let label: String
    let side: String
    let accent: Color
    @ViewBuilder var trailing: () -> Trailing

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 8) {
            (Text(label).fontWeight(.semibold).foregroundStyle(accent)
             + Text(label.isEmpty || side.isEmpty ? side : " · \(side)").foregroundStyle(.white.opacity(0.6)))
                .lineLimit(1).minimumScaleFactor(0.75)
            Spacer(minLength: 8)
            trailing().foregroundStyle(.white.opacity(0.6))
        }
        .font(.caption)
    }
}

/// The big value and, beside it, the exercise with its set under it. One height for every state.
private struct HeroRow<Hero: View>: View {
    let title: String
    let detail: String
    var height: CGFloat = CardMetrics.heroRow
    @ViewBuilder var hero: () -> Hero

    var body: some View {
        HStack(alignment: .center, spacing: 12) {
            hero()
            VStack(alignment: .leading, spacing: 1) {
                if !title.isEmpty {
                    Text(title).font(.subheadline.weight(.semibold)).lineLimit(1).minimumScaleFactor(0.8)
                }
                if !detail.isEmpty {
                    Text(detail).font(.caption).foregroundStyle(.white.opacity(0.7)).lineLimit(1).minimumScaleFactor(0.8)
                }
            }
            .frame(minWidth: 110, maxWidth: .infinity, alignment: .leading)
        }
        .frame(height: height)
    }
}

/// The word of what is on, beside the camera of the expanded Dynamic Island. No mark here: that side is narrow,
/// and with the mark a longer word ("Rest over") would shrink until it reads smaller than the rest of the card.
private struct IslandHeaderLeading: View {
    let label: String
    let accent: Color

    var body: some View {
        Text(label).font(.caption.weight(.semibold)).foregroundStyle(accent).lineLimit(1).minimumScaleFactor(0.8)
            .frame(height: CardMetrics.islandHeader)
            .padding(.leading, CardMetrics.islandInset)
    }
}

/// Turned on its side, and always on an iPhone Duo, where it stands upright, the Dynamic Island has no room to grow:
/// each side of it is a circle of 28 pt, and what is wider is cut. There the [narrow] side is drawn.
private struct ByIslandWidth<Wide: View, Narrow: View>: View {
    @ViewBuilder var wide: () -> Wide
    @ViewBuilder var narrow: () -> Narrow

    var body: some View {
        if #available(iOS 27.0, *) { Reader(wide: wide, narrow: narrow) } else { wide() }
    }

    @available(iOS 27.0, *)
    private struct Reader: View {
        let wide: () -> Wide
        let narrow: () -> Narrow
        @Environment(\.isDynamicIslandLimitedInWidth) private var isNarrow

        var body: some View {
            if isNarrow { narrow() } else { wide() }
        }
    }
}

private extension View {
    /// Small text or a symbol that fits the circle of a narrow Dynamic Island: "1:56" whole, longer ones shrunk.
    func inNarrowIsland() -> some View {
        font(.system(size: 12, weight: .semibold, design: .rounded))
            .multilineTextAlignment(.center)
            .lineLimit(1).minimumScaleFactor(0.5)
            .frame(width: CardMetrics.islandNarrow, height: CardMetrics.islandNarrow)
    }
}

// MARK: - Lock Screen, one timer (rest, warm-up or EMOM without the workout's card)

/// The big value of a timer card: its countdown, then a check once it is over (never a frozen 0:00).
private struct TimerHero: View {
    let kind: String
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool
    let accent: Color
    let size: CGFloat
    @Environment(\.isLuminanceReduced) private var luminanceReduced

    var body: some View {
        Group {
            if state.isFinished(kind: kind, isStale: isStale) {
                Image(systemName: "checkmark").font(.system(size: size * 0.7, weight: .bold)).foregroundStyle(accent)
            } else {
                BigCountdown(interval: state.clock(kind: kind, isStale: isStale), size: size, showsBell: luminanceReduced)
            }
        }
        .frame(width: CardMetrics.heroBox + (luminanceReduced ? 24 : 0), alignment: .leading)
    }
}

private struct LockScreenTimerView: View {
    let kind: String
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool

    var body: some View {
        let accent = TimerPalette.accent(state.accentARGB)
        let done = state.isFinished(kind: kind, isStale: isStale)
        VStack(alignment: .leading, spacing: CardMetrics.spacing) {
            CardHeader(label: done && !state.finishedText.isEmpty ? state.finishedText : state.title, side: "", accent: accent) {
                if kind == emomKind, !done, !state.paused, !state.showsRunEnd(kind: kind, isStale: isStale) {
                    // The minute is the big clock: the whole run counts down here
                    Label { TimerCountdown(interval: state.startedAt...state.endsAt).multilineTextAlignment(.trailing) }
                        icon: { Image(systemName: "flag.checkered") }
                        .labelStyle(.titleAndIcon)
                } else {
                    AppMark().frame(width: 14, height: 14)
                }
            }
            HeroRow(title: state.exercise.isEmpty ? state.detail : state.exercise,
                    detail: state.exercise.isEmpty ? "" : state.setLine) {
                TimerHero(kind: kind, state: state, isStale: isStale, accent: accent, size: CardMetrics.hero)
            }
            TimerButtons(kind: kind, activityID: activityID, state: state, accent: accent, isStale: isStale)
        }
        .padding(.horizontal, 16).padding(.vertical, 12)
        .foregroundStyle(.white)
    }
}

/// The buttons of a timer card: the countdown's, the finished rest's, the EMOM run's.
private struct TimerButtons: View {
    let kind: String
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let accent: Color
    let isStale: Bool

    var body: some View {
        if kind == emomKind {
            EmomButtons(activityID: activityID, state: state, accent: accent, height: CardMetrics.button)
        } else if !state.isFinished(kind: kind, isStale: isStale) {
            TimerControlButtons(activityID: activityID, state: state, accent: accent, height: CardMetrics.button)
                .disabled(isStale)
        } else if state.hasFinishedRow(kind: kind) {
            FinishedActionRow(activityID: activityID, state: state, accent: accent, height: CardMetrics.button)
        }
    }
}

// MARK: - Pieces

/// A full ring with a check: the countdown is over.
private struct DoneBadge: View {
    let accent: Color
    let lineWidth: CGFloat

    var body: some View {
        ZStack {
            Circle().stroke(accent, lineWidth: lineWidth).padding(lineWidth / 2)
            Image(systemName: "checkmark").font(.system(size: lineWidth * 4, weight: .bold)).foregroundStyle(accent)
                .minimumScaleFactor(0.3)
        }
    }
}

/// System-driven ring: it empties as the time runs out, with no per-second app updates.
/// Only the built-in circular style is animated by the system for timer progress in Live Activities.
/// System-driven ring: it empties as the time runs out. A nil interval is a paused EMOM run: a still ring.
private struct TimerRing: View {
    let interval: ClosedRange<Date>?
    let accent: Color

    var body: some View {
        if let interval {
            ProgressView(timerInterval: interval, countsDown: true) { EmptyView() } currentValueLabel: { EmptyView() }
                .progressViewStyle(.circular)
                .tint(accent)
        } else {
            ProgressView(value: 0.0) { EmptyView() } currentValueLabel: { EmptyView() }
                .progressViewStyle(.circular)
                .tint(accent)
        }
    }
}

/// A seconds countdown. With the dimmed Lock Screen (Always-On) iOS stops per-second updates and timer texts turn
/// into "<1 minute"-like labels, so there the end time is shown instead ("⏱ 11:42"), which stays exact.
private struct TimerCountdown: View {
    let interval: ClosedRange<Date>?
    @Environment(\.isLuminanceReduced) private var luminanceReduced

    var body: some View {
        if let interval {
            if luminanceReduced {
                Text(interval.upperBound, style: .time)
                    .monospacedDigit()
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
            } else {
                Text(timerInterval: interval, countsDown: true, showsHours: false)
                    .monospacedDigit()
                    .contentTransition(.numericText(countsDown: true))
            }
        } else {
            Image(systemName: "pause.fill")
        }
    }
}

private let emomKind = "workout.emom"

extension TrainableTimerAttributes.ContentState {
    /// What the ring and the countdown follow: the timer, the EMOM minute, or (paused) nothing.
    /// iOS runs no app code while suspended, so once an EMOM minute ends unseen (the content turns stale at
    /// that minute) they follow the end of the whole run, which stays right until the app catches up.
    func clock(kind: String, isStale: Bool) -> ClosedRange<Date>? {
        guard kind == emomKind else { return startedAt...endsAt }
        if paused { return nil }
        if let start = roundStartsAt, let end = roundEndsAt, start < end, !isStale, end > Date() { return start...end }
        return startedAt...endsAt
    }

    /// The countdown is over (a rest/warmup past its end, or the whole EMOM run). Evaluated whenever the system
    /// renders the card: at its stale date, when the end alert arrives, or when the screen wakes.
    /// A finished rest card with buttons (or the hint to open the app) instead of nothing under its text.
    func hasFinishedRow(kind: String) -> Bool {
        kind != emomKind && (!finishedActionKeys.isEmpty || needsApp)
    }

    func isFinished(kind: String, isStale: Bool) -> Bool {
        if paused { return false }
        if kind == emomKind { return endsAt <= Date() }
        return finished || isStale || endsAt <= Date()
    }

    func showsRunEnd(kind: String, isStale: Bool) -> Bool {
        kind == emomKind && !paused && clock(kind: kind, isStale: isStale) == startedAt...endsAt
    }
}

/// Trainable's TR mark (vector, from the Android launcher drawable), kept in its own gradient colours.
private struct AppMark: View {
    var body: some View {
        Image("TrainableLogo").resizable().scaledToFit().accessibilityHidden(true)
    }
}

/// The big seconds countdown, the hero of the card. On the dimmed Lock Screen it becomes bell + end time.
private struct BigCountdown: View {
    let interval: ClosedRange<Date>?
    let size: CGFloat
    var showsBell: Bool = false

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 6) {
            if showsBell && interval != nil {
                // Dimmed Lock Screen: the time is when the countdown ends, not a countdown.
                Image(systemName: "bell.fill").font(.system(size: size * 0.42, weight: .semibold))
            }
            TimerCountdown(interval: interval)
                .font(.system(size: showsBell ? size * 0.78 : size, weight: .semibold, design: .rounded))
                .multilineTextAlignment(.leading)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
        }
        .foregroundStyle(.white)
        .fixedSize(horizontal: false, vertical: true)
    }
}

/// "−10s" and "+30s" narrow, the skip wide with its word: the one that ends the wait is the one that stands out.
private struct TimerControlButtons: View {
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let accent: Color
    let height: CGFloat

    var body: some View {
        if state.showSubtract || state.showAdd || state.showSkip {
            HStack(spacing: 8) {
                if state.showSubtract {
                    control("subtract", fill: .white.opacity(0.14), text: .white, wide: !state.showSkip) {
                        Text("−\(state.subtractSeconds)s")
                    }
                }
                if state.showAdd {
                    control("add", fill: .white.opacity(0.14), text: .white, wide: !state.showSkip) {
                        Text("+\(state.addSeconds)s")
                    }
                }
                if state.showSkip {
                    control("skip", fill: accent, text: TimerPalette.onAccent(accent: state.accentARGB), wide: true) {
                        Label { Text(state.skipLabel) } icon: { Image(systemName: "forward.end.fill") }
                            .labelStyle(.titleAndIcon)
                    }
                }
            }
            .font(.subheadline.weight(.semibold))
        }
    }

    private func control<Content: View>(_ action: String, fill: Color, text: Color, wide: Bool,
                                        @ViewBuilder content: () -> Content) -> some View {
        Button(intent: TimerControlIntent(activityID: activityID, instanceID: state.instanceID, action: action)) {
            content()
                .lineLimit(1).minimumScaleFactor(0.7)
                .monospacedDigit()
                .foregroundStyle(text)
                .frame(maxWidth: wide ? .infinity : CardMetrics.timeButton, minHeight: height)
                .background(fill, in: Capsule())
        }
        .buttonStyle(.plain)
    }
}

/// The hint of a card whose button found no open workout. Not a button: a tap on the card opens the app.
private struct OpenAppHint: View {
    let text: String
    let height: CGFloat

    var body: some View {
        Label { Text(text) } icon: { Image(systemName: "arrow.up.forward.app") }
            .labelStyle(.titleAndIcon)
            .font(.subheadline.weight(.semibold))
            .lineLimit(1).minimumScaleFactor(0.7)
            .frame(maxWidth: .infinity, minHeight: height)
            .background(.white.opacity(0.14), in: Capsule())
    }
}

/// The rest is over: "+Xs" and "✓ Set done" (the wide one), or the hint to open the app when no workout answered.
private struct FinishedActionRow: View {
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let accent: Color
    let height: CGFloat

    var body: some View {
        if state.needsApp {
            OpenAppHint(text: state.openAppText, height: height)
        } else {
            let pairs = Array(zip(state.finishedActionKeys, state.finishedActionLabels))
            HStack(spacing: 8) {
                ForEach(pairs, id: \.0) { key, label in
                    let primary = key == "rest.next"
                    Button(intent: TimerControlIntent(activityID: activityID, instanceID: state.instanceID, action: key)) {
                        Group {
                            if primary {
                                Label { Text(label) } icon: { Image(systemName: "checkmark") }.labelStyle(.titleAndIcon)
                            } else {
                                Text(label).monospacedDigit()
                            }
                        }
                        .lineLimit(1).minimumScaleFactor(0.7)
                        .foregroundStyle(primary ? TimerPalette.onAccent(accent: state.accentARGB) : .white)
                        .frame(maxWidth: primary || pairs.count == 1 ? .infinity : CardMetrics.timeButton, minHeight: height)
                        .background(primary ? accent : .white.opacity(0.14), in: Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .font(.subheadline.weight(.semibold))
        }
    }
}

private struct EmomButtons: View {
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let accent: Color
    let height: CGFloat

    var body: some View {
        let pairs = Array(zip(state.actionKeys, state.actionLabels))
        if !pairs.isEmpty {
            HStack(spacing: 8) {
                ForEach(pairs, id: \.0) { key, label in
                    let primary = key == "emom.done" || key == "emom.resume"
                    Button(intent: TimerControlIntent(activityID: activityID, instanceID: state.instanceID, action: key)) {
                        Label { Text(label) } icon: { Image(systemName: Self.symbol(key)) }
                            .labelStyle(.titleAndIcon)
                            .lineLimit(1).minimumScaleFactor(0.7)
                            .foregroundStyle(primary ? TimerPalette.onAccent(accent: state.accentARGB) : .white)
                            .frame(maxWidth: .infinity, minHeight: height)
                            .background(primary ? accent : .white.opacity(0.14), in: Capsule())
                    }
                    .buttonStyle(.plain)
                }
            }
            .font(.subheadline.weight(.semibold))
        }
    }

    private static func symbol(_ key: String) -> String {
        switch key {
        case "emom.done": return "checkmark"
        case "emom.pause": return "pause.fill"
        case "emom.resume": return "play.fill"
        default: return "stop.fill"
        }
    }
}

// MARK: - Live card of the whole workout

private let liveKind = "workout.live"

extension TrainableTimerAttributes.ContentState {
    /// The countdown the live card shows is over (a rest or warm-up past its end, a timed set at its goal).
    func liveFinished(isStale: Bool) -> Bool {
        switch liveMode {
        case "rest", "warmup", "clock": return finished || isStale || endsAt <= Date()
        default: return false
        }
    }

    /// The whole workout's clock, from its start.
    var elapsedInterval: ClosedRange<Date>? {
        guard let start = workoutStartedAt else { return nil }
        return start...(liveUntil ?? start.addingTimeInterval(43_200))
    }

    /// The bar fills the set to do while a rest or a warm-up runs: the time gone, drawn by the system.
    var fillsCurrentSet: Bool { liveMode == "rest" || liveMode == "warmup" }
}

/// The time since the workout started, right-aligned (a system timer text keeps room for more digits and would
/// sit off the edge). On the dimmed Lock Screen nothing ticks: it is left out, the bell and the end time say enough.
private struct LiveElapsed: View {
    let state: TrainableTimerAttributes.ContentState
    @Environment(\.isLuminanceReduced) private var luminanceReduced

    var body: some View {
        if let interval = state.elapsedInterval, !luminanceReduced {
            Text(timerInterval: interval, countsDown: false, showsHours: true)
                .monospacedDigit()
                .multilineTextAlignment(.trailing)
                .frame(width: 64, alignment: .trailing)
        }
    }
}

extension TrainableTimerAttributes.ContentState {
    /// The word of the header: what is on, or what a finished countdown says.
    func liveHeader(isStale: Bool) -> String {
        if liveFinished(isStale: isStale) {
            if !liveDoneLabel.isEmpty { return liveDoneLabel }
            if liveMode == "rest" || liveMode == "warmup", !finishedText.isEmpty { return finishedText }
        }
        return liveLabel
    }
}

/// The big value: the countdown on, the set's value, or the word of a finished countdown ("Go").
private struct LiveHero: View {
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool
    let size: CGFloat
    let accent: Color
    @Environment(\.isLuminanceReduced) private var luminanceReduced

    private var box: CGFloat { CardMetrics.heroBox + (luminanceReduced ? 24 : 0) }

    var body: some View {
        if state.liveFinished(isStale: isStale) {
            Group {
                if state.liveMode == "clock" || state.liveGo.isEmpty {
                    // A timed set at its goal, or a card drawn by an older version
                    Image(systemName: "checkmark").font(.system(size: size * 0.7, weight: .bold))
                } else {
                    Text(state.liveGo).font(.system(size: size, weight: .semibold, design: .rounded))
                        .lineLimit(1).minimumScaleFactor(0.5)
                }
            }
            .foregroundStyle(accent)
            .frame(width: CardMetrics.heroBox, alignment: .leading)
        } else {
            switch state.liveMode {
            case "rest", "warmup", "clock":
                BigCountdown(interval: state.startedAt...state.endsAt, size: size, showsBell: luminanceReduced)
                    .frame(width: box, alignment: .leading)
            case "emom":
                BigCountdown(interval: state.clock(kind: emomKind, isStale: isStale), size: size, showsBell: luminanceReduced)
                    .frame(width: box, alignment: .leading)
            case "stopwatch":
                Text(timerInterval: state.startedAt...state.endsAt, countsDown: false, showsHours: false)
                    .monospacedDigit()
                    .font(.system(size: size, weight: .semibold, design: .rounded))
                    .lineLimit(1).minimumScaleFactor(0.6)
                    .frame(width: CardMetrics.heroBox, alignment: .leading)
            case "done":
                Text(state.liveValue)
                    .font(.system(size: size, weight: .semibold, design: .rounded)).foregroundStyle(accent)
                    .lineLimit(1).minimumScaleFactor(0.5)
                    .frame(minWidth: CardMetrics.heroBox, alignment: .leading)
            default:
                if !state.liveValue.isEmpty {
                    Text(state.liveValue)
                        .font(.system(size: size * 0.74, weight: .semibold, design: .rounded))
                        .lineLimit(1).minimumScaleFactor(0.5)
                        .layoutPriority(1)
                }
            }
        }
    }
}

/// One piece per set: done full, the one to do outlined (filling up during a rest), the ones to come faint.
/// The set to do is never drawn full, not even once its rest is over: full means done.
private struct LiveSegmentsBar: View {
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool
    let accent: Color

    var body: some View {
        let finished = state.liveFinished(isStale: isStale)
        HStack(spacing: 4) {
            ForEach(Array(state.segments.enumerated()), id: \.offset) { _, value in
                Group {
                    if value == 2 {
                        Capsule().fill(accent)
                    } else if value == 1 && state.fillsCurrentSet && !finished {
                        // The system draws a thin track: stretched to the height of the other pieces
                        ProgressView(timerInterval: state.startedAt...state.endsAt, countsDown: false) {
                            EmptyView()
                        } currentValueLabel: { EmptyView() }
                            .progressViewStyle(.linear)
                            .tint(accent)
                            .scaleEffect(x: 1, y: 2.5, anchor: .center)
                    } else if value == 1 {
                        // Outlined, so it stands out whatever the theme colour is
                        Capsule().fill(accent.opacity(0.35))
                            .overlay(Capsule().strokeBorder(accent, lineWidth: 1.5))
                    } else {
                        Capsule().fill(.white.opacity(0.14))
                    }
                }
                .frame(maxWidth: .infinity)
                .frame(height: 6)
                .clipShape(Capsule())
            }
        }
    }
}

/// The bar of the exercise and, on its last set, what comes after it: the next exercise or the end of the workout.
private struct LiveBarRow: View {
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool
    let accent: Color
    var height: CGFloat = CardMetrics.barRow

    var body: some View {
        if !state.segments.isEmpty {
            HStack(spacing: 8) {
                LiveSegmentsBar(state: state, isStale: isStale, accent: accent)
                    .frame(minWidth: 150, maxWidth: .infinity)
                if !state.liveNext.isEmpty {
                    Label { Text(state.liveNext) } icon: {
                        Image(systemName: state.liveNextEnd ? "flag.checkered" : "arrow.right")
                    }
                    .labelStyle(.titleAndIcon)
                    .font(.caption2.weight(.medium))
                    .foregroundStyle(.white.opacity(0.7))
                    .lineLimit(1)
                }
            }
            .frame(height: height)
        }
    }
}

/// The buttons of what the card shows: "Set done" in a set, the rest/warm-up/EMOM ones, the finished rest's ones.
private struct LiveButtons: View {
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let accent: Color
    let isStale: Bool

    var body: some View {
        let height = CardMetrics.button
        switch state.liveMode {
        case "set":
            if state.needsApp {
                OpenAppHint(text: state.openAppText, height: height)
            } else if let index = state.actionKeys.firstIndex(of: "live.next") {
                Button(intent: TimerControlIntent(activityID: activityID, instanceID: state.instanceID, action: "live.next")) {
                    Label { Text(state.actionLabels[safe: index] ?? "") } icon: { Image(systemName: "checkmark") }
                        .labelStyle(.titleAndIcon)
                        .lineLimit(1).minimumScaleFactor(0.7)
                        .foregroundStyle(TimerPalette.onAccent(accent: state.accentARGB))
                        .frame(maxWidth: .infinity, minHeight: height)
                        .background(accent, in: Capsule())
                }
                .buttonStyle(.plain)
                .font(.subheadline.weight(.semibold))
            }
        case "rest", "warmup":
            if state.liveFinished(isStale: isStale) {
                if state.hasFinishedRow(kind: "workout.rest") {
                    FinishedActionRow(activityID: activityID, state: state, accent: accent, height: height)
                }
            } else {
                TimerControlButtons(activityID: activityID, state: state, accent: accent, height: height)
                    .disabled(isStale)
            }
        case "emom":
            EmomButtons(activityID: activityID, state: state, accent: accent, height: height)
        default:
            EmptyView()
        }
    }
}

private struct LiveCardLockView: View {
    let activityID: String
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool

    var body: some View {
        let accent = TimerPalette.accent(state.accentARGB)
        VStack(alignment: .leading, spacing: CardMetrics.spacing) {
            CardHeader(label: state.liveHeader(isStale: isStale), side: state.liveSide, accent: accent) {
                LiveElapsed(state: state)
            }
            HeroRow(title: state.liveTitle, detail: state.liveDetail) {
                LiveHero(state: state, isStale: isStale, size: CardMetrics.hero, accent: accent)
            }
            LiveBarRow(state: state, isStale: isStale, accent: accent)
            LiveButtons(activityID: activityID, state: state, accent: accent, isStale: isStale)
        }
        .padding(.horizontal, 16).padding(.vertical, 12)
        .foregroundStyle(.white)
    }
}

/// The small clock of the Dynamic Island: the countdown on, the word of a finished one, else the workout's time.
private struct LiveCompactClock: View {
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool

    var body: some View {
        if state.liveFinished(isStale: isStale) {
            if state.liveMode == "clock" || state.liveGo.isEmpty {
                Image(systemName: "checkmark")
            } else {
                Text(state.liveGo).lineLimit(1).minimumScaleFactor(0.6).frame(maxWidth: 44, alignment: .trailing)
            }
        } else {
            switch state.liveMode {
            case "rest", "warmup", "clock":
                TimerCountdown(interval: state.startedAt...state.endsAt)
                    .multilineTextAlignment(.trailing).frame(width: 40, alignment: .trailing)
            case "emom":
                TimerCountdown(interval: state.clock(kind: emomKind, isStale: isStale))
                    .multilineTextAlignment(.trailing).frame(width: 40, alignment: .trailing)
            case "done":
                Image(systemName: "checkmark")
            default:
                if let interval = state.elapsedInterval {
                    Text(timerInterval: interval, countsDown: false, showsHours: true)
                        .monospacedDigit().multilineTextAlignment(.trailing).frame(width: 52, alignment: .trailing)
                }
            }
        }
    }
}

/// The same in a narrow Dynamic Island. The workout's time does not fit there: during a set it says which one it is,
/// and with nothing to say it leaves the side empty, which the system then hides.
private struct LiveNarrowClock: View {
    let state: TrainableTimerAttributes.ContentState
    let isStale: Bool

    var body: some View {
        if state.liveFinished(isStale: isStale) {
            Group {
                if state.liveMode == "clock" || state.liveGo.isEmpty { Image(systemName: "checkmark") }
                else { Text(state.liveGo) }
            }
            .inNarrowIsland()
        } else {
            switch state.liveMode {
            case "rest", "warmup", "clock":
                TimerCountdown(interval: state.startedAt...state.endsAt).inNarrowIsland()
            case "emom":
                TimerCountdown(interval: state.clock(kind: emomKind, isStale: isStale)).inNarrowIsland()
            case "done":
                Image(systemName: "checkmark").inNarrowIsland()
            default:
                if !state.compactText.isEmpty { Text(state.compactText).inNarrowIsland() }
            }
        }
    }
}

private func liveIsland(_ context: ActivityViewContext<TrainableTimerAttributes>) -> DynamicIsland {
    let state = context.state
    let accent = TimerPalette.accent(state.accentARGB)
    let counting = ["rest", "warmup", "clock"].contains(state.liveMode) && !state.liveFinished(isStale: context.isStale)
    return DynamicIsland {
        DynamicIslandExpandedRegion(.leading) {
            IslandHeaderLeading(label: state.liveHeader(isStale: context.isStale), accent: accent)
        }
        DynamicIslandExpandedRegion(.trailing) {
            Text(state.liveSide)
                .font(.caption).foregroundStyle(.white.opacity(0.6)).lineLimit(1).minimumScaleFactor(0.6)
                .frame(height: CardMetrics.islandHeader)
                .padding(.trailing, CardMetrics.islandInset)
        }
        DynamicIslandExpandedRegion(.bottom) {
            VStack(alignment: .leading, spacing: CardMetrics.islandSpacing) {
                HeroRow(title: state.liveTitle, detail: state.liveDetail, height: CardMetrics.islandHeroRow) {
                    LiveHero(state: state, isStale: context.isStale, size: CardMetrics.islandHero, accent: accent)
                }
                LiveBarRow(state: state, isStale: context.isStale, accent: accent, height: CardMetrics.islandBarRow)
                LiveButtons(activityID: context.activityID, state: state, accent: accent, isStale: context.isStale)
            }
            .padding(.horizontal, CardMetrics.islandInset)
        }
    } compactLeading: {
        ByIslandWidth {
            HStack(spacing: 4) {
                AppMark().frame(width: 18, height: 18)
                if !state.compactText.isEmpty {
                    Text(state.compactText).font(.system(.footnote, design: .rounded, weight: .semibold)).foregroundStyle(accent)
                }
            }
            .padding(.leading, 2)
        } narrow: {
            AppMark().frame(width: 20, height: 20)
        }
    } compactTrailing: {
        ByIslandWidth {
            LiveCompactClock(state: state, isStale: context.isStale)
                .font(.system(.footnote, design: .rounded, weight: .semibold))
        } narrow: {
            LiveNarrowClock(state: state, isStale: context.isStale)
        }
        .foregroundStyle(accent)
    } minimal: {
        Group {
            if counting { TimerRing(interval: state.startedAt...state.endsAt, accent: accent) }
            else { AppMark() }
        }
        .frame(width: 20, height: 20)
    }
    .keylineTint(accent)
}

private extension Array {
    subscript(safe index: Int) -> Element? { indices.contains(index) ? self[index] : nil }
}

// MARK: - Colours

/// The card is always dark. The accent comes from the app theme (its dark-scheme primary) when known.
enum TimerPalette {
    static let background = Color(red: 0x14 / 255, green: 0x13 / 255, blue: 0x17 / 255)
    /// Trainable's default blue, lifted for a dark surface.
    private static let fallback: Int64 = 0xFF8EA4F5

    static func accent(_ argb: Int64) -> Color {
        let (r, g, b) = shown(argb)
        return Color(red: r, green: g, blue: b)
    }

    /// White on the colours the app writes in white on, ink on the paler ones (the app's own rule).
    static func onAccent(accent argb: Int64) -> Color {
        1.05 / (luminance(shown(argb)) + 0.05) < 2.8 ? Color(red: 0.04, green: 0.04, blue: 0.06) : .white
    }

    /// The theme's colour as it is. Only one too dark to be read on the card is lifted, and no more than it takes.
    private static func shown(_ argb: Int64) -> (Double, Double, Double) {
        let (r, g, b) = components(argb == 0 ? fallback : argb)
        var color = (r, g, b)
        var lift = 0.0
        while (luminance(color) + 0.05) / (backgroundLuminance + 0.05) < 3, lift < 1 {
            lift += 0.04
            color = (r + (1 - r) * lift, g + (1 - g) * lift, b + (1 - b) * lift)
        }
        return color
    }

    private static let backgroundLuminance = luminance((0x14 / 255, 0x13 / 255, 0x17 / 255))

    private static func components(_ argb: Int64) -> (Double, Double, Double) {
        (Double((argb >> 16) & 0xFF) / 255, Double((argb >> 8) & 0xFF) / 255, Double(argb & 0xFF) / 255)
    }

    private static func luminance(_ color: (Double, Double, Double)) -> Double {
        func linear(_ c: Double) -> Double { c <= 0.04045 ? c / 12.92 : pow((c + 0.055) / 1.055, 2.4) }
        return 0.2126 * linear(color.0) + 0.7152 * linear(color.1) + 0.0722 * linear(color.2)
    }
}
