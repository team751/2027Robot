# WPILib 2027 upgrade (beta 1, Systemcore only)

**Status (2026-12-24):** moved from alpha 8 to **beta 1** (`2027.1-1.0-beta`); see "Beta 1" below.
The WPILib side is done, and Phoenix 6 and AdvantageKit are on their beta 1 builds. **Gradle can't
configure the project until PathPlanner publishes a beta 1 vendordep**, because beta 1's GradleRIO
rejects the alpha one. Of the Phoenix 6 and AdvantageKit API breaks under "Beta 1 vendor API
breaks" below, only `TunerConstants` is left: it needs the real robot to regenerate.

Alpha 8 history: the import was done. On 2026-12-04 `./gradlew build` passed on Java 25. Since then the
2026 game code was deleted and the Limelight vision code was replaced with PhotonVision code, which
**doesn't compile yet** ("Still to do" item 8 lists what's left). Nothing has run on a Systemcore or
in sim yet. Everything else still open needs a running robot or a team decision; search
`TODO(2027)` in `src` for the marked spots.

Decisions made with the team: target **alpha 8** (originally alpha 7; moved to alpha 8 on
2026-11-27, see "Why alpha 8" below; later alphas or Beta 1 are a separate step; moved to beta 1 on 2026-12-22),
**Systemcore only** (no roboRIO), keep **PathPlanner** (it has a 2027 branch), use **Selectable**
for the auto chooser, keep the dashboard tiles **and** AdvantageKit logging, upgrade only (no
Commands v3 or other new features), and port the alliance-flip logic exactly as it is.

## Beta 1 (2026-12-22)

Done with the beta 1 VS Code importer's own data (`vscode-wpilib-2027.1.1-beta-1.vsix`): its Gradle
templates and its `java_replacements.json`, which also holds the alpha → beta renames.

- **Gradle:** GradleRIO `2027.1-1.0-beta`. The deploy target type is now spelled `Systemcore`
  (was `SystemCore`). `settings.gradle` is the beta template (WPILib year folder `2027`).
  `.wpilib/wpilib_preferences.json` uses `projectVersion: "2027.1-1"` instead of `projectYear`.
  The Gradle wrapper (9.4.1), `gradlew` and `.vscode/settings.json` already matched the template.
  The custom `build.gradle` additions (Spotless, the AdvantageKit annotation processor,
  `replayWatch`, dyn4j) are kept.
- **Robot mode hooks:** `disabledInit` → `disabledStart`, `autonomousInit` → `autonomousStart`,
  `autonomousExit` → `autonomousEnd`, `teleopInit` → `teleopStart`, `simulationInit` →
  `simulationStart`.
- **maple-sim copy:** `RoboRioSim` → `SystemcoreSim` (`SimulatedBattery`), and
  `org.wpilib.math.util.Units` → `org.wpilib.math.util.UnitConversions` (only used in a Javadoc
  link in `SwerveModuleSimulationConfig`).
- **Importer rules skipped on purpose:** `\bEncoder\b` → `QuadratureEncoder` only matched Javadoc
  prose in `SwerveModuleSimulation` ("Drive Encoder"). The `SmartDashboard` rules only matched the
  commented-out code in `TunableParameter` and would have added unused imports (item 9 covers it).
- **Vendordeps:** vendordeps now declare `wpilibVersion: "2027.1-1"` instead of `wpilibYear`.
  - `CommandsV2.json` is WPILib's beta 1 copy.
  - **Phoenix 6 `27.0.0-beta-1`** (`Phoenix6-frc2027.1-1-beta-1.json`) and **AdvantageKit
    `27.0.0-beta-1`** (kept as `AdvantageKit.json`) came from `vendor-json-repo/2027.1-1` on
    2026-12-24. Phoenix 6 is now version 27, so device firmware probably has to move from 26.70.x
    too; check CTRE's release notes before flashing.
  - AdvantageKit renamed its annotation processor from `akit-autolog` to `akit-processor`, so
    `build.gradle` now uses that (the version is still read from `AdvantageKit.json`).
  - **PathPlannerLib is still `2027.0.0-alpha-4.1`**: as of 2026-12-24 its update URL still serves
    the alpha and there is no 2027 release. GradleRIO fails with "Vendor Dependency PathplannerLib
    still uses legacy 'wpilibYear'" and warns that editing the JSON breaks at runtime, so wait for
    its beta 1 build.
