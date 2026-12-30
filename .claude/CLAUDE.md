# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

```bash
./gradlew build              # Full build (compile + tests)
./gradlew deploy             # Deploy to Systemcore (team 751, default Systemcore host name)
./gradlew simulateJava       # Run simulation with MapleSim physics + Sim GUI
./gradlew test               # Run JUnit 5 tests (there is no src/test yet)
./gradlew test --tests 'frc.robot.SomeTest'   # Run a single test class
./gradlew spotlessApply      # Auto-format code (googleJavaFormat; CI has a spotless.yml workflow)
./gradlew replayWatch        # AdvantageKit log replay (custom JavaExec task in build.gradle)
```

Requires **Java 25** (WPILib 2027 ships it; Gradle 9.4.1). Running Gradle on any other JDK fails before compiling. CI runs on Java 25 for every push/PR: `build.yml` runs `./gradlew build` and `spotless.yml` runs `./gradlew spotlessCheck`. `spotlessApply` is not wired into the build, so run it before pushing.

### Repo status: 2027 robot, seeded from the 2026 robot

This repo is Team 751's **2027** robot, seeded from the 2026 robot code. It has been imported to **WPILib 2027 beta 1 (`2027.1-1.0-beta`, Systemcore only)**, by way of alpha 8, but has not run on a Systemcore or in sim yet. Both imports followed the VS Code importer's own steps (2027 Gradle templates plus its `java_replacements.json` package/API rename table), then the remaining API changes were fixed by hand against the 2027 jars. `UPGRADE_2027.md` has the history and open items, and `grep -rn "TODO(2027)" src` finds the spots that still need checking on hardware. WPILib packages are now `org.wpilib.*`, and the kinematics types are velocities (`ChassisVelocities`, `SwerveModuleVelocity`). `SwerveModuleVelocity.optimize()` returns a new value instead of mutating.

**All 2026 (REBUILT) game code has been deleted**: the shooter/intake/extender/transfer subsystems, their commands, `HubShift`, the game elements in `FieldConstants`, auto-aim and trench-align, the PathPlanner paths/autos/settings, and the AprilTag JSONs. Recover any of it from git history if it's needed. What's left is the part meant to carry over between seasons: swerve/odometry, `Dashboard`, `frc.lib`, the singleton and request-state-machine patterns, the logging setup, and the sim plumbing.

**The build is currently broken**, for three reasons. First, beta 1's GradleRIO refuses to load the alpha PathPlanner vendordep (it rejects its legacy `wpilibYear` field), so Gradle fails before compiling anything until PathPlanner publishes a beta 1 build; don't hand-edit its JSON to get past it. Second, Phoenix 6 27's `SwerveDrivetrain` takes a 4th type parameter (`PigeonT`) and renamed some setup methods, so `TunerConstants` (and everything in `SwerveSubsystem` that goes through `TunerSwerveDrivetrain`) doesn't compile. It has to be regenerated with the 2027 beta Tuner X, which needs the real robot and a Systemcore, so it waits for the robot; don't hand-patch it unless asked. The other beta 1 breaks (`withVoltage`, `setAngularVelocityZProj`, the auto chooser) are fixed; `UPGRADE_2027.md` lists them all. Third, the PhotonVision code isn't finished moving to beta 1: the PhotonLib vendordep hasn't been added, and `Odometry` and `PhotonVisionConstants` still use a few names that no longer exist. `UPGRADE_2027.md` item 8 lists them.

To compile-check Java while PathPlanner is blocked, copy the repo to a scratch folder, move `vendordeps/PathplannerLibSystemCoreAlpha.json` out of the copy, and run `./gradlew compileJava` there (add `-Xmaxerrs 5000` to see every error). Gradle then gets past plugin loading; ignore the PathPlanner and `TunerSwerveDrivetrain` knock-on errors. Never remove the vendordep in the real repo.

## Architecture Overview

Java 25, WPILib 2027.1-1.0-beta (beta 1, Systemcore), CTRE Phoenix 6 swerve drive, AdvantageKit logging (`Robot extends LoggedRobot`).

### System Diagram

