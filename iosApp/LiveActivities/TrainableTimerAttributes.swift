import ActivityKit
import Foundation

/// Included in both targets; the widget extension does not link the Kotlin framework or open the database.
struct TrainableTimerAttributes: ActivityAttributes {
    struct ContentState: Codable, Hashable {
        var instanceID: String
        var title: String
        var detail: String
        var startedAt: Date
        var endsAt: Date
        var sessionID: Int
        var sessionStartedAtMillis: Int64
        var addSeconds: Int
        var subtractSeconds: Int
        var showAdd: Bool
        var showSubtract: Bool
        var showSkip: Bool
        var skipLabel: String
        var finishedText: String
        var exercise: String = ""
        var setLine: String = ""
        var accentARGB: Int64 = 0
        /** EMOM only: the minute on the clock (nil while paused), pause flag and buttons. */
        var roundStartsAt: Date? = nil
        var roundEndsAt: Date? = nil
        var paused: Bool = false
        var actionKeys: [String] = []
        var actionLabels: [String] = []
        /** Rest only, once it is over: "rest.more" / "rest.next" buttons, or the hint to open the app. */
        var finishedActionKeys: [String] = []
        var finishedActionLabels: [String] = []
        var openAppText: String = ""
        var needsApp: Bool = false
        /** Rest only: the set "Set done" would log, as this card shows it. */
        var nextSetToken: String = ""
        /** Live card only (kind "workout.live"): what it shows and its words, already in the app language. */
        var liveMode: String = ""
        var workoutName: String = ""
        var liveValue: String = ""
        var liveTitle: String = ""
        var liveDetail: String = ""
        var liveSide: String = ""
        /** One value per set: 0 to come, 1 the one to do, 2 done. */
        var segments: [Int] = []
        var workoutStartedAt: Date? = nil
        var liveUntil: Date? = nil
        /** The timer card the live card shows, so its buttons reach that timer. */
        var timerKind: String = ""
        var timerInstanceID: String = ""
        var compactText: String = ""
        /** Rest only: the workout said the rest is over, so the card shows it whatever the clock says. */
        var finished: Bool = false
        /** Live card on a timer: what it shows once that timer is gone and the app is not there to say it. */
        var setValue: String = ""
        var setTitle: String = ""
        var setDetail: String = ""
        var setCompact: String = ""
        /** Live card only: the small word of what is on, the one of a finished countdown with its big word, the set's. */
        var liveLabel: String = ""
        var liveDoneLabel: String = ""
        var liveGo: String = ""
        var setLabel: String = ""
        /** Live card only, on the last set of an exercise: what comes after it (or the end of the workout). */
        var liveNext: String = ""
        var liveNextEnd: Bool = false

        enum CodingKeys: String, CodingKey {
            case instanceID, title, detail, startedAt, endsAt, sessionID, sessionStartedAtMillis
            case addSeconds, subtractSeconds, showAdd, showSubtract, showSkip, skipLabel, finishedText
            case exercise, setLine, accentARGB
            case roundStartsAt, roundEndsAt, paused, actionKeys, actionLabels
            case finishedActionKeys, finishedActionLabels, openAppText, needsApp, nextSetToken
            case liveMode, workoutName, liveValue, liveTitle, liveDetail, liveSide, segments, workoutStartedAt, liveUntil
            case timerKind, timerInstanceID, compactText
            case finished, setValue, setTitle, setDetail, setCompact
            case liveLabel, liveDoneLabel, liveGo, setLabel, liveNext, liveNextEnd
        }
    }
    var kind: String
}

