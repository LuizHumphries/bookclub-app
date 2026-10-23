import Foundation

#if DEBUG
/// Maestro launch hook: `launchApp.arguments.bookclubDeviceTimeZone` replaces the process
/// time zone so regression flows can reproduce device zones the simulator cannot select,
/// such as offset-only "GMT+05:30". Debug builds only; release builds never read it.
enum FixtureDeviceTimeZone {
    static let launchArgument = "bookclubDeviceTimeZone"

    static func applyLaunchOverride(defaults: UserDefaults = .standard) {
        guard let identifier = defaults.string(forKey: launchArgument), !identifier.isEmpty else { return }
        setenv("TZ", identifier, 1)
        tzset()
        NSTimeZone.resetSystemTimeZone()
    }
}
#endif
