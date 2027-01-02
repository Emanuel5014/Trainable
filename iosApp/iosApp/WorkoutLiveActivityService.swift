import ActivityKit
import Foundation
import Shared
import UIKit
import UserNotifications

/// ActivityKit is Swift-only. This is the narrow adapter installed before the Kotlin UI starts.
final class WorkoutLiveActivityService: NSObject, IosWorkoutLiveActivities {
    override init() {
        super.init()
        DispatchQueue.main.async { TimerLiveActivityCoordinator.shared.refresh() }
    }

    func isAvailable() -> Bool { ActivityAuthorizationInfo().areActivitiesEnabled }

    func update(timer: IosLiveTimer) {
        let endsAt = Date(timeIntervalSince1970: Double(timer.endsAtMillis) / 1000)
        let state = TrainableTimerAttributes.ContentState(
            instanceID: timer.instanceId,
            title: String(timer.title.prefix(160)),
            detail: String(timer.detail.prefix(300)),
            startedAt: endsAt.addingTimeInterval(-Double(max(timer.totalSeconds, 1))),
            endsAt: endsAt, sessionID: Int(timer.sessionId), sessionStartedAtMillis: timer.sessionStartedAtMillis,
            addSeconds: Int(timer.addSeconds), subtractSeconds: Int(timer.subtractSeconds),
            showAdd: timer.showAdd, showSubtract: timer.showSubtract, showSkip: timer.showSkip,
            skipLabel: String(timer.skipLabel.prefix(50)), finishedText: String(timer.finishedText.prefix(160)),
            exercise: String(timer.exercise.prefix(120)), setLine: String(timer.setLine.prefix(200)),
            accentARGB: timer.accentArgb,
            roundStartsAt: timer.roundStartsAtMillis > 0 ? Date(timeIntervalSince1970: Double(timer.roundStartsAtMillis) / 1000) : nil,
            roundEndsAt: timer.roundEndsAtMillis > 0 ? Date(timeIntervalSince1970: Double(timer.roundEndsAtMillis) / 1000) : nil,
            paused: timer.paused,
            actionKeys: Array(timer.actionKeys.prefix(4)), actionLabels: Array(timer.actionLabels.prefix(4)).map { String($0.prefix(30)) },
            finishedActionKeys: Array(timer.finishedActionKeys.prefix(2)),
            finishedActionLabels: Array(timer.finishedActionLabels.prefix(2)).map { String($0.prefix(30)) },
            openAppText: String(timer.openAppText.prefix(120)), needsApp: timer.needsApp,
            nextSetToken: String(timer.nextSetToken.prefix(60)),
            liveMode: timer.liveMode, workoutName: String(timer.workoutName.prefix(80)),
            liveValue: String(timer.liveValue.prefix(80)), liveTitle: String(timer.liveTitle.prefix(160)),
            liveDetail: String(timer.liveDetail.prefix(200)), liveSide: String(timer.liveSide.prefix(60)),
            segments: Array(timer.segments.prefix(60)).map { Int(truncating: $0) },
            workoutStartedAt: timer.workoutStartedAtMillis > 0 ? Date(timeIntervalSince1970: Double(timer.workoutStartedAtMillis) / 1000) : nil,
            liveUntil: timer.liveUntilMillis > 0 ? Date(timeIntervalSince1970: Double(timer.liveUntilMillis) / 1000) : nil,
            timerKind: timer.timerKind, timerInstanceID: timer.timerInstanceId, compactText: String(timer.compactText.prefix(12)),
            finished: timer.finished, setValue: String(timer.setValue.prefix(80)), setTitle: String(timer.setTitle.prefix(160)),
            setDetail: String(timer.setDetail.prefix(200)), setCompact: String(timer.setCompact.prefix(12)),
            liveLabel: String(timer.liveLabel.prefix(40)), liveDoneLabel: String(timer.liveDoneLabel.prefix(40)),
            liveGo: String(timer.liveGo.prefix(16)), setLabel: String(timer.setLabel.prefix(40)),
            liveNext: String(timer.liveNext.prefix(80)), liveNextEnd: timer.liveNextEnd)
        let kind = timer.kind
        DispatchQueue.main.async { TimerLiveActivityCoordinator.shared.set(kind: kind, state: state) }
    }

