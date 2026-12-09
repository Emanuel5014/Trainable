import HealthKit
import os
import Shared
import UIKit

/// Keeps the app running during a workout ("On-time notification with the phone locked").
///
/// iOS runs no code of a suspended app, and it redraws a Live Activity whose countdown ran out only late (a minute
/// or two is common). With a HealthKit workout session (iPhone, iOS 26+) the app stays awake while the lifter
/// trains: the workout itself says "rest finished" at that moment, and the card's buttons always find it in memory.
/// Nothing is saved to Health: the session has no builder.
final class WorkoutKeepAwakeService: NSObject, IosWorkoutKeepAwake {
    private let log = Logger(subsystem: "com.emanuel5014.trainable", category: "KeepAwake")
    private var idle: DispatchSourceTimer?
    private var holder: AnyObject?
    /// Asked for since this process started: a session found at launch is kept only then.
    private var wanted = false
    /// With no countdown and no change of the card for this long the workout is taken as left: the session ends.
    private let idleSeconds: TimeInterval = 15 * 60
    /// A paused or mistaken deadline never holds the session for hours.
    private let longestCountdown: TimeInterval = 2 * 60 * 60

    override init() {
        super.init()
        // Closing the app from the app switcher: the session would outlive the process, so end it now
        NotificationCenter.default.addObserver(forName: UIApplication.willTerminateNotification, object: nil,
                                               queue: .main) { [weak self] _ in self?.end() }
        // A session left by a previous process (closed or crashed app) still shows as a running workout:
        // keep it only if the workout asked for it meanwhile, otherwise end it
        if #available(iOS 26.0, *), HKHealthStore.isHealthDataAvailable() {
            let session = WorkoutSessionHolder(log: log)
            holder = session
            session.recover { [weak self] in self?.wanted == true }
        }
    }

    func isSupported() -> Bool {
        guard #available(iOS 26.0, *) else { return false }
        return HKHealthStore.isHealthDataAvailable()
    }

    func prepare() {
        onMain { [self] in
            guard #available(iOS 26.0, *), isSupported() else { return }
            let session = (holder as? WorkoutSessionHolder) ?? WorkoutSessionHolder(log: log)
            holder = session
            session.ask()
        }
    }

    func keepAwake(untilMillis: Int64) {
        onMain { [self] in
            guard #available(iOS 26.0, *), isSupported() else { return }
            wanted = true
            let session = (holder as? WorkoutSessionHolder) ?? WorkoutSessionHolder(log: log)
            holder = session
            session.start()
            let countdown = Double(untilMillis) / 1000 - Date().timeIntervalSince1970
            armIdle(after: min(max(0, countdown), longestCountdown) + idleSeconds)
        }
    }

    func end() {
        onMain { [self] in
            wanted = false
            idle?.cancel(); idle = nil
            if #available(iOS 26.0, *) { (holder as? WorkoutSessionHolder)?.stop() }
        }
    }

    /// The workout publishes its card from more than one thread, and two requests at once put the Health sheet
    /// up twice: everything here runs on the main thread, at once when already there (the app closing).
    private func onMain(_ work: @escaping () -> Void) {
        if Thread.isMainThread { work() } else { DispatchQueue.main.async(execute: work) }
    }

    private func armIdle(after seconds: TimeInterval) {
        idle?.cancel()
        let timer = DispatchSource.makeTimerSource(queue: .main)
        timer.schedule(deadline: .now() + seconds)
        timer.setEventHandler { [weak self] in
            self?.log.notice("nothing from the workout for a while, ending the session")
            self?.end()
        }
        idle = timer
        timer.resume()
    }
}

@available(iOS 26.0, *)
private final class WorkoutSessionHolder: NSObject, HKWorkoutSessionDelegate {
    private let store = HKHealthStore()
    private let log: Logger
    private var session: HKWorkoutSession?
    private var asking = false
    /// [start] came while [recover] was still pending: start once it is done.
    private var wantsStart = false
    /// Cleared by [stop], so a permission answered after the workout ended starts nothing.
    private var wanted = false

    init(log: Logger) { self.log = log }

    func recover(keep: @escaping () -> Bool) {
        guard session == nil, !asking else { return }
        asking = true
        store.recoverActiveWorkoutSession { [weak self] recovered, error in
            DispatchQueue.main.async {
                guard let self else { return }
                self.asking = false
                if let recovered {
                    if keep() || self.wantsStart {
                        recovered.delegate = self
                        self.session = recovered
                        self.log.notice("workout session recovered and kept")
                    } else {
                        recovered.end()
                        self.log.notice("workout session left by a previous run, ended")
                    }
                } else if let error {
                    self.log.notice("no workout session to recover: \(error.localizedDescription)")
                }
                if self.wantsStart { self.wantsStart = false; self.start() }
            }
        }
    }

    /// The permission alone, the first time a workout opens: the sheet then never covers a rest that just started.
    func ask() {
        guard !asking, store.authorizationStatus(for: HKObjectType.workoutType()) == .notDetermined else { return }
        asking = true
        store.requestAuthorization(toShare: [HKObjectType.workoutType()], read: []) { [weak self] _, _ in
            DispatchQueue.main.async {
                guard let self else { return }
                self.asking = false
                if self.wantsStart { self.wantsStart = false; self.start() }
            }
        }
    }

    func start() {
        wanted = true
        guard session == nil else { return }
        guard !asking else { wantsStart = true; return }
        // A "no" in Health is respected: nothing is asked or started again
        guard store.authorizationStatus(for: HKObjectType.workoutType()) != .sharingDenied else { return }
        asking = true
        // Asks only the first time; afterwards it answers at once
        store.requestAuthorization(toShare: [HKObjectType.workoutType()], read: []) { [weak self] done, error in
            DispatchQueue.main.async {
                guard let self else { return }
                self.asking = false
                self.wantsStart = false
                guard done, self.store.authorizationStatus(for: HKObjectType.workoutType()) == .sharingAuthorized else {
                    self.log.notice("Health permission not given: \(String(describing: error))")
                    return
                }
                if self.wanted { self.begin() }
            }
        }
    }

    private func begin() {
        guard session == nil else { return }
        let configuration = HKWorkoutConfiguration()
        configuration.activityType = .traditionalStrengthTraining
        configuration.locationType = .indoor
        do {
            let session = try HKWorkoutSession(healthStore: store, configuration: configuration)
            session.delegate = self
            self.session = session
            session.startActivity(with: Date())
            log.notice("workout session started")
        } catch {
            log.error("workout session failed: \(error.localizedDescription)")
        }
    }

    func stop() {
        wantsStart = false
        wanted = false
        guard let session else { return }
        session.end()
        self.session = nil
        log.notice("workout session ended")
    }

    func workoutSession(_ workoutSession: HKWorkoutSession, didChangeTo toState: HKWorkoutSessionState,
                        from fromState: HKWorkoutSessionState, date: Date) {
        log.notice("workout session \(fromState.rawValue) -> \(toState.rawValue)")
        if toState == .ended || toState == .stopped {
            DispatchQueue.main.async { if self.session === workoutSession { self.session = nil } }
        }
    }

    func workoutSession(_ workoutSession: HKWorkoutSession, didFailWithError error: any Error) {
        log.error("workout session error: \(error.localizedDescription)")
        DispatchQueue.main.async { if self.session === workoutSession { self.session = nil } }
    }
}