- **Checked:** in a scratch copy with only the PathPlanner vendordep removed, GradleRIO accepted
  the beta 1 Phoenix 6 and AdvantageKit vendordeps. There were no WPILib errors and the maple-sim
  copy compiled. The remaining errors were PathPlanner classes, the deleted Limelight classes in
  `Odometry`, and the vendor API breaks below.

### Beta 1 vendor API breaks

Found by compiling against the beta 1 jars (in a scratch copy without the PathPlanner vendordep).
Many more errors in `SwerveSubsystem` (`getState`, `setControl`, `resetPose`, ...) are knock-on
errors from `TunerSwerveDrivetrain` no longer compiling, and should go away once it does.

- **`TunerConstants` (Phoenix 6):** `SwerveDrivetrain` now takes a 4th type parameter, `PigeonT`
  (after drive motor, steer motor and encoder). `DriveMotorArrangement.TalonFX_Integrated` is now
  `TalonFX_Integrated_KrakenX60`, and `SwerveDrivetrainConstants.withPigeon2Id` is now
  `withPigeonId` (there's also a new `withPigeonType`). This file is generated, so **regenerate it
  with the 2027 beta Tuner X** instead of editing it by hand. **Not done:** the generator needs the
  real drivebase and a Systemcore, so it waits for the robot (marked `TODO(2027)` in the file). The
  pre-regeneration file is backed up as `OldTunerConstants.java` (the earlier backup is now
  `SuperOldTunerConstants.java`); both are fully commented out. After regenerating, re-apply the
  team's hand edits from the backup: `kCANBus = Robot.drivebus`, the module CAN IDs from
  `IDConstants`, the calibrated Pigeon 2 mount pose, and the tuned gains and limits.
- **`SwerveSubsystem` / `Odometry` (Phoenix 6):** `getPigeon2()` no longer resolves (it probably
  follows the generic Pigeon rename; check once `TunerConstants` compiles).
  **Fixed:** `SysIdSwerveSteerGains.withVolts` is now `withVoltage`.
- **Fixed, `MapleSimSwerveDrivetrain` (Phoenix 6):** `Pigeon2SimState.setAngularVelocityZ` is now
  `setAngularVelocityZProj` (also in `docs/simulation.md`).
- **Fixed, `RobotContainer` (AdvantageKit):** `LoggedNetworkChooser` and the other
  `LoggedNetwork*` / `LoggedDashboardChooser` classes were removed. Following AdvantageKit's
  Tunables docs, the `Selectable<Command>` from `AutoBuilder.buildAutoChooser()` is now published
  with `Tunables.publish("Auto Chooser", autoChooser)` and read with `getSelected()`. AdvantageKit
  logs and replays every published Tunable on its own (under `TunableInputs/...`). The chooser's
  NetworkTables key is now **`/Tunables/Auto Chooser`**, so the Elastic tile has to be re-pointed
  (item 2 below).
- Other AdvantageKit 2027 changes that don't break our code but matter: `WPILOGWriter` saves
  compressed `.wpilogxz` files by default (`.withNoCompression()` turns that off), power
  distribution logging is opt-in, and built-in log keys moved (`SystemStats/...`,
  `DriverStation/...`; see its migration guide).

## Why alpha 8

WPILib's alpha 8 release notes (2026-10-30) describe it as quality-of-life fixes on top of alpha 7,
"largely compatible with Alpha 7 vendordeps". The main exception is the **C++** version of
PathPlanner, which doesn't affect us because we use Java. Every alpha-specific fact in this
document was checked again at the `v2027.0.0-alpha-8` tag and still holds:
- `SmartDashboard` and `SendableChooser` are still gone, and `Field2d` still exists.
- `robotInit()` is still gone, and `utilityInit()` replaces `testInit()`.
- `CANPort`, `MatchState` and `RobotState` exist.
- The `/Telemetry` default prefix is the same.
- `TelemetryRegistry`, `NetworkTablesTelemetryBackend` and `PathUtil` are byte-identical to alpha 7.

Changes in alpha 8 that touch us:
- **Selectable backwards-compatibility shim** (allwpilib#9581): 2026-era dashboards that expect
  `SendableChooser`-style entries, such as Elastic, can show a `Selectable`. WPILib plans to
  **remove it before 2027 kickoff**, so don't depend on it long term.
- **DataLog:** match logs are no longer deleted, a USB stick mounted late gets the log transferred
  automatically, and low free space is reported as an alert. This is WPILib's `DataLogManager`;
  AdvantageKit's `WPILOGWriter` is separate (see "Log location" below).
- **Kraken X60 `DCMotor` factories** use new CTRE test-lab values (allwpilib#9378). The sim
  (`SwerveSubsystem`, `DCMotor.getKrakenX60Foc`) will behave slightly differently. This doesn't
  change any code.
- **WPILib `Talon` and `VictorSP` removed:** not used here, since all motors are CTRE `TalonFX`.

## How the import was done

It followed the VS Code importer's own steps (2027 Gradle templates plus its
`java_replacements.json` package/API rename table) instead of the GUI, then the remaining API
changes were fixed by hand against the alpha 8 and Phoenix 26.70 jars. The main changes:

- **Gradle:** GradleRIO `2027.0.0-alpha-8`, Gradle 9.4.1, Java 25. The importer drops custom
  `build.gradle` edits, so these were re-applied: the akit-autolog annotation processor (version
  read from `vendordeps/AdvantageKit.json`), the `replayWatch` task, and Spotless (8.6.0).
- **Vendordeps:** replaced from `vendor-json-repo/2027_alpha7` (Phoenix 6 26.70.0-alpha-2,
  AdvantageKit 27.0.0-alpha-7, PathPlannerLib 2027.0.0-alpha-4.1). REVLib and PhotonLib were
  removed (unused then). maple-sim has no 2027 build, so the source copy in `org.ironmaple` stands
  alone, with dyn4j from Maven Central. YALL has no 2027 build; it was replaced with
  `LimelightHelpers`, which has since been deleted with the rest of the Limelight code.
- **Packages:** `edu.wpi.first.*` became `org.wpilib.*`.
- **`Robot.java`:** `robotInit()` is gone in 2027, so its body runs at the end of the constructor,
  in the same order as before. `DriverStation` calls use `MatchState`, `RobotState` and
  `DriverStationErrors`.
- **Dashboard:** `util/Dashboard.java` is the one place for dashboard values; it replaces every
  `SmartDashboard.putX` call (in `SwerveSubsystem`, `Odometry` and the maple-sim copy, which calls
  it from the 200Hz sim thread, so its publisher caches are `ConcurrentHashMap`s). It still
  publishes straight to NetworkTables under `SmartDashboard/...`, except `putField`, which uses
  `Telemetry.log` (see "Still to do" item 1).
- **Auto chooser:** `LoggedNetworkChooser` (AdvantageKit 27) over PathPlanner's
  `AutoBuilder.buildAutoChooser()`, which returns a `Selectable<Command>`. (Replaced in beta 1 by
  publishing the `Selectable` through `Tunables`; see "Beta 1 vendor API breaks".)
- **Kinematics renames:** `ChassisSpeeds` → `ChassisVelocities` (fields `vx`/`vy`/`omega`),
  `SwerveModuleState` → `SwerveModuleVelocity`, and the matching `toChassisVelocities`,
  `toSwerveModuleVelocities` and `desaturateWheelVelocities` methods, in WPILib and CTRE swerve.
  `SwerveModuleVelocity.optimize()` now returns its result instead of mutating.
- **`PS5Controller`:** new gamepad enums, `POVDirection`, and rumble through `getHID()`
  (`RumbleType.kBothRumble` is gone).

## Still to do

1. **Dashboard keys** (`Dashboard.java`): swap the remaining NetworkTables bodies for the Telemetry
   API and keep the method signatures, so no caller has to change. The migration guides are the
   "Migration from WPILib 2026" sections of `telemetry/doc/telemetry.md` and
   `tunables/doc/tunables.md` in wpilibsuite/allwpilib.
   **The NT keys change by default.** At alpha 8, `RobotBase` (`org/wpilib/framework/RobotBase.java`
   line 227) registers `TelemetryRegistry.registerBackend("", new NetworkTablesTelemetryBackend(inst,
   "/Telemetry"))`. So `Telemetry.log("Swerve/Pose x", ...)` publishes to `/Telemetry/Swerve/Pose x`,
   not `/SmartDashboard/Swerve/Pose x`, and every Elastic tile goes blank. `putField` already works
   this way, so the field is at `/Telemetry/Field` while everything else is still under
   `/SmartDashboard`. Pick one:
   - **(a) Re-point the Elastic layout** to `/Telemetry/...`. This is the WPILib default, with no extra
     code to maintain.
   - **(b) Keep the old keys.** In the `Robot()` constructor, register
     `TelemetryRegistry.registerBackend("/SmartDashboard", new NetworkTablesTelemetryBackend(NetworkTableInstance.getDefault(), ""))`
     and have `Dashboard` log to `"SmartDashboard/" + key`. The registry picks the backend by longest
     prefix match and passes it the full normalized path. This backend adds no prefix, so the key
     comes out as `/SmartDashboard/<key>`. This was worked out from the source of
     `TelemetryRegistry`, `NetworkTablesTelemetryBackend` and `PathUtil`, which are identical at
     alpha 7 and alpha 8, and has **not been run**.
     Check the real keys in OutlineViewer or AdvantageScope before relying on it.
2. **Auto chooser in Elastic** (`RobotContainer.java`): it's published at `/Tunables/Auto Chooser`
   now, so re-point the Elastic tile there. It shows up through alpha 8's Selectable shim for now
   (not checked on beta 1 yet). The shim is planned to be removed before kickoff, so plan to use a 2027-aware
   dashboard widget. `Selectable` is **not thread-safe**; use it only from the main robot thread.
3. **AdvantageKit**: on `v27.0.0-beta-1` (released 2026-12-24), which supports beta 1 and the
   Systemcore `2027.1.0-beta` image. `RobotContainer` now publishes the auto chooser through
   `Tunables` instead of `LoggedNetworkChooser` (see above).
   It also adds `LoggedOpModeRobot`, but we stay on `LoggedRobot` (no new features in this
   upgrade).
4. **Log location**: `new WPILOGWriter()` with no arguments is kept (no hardcoded path).
   AdvantageKit's 2027 docs say it writes to a **FAT32 USB stick at `/U/logs`** on Systemcore, so
   no stick still means no logs. Not checked on a real Systemcore yet. Alpha 8's automatic USB
   transfer and keeping match logs apply to WPILib's `DataLogManager`; AdvantageKit's beta 1
   instead reports `WPILOGWriter` / USB drive failures as Driver Station alerts.
5. **Swerve on Systemcore**: confirm CTRE Phoenix 6 swerve and `TunerConstants` regeneration on
   Systemcore. CTRE devices take CTRE's own `CANBus` and compiled unchanged; WPILib's new `CANPort`
   enum doesn't apply to them. The swerve CAN IDs in `util/Constants.java` are placeholders (all 0)
   until they're set for the 2027 robot.
6. **Alliance flip**: ported as is, using `MatchState.getAlliance()` in `Robot.java` and
   `SwerveSubsystem.java`. Check the behavior with a real Driver Station.
7. **PS5 mapping** (`PS5Controller.java`): the 2027 Driver Station uses a standard gamepad layout,
   so check every button and axis on the real DS. DS4Windows may no longer be needed.
8. **Vision (PhotonVision)**: the Limelight code was replaced by `PhotonVisionSubsystem`,
   `PhotonVisionSim`, `PhotonVisionConstants` and a rewritten `Odometry`. PhotonLib's beta 1 build,
   `v2027.0.0-beta-1`, came out on 2026-12-30. Compiled against it in a scratch copy on 2026-12-30,
   `PhotonVisionSubsystem` and `PhotonVisionSim` had no errors. Nothing has run in sim or on a
   robot. Still to do:
   - **Vendordeps.** Add `photonlib.json`, plus WPILib's `AprilTag.json` and `CameraServer.json`,
     which PhotonLib requires. The coprocessor image must be the **same PhotonVision version** as
     the vendordep. A mismatch makes photonlib throw (the robot code catches it, so that camera just
     has no vision). The coprocessor ran v2026.3.4 in 2026, so re-image it.
   - **`PhotonVisionConstants`**: `org.wpilib.math.util.Units` is now `UnitConversions`.
   - **`Odometry.getRejectReason()`**: `FieldConstants.FIELD_LENGTH` and `FIELD_WIDTH` were deleted
     with the 2026 game code. `FIELD_LAYOUT` has `getFieldLength()` and `getFieldWidth()`.
   - **`Odometry.fuseCamera()`**: CTRE's `Utils.fpgaToCurrentTime()` is gone. `addVisionMeasurement`
     wants the `Utils.getCurrentTimeSeconds()` clock, which is probably the same monotonic clock as
     the frame timestamp, so it may need no conversion. **Not verified** (CTRE is closed source).
     Log `Utils.getCurrentTimeSeconds()` next to `Timer.getMonotonicTimestamp()` on Systemcore and
     check that they match.
   - **Why the vision code uses `Timer.getMonotonicTimestamp()`.** `Timer.getTimestamp()` reads
     `RobotController.getTime()`, a time source anyone can replace, and AdvantageKit replaces it with
     the time the **loop started**. PhotonVision frame timestamps use NT time, which on Systemcore is
     the same clock as `getMonotonicTimestamp()`. With `getTimestamp()`, a frame captured after the
     loop started would get a negative latency and be rejected as `latency`.
   - **Field layout.** `FIELD_LAYOUT` is still the 2026 field (`Fields.FRC_2026_REBUILT_WELDED`).
     Switch it once WPILib ships the 2027 one.
   - **PortForwarder** works, but the comment in `Robot.java` gives the roboRIO USB-tether hostname
     (`roborio-751-frc.local`). Check the Systemcore equivalent.
9. **Tunables**: `frc.lib.TunableParameter` lost its `SmartDashboard` calls and reads a hardcoded
   `0.0`, so it can't be used until it moves to the 2027 Tunables API.
10. **Sim**: there is no 2027 maple-sim arena yet, so `SimulatedArena.getInstance()` throws and the
    drivetrain sim won't start. `MapSimSwerveTelemetry` builds `Mechanism2d` widgets but no longer
    publishes them (its `SmartDashboard.putData` is commented out).

## Audited: no code change needed

- **Wrapped angles.** `Rotation2d.getDegrees()/getRadians()/getRotations()` now return wrapped
  angles (−180…180°). Every use outside logging was checked. The only one left is
  **`SwerveSubsystem.setOperatorPerspectiveAndAdjustPose`**, which compares two values that both go
  through the same wrapping and turns the delta back into a `Rotation2d`. (The auto-aim, axis-align,
  `FieldConstants` and Limelight uses that were also checked have since been deleted.) The
  PhotonVision code never reads an angle as a number: headings are passed around as `Rotation2d`.

## Known 2027 changes not audited yet (the team said not to worry about them for now)

- Raw timestamps are nanoseconds, not microseconds (`RobotController.getTime`, NT timestamps). The
  vision code's use of time was audited (item 8); nothing else in the robot code reads raw
  timestamps.
- "Test" mode is now "Utility" (no `testInit` etc. were found in the robot code).
- `frc.lib.PS5Controller` wraps `Joystick` and was ported to compile, but not checked on a real DS
  (see item 7).
- Windows 10 is not supported by the 2027 tools (64-bit Windows 11, Ubuntu 26.04 or macOS 15+).