    func cancel(kind: String) {
        DispatchQueue.main.async { TimerLiveActivityCoordinator.shared.cancel(kind: kind) }
    }

    func cancelAll() {
        DispatchQueue.main.async { TimerLiveActivityCoordinator.shared.cancelAll() }
    }

    func cancelSession(sessionId: Int32) {
        let session = Int(sessionId)
        DispatchQueue.main.async { TimerLiveActivityCoordinator.shared.cancel(session: session) }
    }
}

/// Serializes ActivityKit mutations and coalesces cancel/start pairs into the latest desired countdown.
/// No background execution is assumed: SwiftUI owns the ticking text; local notifications own the alert.
@MainActor
final class TimerLiveActivityCoordinator {
    static let shared = TimerLiveActivityCoordinator()
    typealias TimerActivity = Activity<TrainableTimerAttributes>
    typealias State = TrainableTimerAttributes.ContentState
    private let kinds: Set<String> = ["workout.rest", "workout.warmup", "workout.emom", "workout.live"]
    private let liveKind = "workout.live"
    private var desired: [String: State] = [:]
    private var knownInstances: [String: String] = [:]
    private var dismissedInstances: [String: String] = [:]
    /** The timer the live card showed when it was swiped away: it comes back with the next one. */
    private var dismissedLiveTimer = ""
    private var revision = 0
    private var synchronization: Task<Void, Never>?
    private var expirations: [String: Task<Void, Never>] = [:]
    /// Redraws a card that stays after its countdown (a finished rest, the live card) the moment the time is up.
    private var deadlines: [String: Task<Void, Never>] = [:]
    /** When each card was last drawn, to know one still shows a countdown that has since run out. */
    private var drawnAt: [String: Date] = [:]
    private var observers: [NSObjectProtocol] = []
    /// A finished rest card with buttons stays at zero this long at most, then it ends.
    private let restFinishedKeepSeconds: TimeInterval = 1800

    private init() {
        // Existing activities survive process recreation. Restore only their display state, never workout data.
        for activity in TimerActivity.activities where kinds.contains(activity.attributes.kind) {
            let kind = activity.attributes.kind
            let state = activity.content.state
            if isRunning(activity), expiry(state) > Date() {
                desired[kind] = state
                knownInstances[kind] = state.instanceID
            }
        }
        for name in [UIApplication.didBecomeActiveNotification, UIApplication.significantTimeChangeNotification] {
            observers.append(NotificationCenter.default.addObserver(forName: name, object: nil, queue: .main) { [weak self] _ in
                Task { @MainActor in self?.refresh() }
            })
        }
    }

    func set(kind: String, state: State) {
        guard kinds.contains(kind), state.startedAt < state.endsAt else { return }
        var state = state
        // No colour: the app has not read its theme yet (it was just started again). The card keeps the one it has
        if state.accentARGB == 0 { state.accentARGB = (desired[kind] ?? desired[liveKind])?.accentARGB ?? 0 }
        // Kotlin folds the timers into the live card while the workout is in memory. After iOS closed the app a
        // button only brings the process back, not the workout: the timer's change then goes into the live card
        // that shows it, instead of being lost or drawn as a second card.
        if kind != liveKind, var card = desired[liveKind], card.timerKind == kind, card.sessionID == state.sessionID {
            card.take(timer: state)
            desired[liveKind] = card
            changed()
            return
        }
        // Respect a user's dismissal until the next logical timer, rather than immediately recreating it.
        if dismissedInstances[kind] == state.instanceID {
            // The live card is one for the whole workout: it comes back with the next timer, as a timer card would
            guard kind == liveKind, !state.timerInstanceID.isEmpty, state.timerInstanceID != dismissedLiveTimer else { return }
            dismissedInstances.removeValue(forKey: kind)
        }
        desired[kind] = state
        changed()
    }