```
Robot.java (LoggedRobot / AdvantageKit, 50Hz)
  ├─ CommandScheduler
  │    ├─ SwerveSubsystem (swerve drive, PathPlanner AutoBuilder)
  │    │    └─ [sim] MapleSimSwerveDrivetrain (200Hz physics)
  │    └─ Odometry (filters + fuses vision into CTRE pose estimator, created at the end of the Robot() constructor)
  │         └─ PhotonVisionSubsystem (front/side PV cameras; created first by Odometry.getInstance() so it drains before Odometry reads)
  │              └─ [sim] PhotonVisionSim (fake cameras from MapleSim ground truth)
  ├─ RobotContainer (auto chooser)
  └─ ControlBoard (PS5 controller bindings)
```

### Initialization Order (Matters!)

1. `Robot()` constructor start — AdvantageKit `Logger` setup (**must precede any subsystem construction**). It logs to a FAT32 USB stick (`/U/logs`), so no stick means no logs. AdvantageKit's 2027 docs say this holds on Systemcore too, but it hasn't been checked on one yet. In 2027 `WPILOGWriter` saves compressed `.wpilogxz` files by default.
2. `Robot()` constructor — creates `SwerveSubsystem` and `ControlBoard` (wrapped in try/catch)
3. End of the `Robot()` constructor (was `robotInit()` before WPILib 2027, which removed it) — `PortForwarder` 5800 → PV coprocessor (real robot only, `isReal()`; PV UI only, camera streams need radio/Ethernet), creates `RobotContainer` (auto chooser), then `Odometry.getInstance()` (+ `PhotonVisionSim` in sim). Vision must exist before the first scheduler loop so it fuses while disabled and in auto (`resetOdom:false` autos depend on it). `Odometry.getInstance()` creates `PhotonVisionSubsystem` first itself (Odometry's constructor is private): subsystem `periodic()` runs in registration order, so PV drains this loop's frames before Odometry reads them.
4. `driverStationConnected()` — calls `ControlBoard.tryInit()`
5. `teleopStart()` (was `teleopInit()` before beta 1; the other mode hooks are `disabledStart()`, `autonomousStart()`/`autonomousEnd()` and `simulationStart()`) — sets operator perspective based on alliance color

### Periodic Loop (50Hz)

```
robotPeriodic():
  1. CommandScheduler.run()  ← all subsystem periodic() + commands
  2. ControlBoard.displayUI()  (currently empty; the Hub/* values were removed)
```

*Note: `TunableParameter.updateAll()` exists but is currently commented out.*

### Dashboard (`util/Dashboard.java`)

All dashboard values go through `Dashboard` (never call `SmartDashboard.put*` directly — 2027 removes it). For now it publishes under the same `SmartDashboard/...` NT keys so Elastic tiles keep working. **After the swap to the 2027 Telemetry API the default keys move to `/Telemetry/...`** (RobotBase's default backend prefix), which breaks the Elastic layout unless the layout is re-pointed or a `/SmartDashboard` backend is registered. See the `Dashboard` Javadoc for both options. The maple-sim source copy (`org.ironmaple`) also calls `Dashboard` (`SimulatedBattery`, `SimulatedArena`) from the 200Hz sim `Notifier` thread, so `Dashboard` must stay thread-safe; `SimulatedArena` also writes its match data straight to NT under `SmartDashboard/MapleSim/...`. `Odometry` keeps a `Field2d` and publishes it through `Dashboard.putField(key, field)`, which already uses `Telemetry.log(key, field)`, so the field lands at `/Telemetry/<key>`, not `/SmartDashboard/<key>`.

## Key Design Patterns

### Singleton Subsystems

**All subsystems** use `getInstance()`. Never use `new` directly.

```java
private static MySubsystem instance;
public static MySubsystem getInstance() {
    if (instance == null) instance = new MySubsystem();
    return instance;
}
private MySubsystem() { }
```

### Request-Based State Machines

Subsystems decouple intent from execution. External code calls `request*()` methods; transitions happen atomically in `periodic()`.

```java
subsystem.requestIntaking();  // sets a flag
// In periodic(): switch(state) checks flags, transitions, clears flags
```

The 2026 mechanisms used two versions of this: some set a request flag that `periodic()` handled, others assigned the state directly in `request*()`. There is no Superstructure; the 2026 mechanisms were coordinated by commands bound in `ControlBoard` and named commands in `RobotContainer`.

## CAN Bus Architecture

Three CAN buses (defined as static fields in `Robot.java`):

| Bus | Constant | Devices |
|-----|----------|---------|
| `drivebus` | `Robot.drivebus` | All swerve modules (drive/steer/CANcoder), Pigeon 2 IMU |
| `gamepiecebus` | `Robot.gamepiecebus` | Nothing yet (held the 2026 mechanisms); still the default bus in `CTREConfig` |
| `rio` | `Robot.riobus` | Nothing (was climber) |

CAN IDs are defined in `frc.robot.util.Constants` (not `frc.robot.Constants`, which is an empty WPILib stub). It only has the swerve IDs now, and **they are all set to 0** (placeholders). `TunerConstants` reads them, so they must be set before the drivetrain runs. The Pigeon 2 ID (2) is in `TunerConstants`. The 2026 ID scheme: swerve was 10–40 by corner (FL/FR/BL/BR), and every other motor was numbered by proximity to the nearest swerve corner and height on the robot.

## Subsystems

### Swerve Drive (`subsystems/drive/`)

CTRE generated swerve (`TunerSwerveDrivetrain`) with Kraken X60 FOC motors. Max speed 4.73 m/s.

- `generated/TunerConstants.java` — **Generated by Tuner X, DO NOT EDIT**, except for the team's hand edits, which a regeneration wipes and which must be re-applied: `kCANBus = Robot.drivebus`, module CAN IDs from `IDConstants`, the calibrated Pigeon 2 mount pose, and the tuned gains/limits. `OldTunerConstants.java` (the pre-2027-Tuner-X version) and `SuperOldTunerConstants.java` are fully commented-out backups to copy those from.
- `SwerveSubsystem.java` — Extends TunerSwerveDrivetrain, configures PathPlanner AutoBuilder
- `SwerveConstants.java` — Derived constants + PathPlanner RobotConfig
- `SwerveSubsystem.resetPose()` and `setOperatorPerspectiveAndAdjustPose()` run their **original pre-PhotonVision code on the real robot** (`simDrivetrain == null`); the real robot is the priority. Sim-only branches: `resetPose()` teleports MapleSim (`setSimulationWorldPose`) + `PhotonVisionSim.onTeleport()` (resets the fake cameras' pose history) + 50 ms delay, then resets the estimator and stamps `getLastResetFpgaTime()` (Odometry rejects earlier vision frames as `before reset`; never fires on the real robot). `setOperatorPerspectiveAndAdjustPose()` rotates sim truth and the estimate in place **separately** (truth first), never teleporting truth onto the estimate.
- `Odometry.java` — Photon-only, private constructor. Per `VisionObservation`: `getRejectReason()` (on rejection only → sticky `Vision/<Cam>/RejectReason` + `RejectedCount`), stability check, `computeStdDevs()`, then `addVisionMeasurement()` with translation only (heading from Pigeon) at `Utils.fpgaToCurrentTime(ts)` (+ `AcceptedCount`). Skips fusing (not draining) above `MAX_ANGULAR_VELOCITY_DPS`. Per-camera `CameraStats`; stability compares vision vs `drive.samplePoseAt(capture time)` **before** fusing, resets after `POSE_STABLE_TIMEOUT_S` (0.5 s) with nothing accepted → `Odometry/FrontStable|SideStable|PoseStable` (dashboard only).

### Vision

PhotonVision, Photon-only (Limelight code, `LimelightHelpers` and YALL are deleted). Two cameras with PV nicknames `front` / `side`, which must match the PV UI exactly. Both are on one coprocessor at `10.7.51.11` (`COPROCESSOR_IP`, UI on port 5800). The coprocessor must run **exactly the same PV version** as the photonlib vendordep (not added yet; `v2027.0.0-beta-1` is the WPILib beta 1 build). A different version can change the message format and make photonlib throw; the throw is caught, and that camera gets no vision plus a debounced DS error.

- **PhotonVisionConstants**: names, IP, `FIELD_LAYOUT` (`Fields.FRC_2026_REBUILT_WELDED` until the 2027 field is out; must match the PV UI layout), and `FRONT_/SIDE_CAMERA_OFFSET`. The offsets are **placeholders** (`TODO(measure)`) in WPILib convention: +X fwd, +Y LEFT, +Z up, +pitch = nose DOWN, +yaw = LEFT. Y may be mirrored on **both** cameras (copied as-is from Limelight). Never copy Limelight numbers.
- **PhotonVisionSubsystem**: `periodic()` drains `getAllUnreadResults()` once per loop per camera (inside try/catch). It tries multi-tag first (far harder to flip), then the lowest-ambiguity fallback, and caches a `List<VisionObservation>` (`estimate, List<Integer> tagIds, avgTagDistanceMeters, ambiguity, reprojErrPx`, plus `tagCount()`). Those values are computed from the frame because photonlib's `targetsUsed` holds every target: multi-tag uses `fiducialIDsUsed`; single-tag copies photonlib's exact pick (lowest ambiguity below 10, skipping -1). `avgTagDistanceMeters` = +Infinity if no ID matches. Ambiguity is always 0 for multi-tag; `reprojErrPx` is NaN for single-tag. `getFrontObservations()` / `getSideObservations()` are pure getters.
- **Filters** (Odometry, in order): `non-finite` (x/y/z/timestamp/avg distance), latency outside [0, 0.5 s], `before reset` (timestamp < `SwerveSubsystem.getLastResetFpgaTime()`), |Z| > 0.25 m, off field by more than 0.5 m. Single-tag only: ambiguity > 0.2 or non-finite (`ambiguous`), distance > 4.0 m. Fusing is skipped entirely above 720°/s.
- **Std devs** (x, y, θ): single-tag (4, 4, 99999), multi-tag (0.5, 0.5, 99999), both scaled × `1 + d²/30`. Base is chosen by `strategy`, not tag count, except a multi-tag solve with ≤ 2 tags and avg distance > `FAR_TAG_PAIR_DIST_M` (5.0 m) gets single-tag trust. θ = 99999, so heading always comes from the Pigeon.
- **Telemetry**: struct topics at the NT root: `Vision/<Front|Side>/RawPose` (Pose2d[]), `RawPose3d`, `TagsUsed` (only the tags the solve used). `Dashboard`: `Vision/Seconds Lost`, `Vision/<Cam>/Connected|Strategy|TagCount|AvgTagDist|Ambiguity|ReprojErrPx|LatencyMs|RejectReason|AcceptedCount|RejectedCount` and `Odometry/VisionRejected|FrontStable|SideStable|PoseStable`. Raw topics update only when frames arrive; structs + scalars (→ NaN) are cleared every loop the camera is disconnected or the drain threw.

The coprocessor bring-up checklist and on-robot validation (spin test, two-camera agreement) are in `docs/vision-and-odometry.md`.

### Removed subsystems

The climber (commit b2ba3fd), Superstructure (0486f24), the 2026 mechanisms (shooter, intake, extender and transfer, in 314487c) and their commands (5ae141d) were deleted. Recover them from git history if needed.

## Operator Controls (ControlBoard.java)

### Driver (Port 0, PS5)

| Input | Action |
|-------|--------|
| Left stick | Translation |
| Right stick X | Rotation (squared for sensitivity) |
| Right bumper (hold) | Precise mode: 20% translation, 30% rotation |
| Circle | Reset rotation to alliance perspective |
| Create (hold) | Logs a `Timestamp` marker (works while disabled) |

The controller rumbles when `SwerveSubsystem` detects a collision during teleop.

### Operator (Port 1, PS5)

| Input | Action |
|-------|--------|
| Create (hold) | Logs a `Timestamp` marker (works while disabled) |

### Drive Request Config

Field-centric with 5% translation deadband, 10% rotation deadband, OpenLoopVoltage drive, Position steer, DesaturateWheelVelocities, OperatorPerspective.

## Field Constants (`FieldConstants.java`)

Empty for now: the 2026 game elements and the field length/width were removed. Its Javadoc keeps the coordinate convention: WPILib Blue-origin coordinates, origin at bottom-right of Blue wall, +X toward Red, +Y left.

## Autonomous

PathPlanner-based. AutoBuilder is configured in the `SwerveSubsystem` constructor, and the robot's PathPlanner `RobotConfig` is built in code in `SwerveConstants`. `RobotContainer` registers no named commands. The auto chooser is the `Selectable<Command>` from `AutoBuilder.buildAutoChooser()` (2027 has no `SendableChooser`), published with `Tunables.publish("Auto Chooser", ...)` and read with `getSelected()`. It lands in NetworkTables at `/Tunables/Auto Chooser`. AdvantageKit 27 logs and replays published Tunables by itself (under `TunableInputs/`), which is why `LoggedNetworkChooser` was removed; publish dashboard inputs through `Tunables`, not a wrapper. `Selectable` isn't thread-safe, so touch it only from the main robot thread. It lists every `.auto` in `src/main/deploy/pathplanner/autos/`, so new autos need no code changes. **There are no autos yet**: the whole `src/main/deploy/pathplanner/` folder (paths, autos, `settings.json`, `navgrid.json`) was deleted, so the PathPlanner GUI project needs setting up again.

### Mirroring Autos

To mirror an auto for the opposite side of the field, create **new** path files (never edit the originals) and a new `.auto` file referencing them. Always make sure that reset odometry is turned off for all autos unless you are specifically told to leave it on.

**Field dimensions:** use the 2027 field's length (`L`, along X) and width (`W`, along Y) once the field is published. The 2026 field was 16.540988 m × 8.052 m.

**Flip formulas:**

| Mirror type | X | Y | Rotation |
|---|---|---|---|
| Blue ↔ Red (X-flip) | `L - oldX` | unchanged | `180 - oldRotation` |
| Top ↔ Bottom (Y-flip) | unchanged | `W - oldY` | `-oldRotation` |
| Both (X+Y flip) | `L - oldX` | `W - oldY` | `oldRotation - 180` |

**What to flip in each `.path` file:**
- All `anchor`, `prevControl`, and `nextControl` x/y coordinates
- All `rotationDegrees` in `rotationTargets`
- `goalEndState.rotation`
- `idealStartingState.rotation`

**Steps:**
1. Read each source `.path` file
2. Apply the appropriate flip formula to all coordinates and rotations
3. Write new `.path` files with a descriptive suffix (e.g., `red`, `bottom`, `red bottom`)
4. Create a new `.auto` file with the same command structure, referencing the new path names

**Naming conventions used:**
- X-flip (blue→red): add `red` suffix (e.g., `depot red`, `intakedepot red`)
- Y-flip (top→bottom): add `bottom` suffix (e.g., `depot bottom`, `intakedepot bottom`)
- X+Y flip: add `red bottom` suffix (e.g., `depot red bottom`, `intakedepot red bottom`)
- Auto files: `Blueleftdepot-top.auto` → `Redleftdepot-bottom.auto`, etc.

**Notes:**
- Bezier control points can go outside field bounds (negative values are valid)
- Constraint zones, event markers, and global constraints are copied unchanged
- Velocities are copied unchanged — only positions and rotations are flipped
- Normalize rotation values by adding/subtracting 360° if they fall outside a readable range
- Ensure that reset odometry isn't turned on. If it is, turn it off.

## Simulation

IronMaple library (`org.ironmaple.simulation`) + Dyn4j physics at 200Hz (5ms loop via `Notifier`). Includes `SwerveDriveSimulation`; the source copy also has `IntakeSimulation`, but nothing uses it since the 2026 Fuel intake sim was removed. The 2026 REBUILT arena (`seasonspecific/rebuilt2026`) was removed, and there is no arena until maple-sim releases its 2027 one: `SimulatedArena.getInstance()` throws, so the drivetrain sim won't start. Run with `./gradlew simulateJava`. Connect AdvantageScope to `localhost` for 3D viz.

Vision has a simulator too: `PhotonVisionSim` (sim-only, created at the end of the `Robot()` constructor) runs photonlib's `VisionSystemSim` from MapleSim ground truth (`SwerveSubsystem.getGroundTruthPose()`), so `PhotonVisionSubsystem`/`Odometry` run unchanged. `SwerveSubsystem.SIM_USE_ESTIMATED_POSE = true` makes sim `getPose()` return the CTRE estimator (wheel + vision) like the real robot. Set it to false for a perfect ground-truth pose. `Sim/PoseErrorMeters` = estimator vs truth. Sim can't catch wrong camera-transform signs, because it places and solves with the same transform. The sim robot always spawns at (2.5, 4, 0°), so a sim run of a `resetOdom:false` auto from disabled only verifies pose **seeding**, not the auto path (it then starts from the wrong spot).

**maple-sim is vendored as source only.** `src/main/java/org/ironmaple/` is a partial copy of maple-sim, edited to publish through `Dashboard` instead of `SmartDashboard`, with the 2026 arena removed, and ported to 2027 by hand. The maple-sim vendordep was removed because it has no 2027 build. Its physics dependency, dyn4j, is declared directly in `build.gradle`. Change sim behavior in the source copy.

## Vendordeps

Vendordeps now declare `wpilibVersion: "2027.1-1"` instead of `wpilibYear`. `CommandsV2` is WPILib's beta 1 copy. Phoenix 6 (`27.0.0-beta-1`, `Phoenix6-frc2027.1-1-beta-1.json`) and AdvantageKit (`27.0.0-beta-1`) are the beta 1 builds from WPILib's `vendor-json-repo` `2027.1-1` folder; Phoenix 6 27 likely needs newer device firmware than 26.70.x, so check CTRE's release notes before flashing. **PathPlannerLib is still `2027.0.0-alpha-4.1`**, which beta 1's GradleRIO rejects, so swap it for its beta 1 build when it comes out (it had none as of 2026-12-24). `build.gradle` reads `vendordeps/AdvantageKit.json` for the `akit-processor` annotation processor (called `akit-autolog` before 2027), so keep that filename. dyn4j is a plain Maven Central dependency in `build.gradle`.

**PhotonLib's vendordep hasn't been added yet, so the vision code does not compile.** Its beta 1 build is `v2027.0.0-beta-1` (2026-12-30), and it also needs WPILib's `AprilTag.json` and `CameraServer.json` vendordeps. The coprocessor has to be re-imaged with the same PhotonVision version (see `UPGRADE_2027.md`, item 8). REVLib was removed during the import because nothing used it.

## Utility Classes (`frc.lib`)

- **CTREConfig** — Builder for CTRE devices: `.withName()`, `.withCanID()`, `.withBus()`, `.createDevice(TalonFX::new)`
- **CTREUtil** — `tryUntilOK()` retries CTRE calls up to 10x. `applyConfiguration()` for TalonFX/CANcoder/etc.
- **PS5Controller** — WPILib Joystick wrapper. All axes inverted (up/left = positive). Fields: `leftVerticalJoystick`, `rightHorizontalJoystick`, `leftBumper`, `rightTrigger`, `crossButton`, etc.
- **TunableParameter** — `new TunableParameter("key", default, callback)`. Not working on 2027: its `SmartDashboard` calls are commented out and `fetch()` reads a hardcoded `0.0`, so `updateAll()` (commented out in `robotPeriodic()`) would push 0 to every callback. The 2027 replacement is the Tunables API.

## Adding a New Subsystem

1. Create `subsystems/mysubsystem/MySubsystem.java` with singleton pattern
2. Create `MySubsystemConstants.java` with `CTREConfig` motor configs
3. Add CAN IDs to `frc.robot.util.Constants`
4. Initialize in `Robot.java` if it has to exist before its first `getInstance()` call
5. Add controller bindings in `ControlBoard.java`
6. Follow request-based state machine pattern

## Detailed Documentation

See `docs/` for longer reference. Where it disagrees with the code or `UPGRADE_2027.md`, trust the code.
- `docs/architecture.md` — System design, lifecycle, data flow
- `docs/swerve-drive.md` — Hardware, PID tuning, CTRE API
- `docs/vision-and-odometry.md` — PhotonVision, filters/std devs, telemetry, coprocessor bring-up checklist, on-robot validation
- `docs/autonomous.md` — PathPlanner, creating autos
- `docs/simulation.md` — MapleSim, AdvantageScope
- `docs/subsystems.md` — Subsystem reference, templates
- `docs/field-constants.md` — Field coordinate system
- `docs/utilities.md` — CTREConfig, CTREUtil, TunableParameter, PS5Controller reference
- `docs/getting-started.md` — Setup for new contributors
- `docs/external-resources.md` — All vendor docs and links
