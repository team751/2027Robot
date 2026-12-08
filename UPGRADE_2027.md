# WPILib 2027 upgrade (alpha 8, Systemcore only)

**Status:** the import is done. On 2026-12-04 `./gradlew build` passed on Java 25. Since then the
2026 game code and the Limelight vision code were deleted, and **the build is broken until
`Odometry` is rewritten** for PhotonVision (it still uses the deleted Limelight classes). Nothing
has run on a Systemcore or in sim yet. Everything still open needs a running robot or a team
decision; search `TODO(2027)` in `src` for the marked spots.

Decisions made with the team: target **alpha 8** (originally alpha 7; moved to alpha 8 on
2026-11-27, see "Why alpha 8" below; later alphas or Beta 1 are a separate step),
**Systemcore only** (no roboRIO), keep **PathPlanner** (it has a 2027 branch), use **Selectable**
for the auto chooser, keep the dashboard tiles **and** AdvantageKit logging, upgrade only (no
Commands v3 or other new features), and port the alliance-flip logic exactly as it is.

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
  `AutoBuilder.buildAutoChooser()`, which returns a `Selectable<Command>`.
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
2. **Auto chooser in Elastic** (`RobotContainer.java`): it shows up through alpha 8's Selectable
   shim for now. The shim is planned to be removed before kickoff, so plan to use a 2027-aware
   dashboard widget. `Selectable` is **not thread-safe**; use it only from the main robot thread.
3. **AdvantageKit**: the newest build is `v27.0.0-alpha-7` (2026-10-23), with no alpha 8 tag yet.
   It compiles against alpha 8 but hasn't run. 2027 limitations to know about: alert logging
   disabled, `OpModeRobot` not supported (we use `LoggedRobot`, which is supported), console
   logging can lag, onboard IMU is not used in replay.
4. **Log location**: `Robot.java` still has roboRIO-era comments about a USB stick at `/U/logs`.
   `new WPILOGWriter()` with no arguments is kept (no hardcoded path). Check where it actually
   writes on Systemcore and update the comments. Alpha 8's automatic USB transfer and keeping match
   logs apply to WPILib's `DataLogManager`. Check whether AdvantageKit's writer gets the same
   behavior.
5. **Swerve on Systemcore**: confirm CTRE Phoenix 6 swerve and `TunerConstants` regeneration on
   Systemcore. CTRE devices take CTRE's own `CANBus` and compiled unchanged; WPILib's new `CANPort`
   enum doesn't apply to them. The swerve CAN IDs in `util/Constants.java` are placeholders (all 0)
   until they're set for the 2027 robot.
6. **Alliance flip**: ported as is, using `MatchState.getAlliance()` in `Robot.java` and
   `SwerveSubsystem.java`. Check the behavior with a real Driver Station.
7. **PS5 mapping** (`PS5Controller.java`): the 2027 Driver Station uses a standard gamepad layout,
   so check every button and axis on the real DS. DS4Windows may no longer be needed.
8. **Vision**: vision is moving to PhotonVision, which needs a 2027 PhotonVision vendordep.
   `Odometry` has to be rewritten for it before the build passes again.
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
  `FieldConstants` and Limelight uses that were also checked have since been deleted.)

## Known 2027 changes not audited yet (the team said not to worry about them for now)

- Raw timestamps are nanoseconds, not microseconds (`RobotController.getTime`, NT timestamps).
  `Odometry.java` uses the CTRE clock (`Utils.getCurrentTimeSeconds()`), which is not affected by
  this, but this was not verified.
- "Test" mode is now "Utility" (no `testInit` etc. were found in the robot code).
- `frc.lib.PS5Controller` wraps `Joystick` and was ported to compile, but not checked on a real DS
  (see item 7).
- Windows 10 is not supported by the 2027 tools (64-bit Windows 11, Ubuntu 26.04 or macOS 15+).