    func cancel(kind: String) {
        // As in set(): the timer of a live card whose workout is not in memory ends inside that card
        if kind != liveKind, var card = desired[liveKind], card.timerKind == kind {
            card.dropTimer()
            desired[liveKind] = card
        }
        desired.removeValue(forKey: kind)
        dismissedInstances.removeValue(forKey: kind)
        changed()
    }

    func cancelAll() {
        desired.removeAll()
        dismissedInstances.removeAll()
        changed()
    }

    /// The workout was deleted: end its cards, also those restored after a relaunch, and the alerts still pending
    /// for them. Cards of another workout stay.
    func cancel(session: Int) {
        var ended = Set(desired.filter { $0.value.sessionID == session }.keys)
        for activity in TimerActivity.activities where kinds.contains(activity.attributes.kind)
            && activity.content.state.sessionID == session {
            ended.insert(activity.attributes.kind)
        }
        guard !ended.isEmpty else { return }
        for kind in ended {
            desired.removeValue(forKey: kind)
            dismissedInstances.removeValue(forKey: kind)
        }
        var alerts = ended.filter { $0 != "workout.emom" }
        if ended.contains("workout.emom") { alerts.formUnion((0..<60).map { "workout.emom.\($0)" }) }
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: Array(alerts))
        changed()
    }

    func refresh() { changed() }

    func perform(activityID: String, instanceID: String, action: String) async {
        guard let activity = TimerActivity.activities.first(where: { $0.id == activityID }),
              activity.content.state.instanceID == instanceID, isRunning(activity) else { return }
        let state = activity.content.state
        // A live card's timer buttons act on the timer card it shows, as that card's own buttons would
        let routed = activity.attributes.kind == "workout.live" && !state.timerKind.isEmpty && action != "live.next"
        let request = IosLiveTimer(kind: routed ? state.timerKind : activity.attributes.kind,
            instanceId: routed ? state.timerInstanceID : instanceID, title: state.title,
            detail: state.detail, endsAtMillis: Int64(state.endsAt.timeIntervalSince1970 * 1000),
            totalSeconds: Int32(clamping: Int(state.endsAt.timeIntervalSince(state.startedAt))),
            sessionId: Int32(clamping: state.sessionID), sessionStartedAtMillis: state.sessionStartedAtMillis,
            addSeconds: Int32(clamping: state.addSeconds), subtractSeconds: Int32(clamping: state.subtractSeconds),
            showAdd: state.showAdd, showSubtract: state.showSubtract, showSkip: state.showSkip,
            skipLabel: state.skipLabel, finishedText: state.finishedText,
            exercise: state.exercise, setLine: state.setLine, accentArgb: state.accentARGB,
            roundStartsAtMillis: state.roundStartsAt.map { Int64($0.timeIntervalSince1970 * 1000) } ?? 0,
            roundEndsAtMillis: state.roundEndsAt.map { Int64($0.timeIntervalSince1970 * 1000) } ?? 0,
            paused: state.paused, actionKeys: state.actionKeys, actionLabels: state.actionLabels,
            finishedActionKeys: state.finishedActionKeys, finishedActionLabels: state.finishedActionLabels,
            openAppText: state.openAppText, needsApp: state.needsApp, nextSetToken: state.nextSetToken,
            liveMode: "", workoutName: "", liveValue: "", liveTitle: "", liveDetail: "", liveSide: "", segments: [],
            workoutStartedAtMillis: 0, liveUntilMillis: 0, timerKind: "", timerInstanceId: "", compactText: "",
            finished: state.finished, setValue: "", setTitle: "", setDetail: "", setCompact: "",
            liveLabel: "", liveDoneLabel: "", liveGo: "", setLabel: "", liveNext: "", liveNextEnd: false)
        let handled = (try? await IosWorkoutTimerActions.shared.perform(request: request, action: action))?.boolValue ?? false
        // Kotlin forwards ActivityKit mutations through the serial main queue. Drain it before the intent exits.
        await withCheckedContinuation { continuation in
            DispatchQueue.main.async { continuation.resume() }
        }
        // "Set done" found no workout in memory and nothing to redraw the card: say to open the app, as the rest card does
        if !handled, action == "live.next", var card = desired[liveKind], card.instanceID == instanceID, !card.needsApp {
            card.needsApp = true
            card.actionKeys = []
            card.actionLabels = []
            desired[liveKind] = card
        }
        refresh()
        while let pending = synchronization { await pending.value }
    }

    private func changed() {
        revision += 1
        guard synchronization == nil else { return }
        synchronization = Task { [weak self] in
            guard let self else { return }
            while true {
                let currentRevision = revision
                await reconcile()
                if revision == currentRevision { break }
            }
            synchronization = nil
            armExpirations()
        }
    }

    /// When the card is no longer wanted: at its deadline, or later for a finished rest that still offers buttons.
    private func expiry(_ state: State) -> Date {
        // The live card stays for the whole workout, whatever timer it shows
        if let until = state.liveUntil { return until }
        let keepsAfterEnd = !state.finishedActionKeys.isEmpty || state.needsApp
        return keepsAfterEnd ? state.endsAt.addingTimeInterval(restFinishedKeepSeconds) : state.endsAt
    }

    private func isRunning(_ activity: TimerActivity) -> Bool {
        activity.activityState == .active || activity.activityState == .stale
    }

    private func reconcile() async {
        let now = Date()
        desired = desired.filter { expiry($0.value) > now }
        if !ActivityAuthorizationInfo().areActivitiesEnabled { desired.removeAll() }
        let snapshot = desired
        let activities = TimerActivity.activities.filter { kinds.contains($0.attributes.kind) }
        for activity in activities where snapshot[activity.attributes.kind] == nil {
            await activity.end(nil, dismissalPolicy: .immediate)
            knownInstances.removeValue(forKey: activity.attributes.kind)
        }
        for (kind, state) in snapshot {
            let candidates = activities.filter { $0.attributes.kind == kind && isRunning($0) }
            let existing = candidates.first { $0.content.state.instanceID == state.instanceID } ?? candidates.first
            for duplicate in candidates where duplicate.id != existing?.id {
                await duplicate.end(nil, dismissalPolicy: .immediate)
            }
            // An EMOM card turns stale when its minute ends without the app awake; it then shows the run's end.
            let stale = staleDate(kind: kind, state: state)
            let content = ActivityContent(state: state, staleDate: stale,
                relevanceScore: kind == "workout.warmup" ? 50 : 100)
            if let existing {
                // A card drawn before its countdown ran out still shows 0:00 with the countdown's buttons. iOS draws
                // it again by itself only for a suspended app, and late: while the app runs the same state is sent
                // once more, so the card says "finished" at the deadline, on coming back and after a button.
                // (A rest the workout already marked as finished is drawn that way whatever the clock says.)
                let overdue = !state.finished && (stale.map { $0 <= Date() && (drawnAt[kind] ?? .distantPast) < $0 } ?? false)
                if overdue || existing.content.state != state {
                    await existing.update(content)
                    drawnAt[kind] = Date()
                }
                knownInstances[kind] = state.instanceID
            } else if knownInstances[kind] == state.instanceID {
                // The OS/user removed the activity while we were suspended.
                dismissedInstances[kind] = state.instanceID
                if kind == liveKind { dismissedLiveTimer = state.timerInstanceID }
                desired.removeValue(forKey: kind)
                knownInstances.removeValue(forKey: kind)
            } else if UIApplication.shared.applicationState != .background {
                // Also while the app is only inactive (a system alert, the phone being locked right after a tap):
                // waiting for "active" left that rest without its card
                do {
                    _ = try TimerActivity.request(attributes: TrainableTimerAttributes(kind: kind),
                        content: content, pushType: nil)
                    knownInstances[kind] = state.instanceID
                    drawnAt[kind] = Date()
                } catch {
                    // Notification delivery remains available; no new alert, prompt, or workout behavior.
                    NSLog("Trainable: unable to start timer Live Activity")
                }
            }
        }
    }

    /// When the card no longer shows the truth by itself: at the end of its countdown. A live card in a set has none.
    private func staleDate(kind: String, state: State) -> Date? {
        guard kind == "workout.live" else { return state.roundEndsAt ?? state.endsAt }
        switch state.liveMode {
        case "rest", "warmup", "clock": return state.endsAt
        case "emom": return state.roundEndsAt ?? state.endsAt
        default: return nil
        }
    }

    private func armExpirations() {
        expirations.values.forEach { $0.cancel() }
        expirations.removeAll()
        deadlines.values.forEach { $0.cancel() }
        deadlines.removeAll()
        for (kind, state) in desired {
            if !state.finished, let stale = staleDate(kind: kind, state: state), stale > Date(), expiry(state) > stale {
                let wait = min(stale.timeIntervalSinceNow, 86_400) + 0.2
                deadlines[kind] = Task { [weak self] in
                    do { try await Task.sleep(nanoseconds: UInt64(wait * 1_000_000_000)) }
                    catch { return }
                    guard let self, desired[kind] == state else { return }
                    // Runs at the deadline only while the app runs; a suspended app gets here on coming back
                    refresh()
                }
            }
            let delay = max(0, expiry(state).timeIntervalSinceNow)
            expirations[kind] = Task { [weak self] in
                do { try await Task.sleep(nanoseconds: UInt64(min(delay, 86_400) * 1_000_000_000)) }
                catch { return }
                guard let self, desired[kind] == state else { return }
                // Executes at expiry while runnable, otherwise on resume. This is NOT a background alarm.
                refresh()
            }
        }
    }
}