// Older display-only activities can still be dismissed after an app update; their controls stay hidden.
extension TrainableTimerAttributes.ContentState {
    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        instanceID = try c.decode(String.self, forKey: .instanceID)
        title = try c.decode(String.self, forKey: .title)
        detail = try c.decode(String.self, forKey: .detail)
        startedAt = try c.decode(Date.self, forKey: .startedAt)
        endsAt = try c.decode(Date.self, forKey: .endsAt)
        sessionID = try c.decodeIfPresent(Int.self, forKey: .sessionID) ?? -1
        sessionStartedAtMillis = try c.decodeIfPresent(Int64.self, forKey: .sessionStartedAtMillis) ?? 0
        addSeconds = try c.decodeIfPresent(Int.self, forKey: .addSeconds) ?? 30
        subtractSeconds = try c.decodeIfPresent(Int.self, forKey: .subtractSeconds) ?? 10
        showAdd = try c.decodeIfPresent(Bool.self, forKey: .showAdd) ?? false
        showSubtract = try c.decodeIfPresent(Bool.self, forKey: .showSubtract) ?? false
        showSkip = try c.decodeIfPresent(Bool.self, forKey: .showSkip) ?? false
        skipLabel = try c.decodeIfPresent(String.self, forKey: .skipLabel) ?? ""
        finishedText = try c.decodeIfPresent(String.self, forKey: .finishedText) ?? ""
        exercise = try c.decodeIfPresent(String.self, forKey: .exercise) ?? ""
        setLine = try c.decodeIfPresent(String.self, forKey: .setLine) ?? ""
        accentARGB = try c.decodeIfPresent(Int64.self, forKey: .accentARGB) ?? 0
        roundStartsAt = try c.decodeIfPresent(Date.self, forKey: .roundStartsAt)
        roundEndsAt = try c.decodeIfPresent(Date.self, forKey: .roundEndsAt)
        paused = try c.decodeIfPresent(Bool.self, forKey: .paused) ?? false
        actionKeys = try c.decodeIfPresent([String].self, forKey: .actionKeys) ?? []
        actionLabels = try c.decodeIfPresent([String].self, forKey: .actionLabels) ?? []
        finishedActionKeys = try c.decodeIfPresent([String].self, forKey: .finishedActionKeys) ?? []
        finishedActionLabels = try c.decodeIfPresent([String].self, forKey: .finishedActionLabels) ?? []
        openAppText = try c.decodeIfPresent(String.self, forKey: .openAppText) ?? ""
        needsApp = try c.decodeIfPresent(Bool.self, forKey: .needsApp) ?? false
        nextSetToken = try c.decodeIfPresent(String.self, forKey: .nextSetToken) ?? ""
        liveMode = try c.decodeIfPresent(String.self, forKey: .liveMode) ?? ""
        workoutName = try c.decodeIfPresent(String.self, forKey: .workoutName) ?? ""
        liveValue = try c.decodeIfPresent(String.self, forKey: .liveValue) ?? ""
        liveTitle = try c.decodeIfPresent(String.self, forKey: .liveTitle) ?? ""
        liveDetail = try c.decodeIfPresent(String.self, forKey: .liveDetail) ?? ""
        liveSide = try c.decodeIfPresent(String.self, forKey: .liveSide) ?? ""
        segments = try c.decodeIfPresent([Int].self, forKey: .segments) ?? []
        workoutStartedAt = try c.decodeIfPresent(Date.self, forKey: .workoutStartedAt)
        liveUntil = try c.decodeIfPresent(Date.self, forKey: .liveUntil)
        timerKind = try c.decodeIfPresent(String.self, forKey: .timerKind) ?? ""
        timerInstanceID = try c.decodeIfPresent(String.self, forKey: .timerInstanceID) ?? ""
        compactText = try c.decodeIfPresent(String.self, forKey: .compactText) ?? ""
        finished = try c.decodeIfPresent(Bool.self, forKey: .finished) ?? false
        setValue = try c.decodeIfPresent(String.self, forKey: .setValue) ?? ""
        setTitle = try c.decodeIfPresent(String.self, forKey: .setTitle) ?? ""
        setDetail = try c.decodeIfPresent(String.self, forKey: .setDetail) ?? ""
        setCompact = try c.decodeIfPresent(String.self, forKey: .setCompact) ?? ""
        liveLabel = try c.decodeIfPresent(String.self, forKey: .liveLabel) ?? ""
        liveDoneLabel = try c.decodeIfPresent(String.self, forKey: .liveDoneLabel) ?? ""
        liveGo = try c.decodeIfPresent(String.self, forKey: .liveGo) ?? ""
        setLabel = try c.decodeIfPresent(String.self, forKey: .setLabel) ?? ""
        liveNext = try c.decodeIfPresent(String.self, forKey: .liveNext) ?? ""
        liveNextEnd = try c.decodeIfPresent(Bool.self, forKey: .liveNextEnd) ?? false
    }
}