private extension TrainableTimerAttributes.ContentState {
    /// The live card keeps its workout part and takes the timer's clock, words and buttons.
    mutating func take(timer: Self) {
        title = timer.title; detail = timer.detail
        startedAt = timer.startedAt; endsAt = timer.endsAt
        addSeconds = timer.addSeconds; subtractSeconds = timer.subtractSeconds
        showAdd = timer.showAdd; showSubtract = timer.showSubtract; showSkip = timer.showSkip
        skipLabel = timer.skipLabel; finishedText = timer.finishedText
        exercise = timer.exercise; setLine = timer.setLine
        roundStartsAt = timer.roundStartsAt; roundEndsAt = timer.roundEndsAt; paused = timer.paused
        actionKeys = timer.actionKeys; actionLabels = timer.actionLabels
        finishedActionKeys = timer.finishedActionKeys; finishedActionLabels = timer.finishedActionLabels
        openAppText = timer.openAppText; needsApp = timer.needsApp
        nextSetToken = timer.nextSetToken; finished = timer.finished
        if timer.accentARGB != 0 { accentARGB = timer.accentARGB }
        timerInstanceID = timer.instanceID
    }

    /// The live card's timer is gone: back to the set it was waiting for, with no button (no workout to press it on).
    mutating func dropTimer() {
        if setTitle.isEmpty && setValue.isEmpty {
            // A card drawn by an older version carries no set part: its small line is the set's value
            liveValue = liveDetail; liveDetail = ""
        } else {
            liveValue = setValue; liveTitle = setTitle; liveDetail = setDetail
        }
        compactText = setCompact
        if !setLabel.isEmpty { liveLabel = setLabel }
        liveMode = "set"
        title = workoutName
        timerKind = ""; timerInstanceID = ""
        if let start = workoutStartedAt, let until = liveUntil, start < until { startedAt = start; endsAt = until }
        showAdd = false; showSubtract = false; showSkip = false
        actionKeys = []; actionLabels = []; finishedActionKeys = []; finishedActionLabels = []
        needsApp = false; nextSetToken = ""; finished = false
        roundStartsAt = nil; roundEndsAt = nil; paused = false
    }
}
