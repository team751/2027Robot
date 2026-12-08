# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Build Commands

```bash
./gradlew build              # Full build (compile + tests)
./gradlew deploy             # Deploy to Systemcore (team 751, default Systemcore host name)
./gradlew simulateJava       # Run simulation with MapleSim physics + Sim GUI
./gradlew test               # Run JUnit 5 tests (src/test/java exists but is empty)
./gradlew test --tests 'frc.robot.SomeTest'   # Run a single test class
./gradlew spotlessApply      # Auto-format code (googleJavaFormat; CI has a spotless.yml workflow)
./gradlew replayWatch        # AdvantageKit log replay (custom JavaExec task in build.gradle)
```

Requires **Java 25** (WPILib 2027 alpha 8 ships it; Gradle 9.4.1). Running Gradle on any other JDK fails before compiling. CI runs on Java 25 for every push/PR: `build.yml` runs `./gradlew build` and `spotless.yml` runs `./gradlew spotlessCheck`. `spotlessApply` is not wired into the build, so run it before pushing.

### Repo status: 2027 robot, seeded from the 2026 robot

This repo is Team 751's **2027** robot, seeded from the 2026 robot code. It has been imported to **WPILib 2027 alpha 8 (Systemcore only)** and **compiles**, but has not run on a Systemcore or in sim yet. The import followed the VS Code importer's own steps (2027 Gradle templates plus its `java_replacements.json` package/API rename table), then the remaining API changes were fixed by hand against the 2027 jars. `UPGRADE_2027.md` has the history and open items, and `grep -rn "TODO(2027)" src` finds the spots that still need checking on hardware. WPILib packages are now `org.wpilib.*`, and the kinematics types are velocities (`ChassisVelocities`, `SwerveModuleVelocity`). `SwerveModuleVelocity.optimize()` returns a new value instead of mutating.

**Most mechanism code is 2026 (REBUILT) carryover**, not the 2027 robot: shooter/intake/extender/transfer, their commands, `HubShift`, the game elements in `FieldConstants`, the hub auto-aim and trench-align in `ControlBoard`, PathPlanner paths/autos, and the AprilTag JSONs. The parts meant to carry over between seasons are swerve/odometry/vision, `Dashboard`, `frc.lib`, the singleton and request-state-machine patterns, the logging setup, and the sim plumbing. The sections below describe the code as it is now. Don't assume the 2026 mechanisms reflect the 2027 design.

## Architecture Overview

Java 25, WPILib 2027.0.0-alpha-8 (Systemcore), CTRE Phoenix 6 swerve drive, AdvantageKit logging (`Robot extends LoggedRobot`).

### System Diagram

```
Robot.java (LoggedRobot / AdvantageKit, 50Hz)
  ├─ CommandScheduler
  │    ├─ SwerveSubsystem (swerve drive, PathPlanner AutoBuilder)
  │    │    └─ [sim] MapleSimSwerveDrivetrain (200Hz physics)
  │    ├─ Odometry (filters + fuses vision into CTRE pose estimator, created at the end of the Robot() constructor)
  │    │    └─ PhotonVisionSubsystem (front/side PV cameras; created first by Odometry.getInstance() so it drains before Odometry reads)
  │    │         └─ [sim] PhotonVisionSim (fake cameras from MapleSim ground truth)
  │    ├─ Superstructure (state machine coordinator)
  │    │    ├─ ShooterSubsystem
  │    │    ├─ IntakeSubsystem
  │    │    ├─ ExtenderSubsystem
  │    │    └─ TransferSubsystem
  ├─ RobotContainer (named commands + auto chooser)
  └─ ControlBoard (PS5 controller bindings)
```

### Initialization Order (Matters!)

1. `Robot()` constructor start — AdvantageKit `Logger` setup (**must precede any subsystem construction**). On a roboRIO it logged to a USB stick (`/U/logs`), never the RIO flash, so no stick meant no logs. Where `WPILOGWriter()` writes on Systemcore is still unverified (see `UPGRADE_2027.md`).
2. `Robot()` constructor — creates `SwerveSubsystem` and `ControlBoard` (wrapped in try/catch)
3. End of the `Robot()` constructor (was `robotInit()` before WPILib 2027, which removed it) — `PortForwarder` 5800 → PV coprocessor (real robot only, `isReal()`; PV UI only, camera streams need radio/Ethernet), creates `RobotContainer` (which registers named commands + auto chooser), then `Odometry.getInstance()` (+ `PhotonVisionSim` in sim). Vision must exist before the first scheduler loop so it fuses while disabled and in auto (`resetOdom:false` autos depend on it). `Odometry.getInstance()` creates `PhotonVisionSubsystem` first itself (Odometry's constructor is private): subsystem `periodic()` runs in registration order, so PV drains this loop's frames before Odometry reads them.
4. `driverStationConnected()` — only calls `ControlBoard.tryInit()`
5. `teleopInit()` — sets operator perspective based on alliance color (no longer creates `Odometry`)

`autonomousInit()` sets `ShooterSubsystem.isAuto = true`.

### Periodic Loop (50Hz)

```
robotPeriodic():
  1. CommandScheduler.run()  ← all subsystem periodic() + commands
  2. ControlBoard.displayUI()
```

*Note: `TunableParameter.updateAll()` exists but is currently commented out.*

### Dashboard (`util/Dashboard.java`)

All dashboard values go through `Dashboard` (never call `SmartDashboard.put*` directly — 2027 removes it). For now it publishes under the same `SmartDashboard/...` NT keys so Elastic tiles keep working. **After the swap to the 2027 Telemetry API the default keys move to `/Telemetry/...`** (RobotBase's default backend prefix), which breaks the Elastic layout unless the layout is re-pointed or a `/SmartDashboard` backend is registered. See the `Dashboard` Javadoc for both options. The maple-sim source copy (`org.ironmaple`) also goes through `Dashboard` and calls it from the 200Hz sim `Notifier` thread, so `Dashboard` must stay thread-safe. `Odometry` keeps a `Field2d` and publishes it through `Dashboard.putField(key, field)`; that is the only place `SmartDashboard` is still called directly (it becomes `Telemetry.log(key, field)` in 2027).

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

Not all subsystems implement this identically: IntakeSubsystem uses request flags; ExtenderSubsystem, ShooterSubsystem, and TransferSubsystem assign state directly in `request*()` methods (no deferred flag). Both patterns are present in the codebase.

### Superstructure Coordinator

`Superstructure.java` holds references to all mechanism subsystems and has a minimal PRE_HOME/IDLE state machine that currently does nothing (stub). Actual mechanism coordination is done directly via StartEndCommands in `ControlBoard.java`, not through Superstructure.

## CAN Bus Architecture

Three CAN buses (defined as static fields in `Robot.java`):

| Bus | Constant | Devices |
|-----|----------|---------|
| `drivebus` | `Robot.drivebus` | All swerve modules (drive/steer/CANcoder), Pigeon 2 IMU |
| `gamepiecebus` | `Robot.gamepiecebus` | Shooter, intake, extender, transfer motors |
| `rio` | `Robot.riobus` | Nothing (was climber, now removed) |

CAN IDs are defined in `frc.robot.util.Constants` (not `frc.robot.Constants`, which is an empty WPILib stub). The ID scheme: swerve is 10–40 by corner (FL/FR/BL/BR); all other motors are numbered by proximity to the nearest swerve corner and height on the robot.

## Subsystems

### Swerve Drive (`subsystems/drive/`)

CTRE generated swerve (`TunerSwerveDrivetrain`) with Kraken X60 FOC motors. Max speed 4.73 m/s.

- `generated/TunerConstants.java` — **Generated by Tuner X, DO NOT EDIT**. `OldTunerConstants.java` is a backup.
- `SwerveSubsystem.java` — Extends TunerSwerveDrivetrain, configures PathPlanner AutoBuilder
- `SwerveConstants.java` — Derived constants + PathPlanner RobotConfig
- `SwerveSubsystem.resetPose()` and `setOperatorPerspectiveAndAdjustPose()` run their **original pre-PhotonVision code on the real robot** (`simDrivetrain == null`); the real robot is the priority. Sim-only branches: `resetPose()` teleports MapleSim (`setSimulationWorldPose`) + `PhotonVisionSim.onTeleport()` (resets the fake cameras' pose history) + 50 ms delay, then resets the estimator and stamps `getLastResetFpgaTime()` (Odometry rejects earlier vision frames as `before reset`; never fires on the real robot). `setOperatorPerspectiveAndAdjustPose()` rotates sim truth and the estimate in place **separately** (truth first), never teleporting truth onto the estimate.
- `Odometry.java` — Photon-only, private constructor. Per `VisionObservation`: `getRejectReason()` (on rejection only → sticky `Vision/<Cam>/RejectReason` + `RejectedCount`), stability check, `computeStdDevs()`, then `addVisionMeasurement()` with translation only (heading from Pigeon) at `Utils.fpgaToCurrentTime(ts)` (+ `AcceptedCount`). Skips fusing (not draining) above `MAX_ANGULAR_VELOCITY_DPS`. Per-camera `CameraStats`; stability compares vision vs `drive.samplePoseAt(capture time)` **before** fusing, resets after `POSE_STABLE_TIMEOUT_S` (0.5 s) with nothing accepted → `Odometry/FrontStable|SideStable|PoseStable` (dashboard only).

### Vision (`subsystems/vision/`)

PhotonVision, Photon-only (Limelight code, `LimelightHelpers` and YALL are deleted). Two cameras with PV nicknames `front` / `side`, which must match the PV UI exactly. Both are on one coprocessor at `10.7.51.11` (`COPROCESSOR_IP`, UI on port 5800). The coprocessor must run **exactly the same PV version** as the photonlib vendordep (not added yet: no alpha-8-compatible release). A different version can change the message format and make photonlib throw; the throw is caught, and that camera gets no vision plus a debounced DS error.

- **PhotonVisionConstants**: names, IP, `FIELD_LAYOUT` (`k2026RebuiltWelded`, must match the PV UI layout), and `FRONT_/SIDE_CAMERA_OFFSET`. The offsets are **placeholders** (`TODO(measure)`) in WPILib convention: +X fwd, +Y LEFT, +Z up, +pitch = nose DOWN, +yaw = LEFT. Y may be mirrored on **both** cameras (copied as-is from Limelight). Never copy Limelight numbers.
- **PhotonVisionSubsystem**: `periodic()` drains `getAllUnreadResults()` once per loop per camera (inside try/catch). It tries multi-tag first (far harder to flip), then the lowest-ambiguity fallback, and caches a `List<VisionObservation>` (`estimate, List<Integer> tagIds, avgTagDistanceMeters, ambiguity, reprojErrPx`, plus `tagCount()`). Those values are computed from the frame because photonlib's `targetsUsed` holds every target: multi-tag uses `fiducialIDsUsed`; single-tag copies photonlib's exact pick (lowest ambiguity below 10, skipping -1). `avgTagDistanceMeters` = +Infinity if no ID matches. Ambiguity is always 0 for multi-tag; `reprojErrPx` is NaN for single-tag. `getFrontObservations()` / `getSideObservations()` are pure getters.
- **Filters** (Odometry, in order): `non-finite` (x/y/z/timestamp/avg distance), latency outside [0, 0.5 s], `before reset` (timestamp < `SwerveSubsystem.getLastResetFpgaTime()`), |Z| > 0.25 m, off field by more than 0.5 m. Single-tag only: ambiguity > 0.2 or non-finite (`ambiguous`), distance > 4.0 m. Fusing is skipped entirely above 720°/s.
- **Std devs** (x, y, θ): single-tag (4, 4, 99999), multi-tag (0.5, 0.5, 99999), both scaled × `1 + d²/30`. Base is chosen by `strategy`, not tag count, except a multi-tag solve with ≤ 2 tags and avg distance > `FAR_TAG_PAIR_DIST_M` (5.0 m) gets single-tag trust. θ = 99999, so heading always comes from the Pigeon.
- **Telemetry**: struct topics at the NT root: `Vision/<Front|Side>/RawPose` (Pose2d[]), `RawPose3d`, `TagsUsed` (only the tags the solve used). SmartDashboard: `Vision/<Cam>/Connected|Strategy|TagCount|AvgTagDist|Ambiguity|ReprojErrPx|LatencyMs|RejectReason|AcceptedCount|RejectedCount` and `Odometry/VisionRejected|FrontStable|SideStable|PoseStable`. Raw topics update only when frames arrive; structs + scalars (→ NaN) are cleared every loop the camera is disconnected or the drain threw.

The coprocessor bring-up checklist and on-robot validation (spin test, two-camera agreement) are in `docs/vision-and-odometry.md`.

### Intake (`subsystems/intake/`)

- **IntakeSubsystem**: Single TalonFX, states: IDLE/INTAKING/SPITTING. VoltageOut control.
- **ExtenderSubsystem**: Single TalonFX + 4 limit switches (DIO 2–5: frontLeft, backLeft, frontRight, backRight). States: IDLE/EXTENDING/EXTENDED/RETRACTING/RETRACTED/JIGGLE_IN. Extended when either back sensor triggers; retracted when either front sensor triggers.
- Constants in `IntakeConstants.java` (speeds, motor configs for both).

### Climber — REMOVED

`subsystems/climber/` was deleted (commit b2ba3fd). Commented-out references remain in `ControlBoard`, `Superstructure`, `Robot.java`, and the CAN IDs in `Constants.java`; recover the old code from git history if it's ever needed. `Robot.riobus` is now unused.

### Shooter (`subsystems/shooter/`)

Three TalonFX motors: flywheel (main), follow (opposed follower), and a built-in transfer motor. States: IDLE/SLOWSPIN/REVERSE/SHOOT/AASHOOT. Distance-based speed via `calculateShooterSpeed()` (linear curve, 50–600 cm range). `AASHOOT` fires at fixed 35 RPS without distance calculation — used by operator's `ShootCommand(noDistance=true)`. `requestSpit()` reverses only the transfer motor.

### Transfer (`subsystems/transfer/`)

Dual TalonFX motors (top/bottom). States: IDLE/TRANSFER/REVERSE. VoltageOut control. Note: ShooterSubsystem also has its own internal transfer motor — these are separate mechanisms.

## Operator Controls (ControlBoard.java)

### Driver (Port 0, PS5)

| Input | Action |
|-------|--------|
| Left stick | Translation |
| Right stick X | Rotation (squared for sensitivity) |
| Right bumper (hold) | Precise mode: 20% translation, 30% rotation |
| Left trigger (hold) | IntakeCommand |
| Left bumper (hold) | SpitCommand (transfer reverse + intake spit + extend extender) |
| D-pad up (hold) | Extend extender |
| D-pad down (hold) | Retract extender + run intake |
| Cross (hold) | JiggleCommand (unstick game pieces) |
| Right trigger (hold) | ShootCommand + auto-aim toward alliance hub + JiggleCommand simultaneously |
| D-pad left (hold) | SimpleUnstuck (briefly reverses transfer, restores prior state on release) |
| Right/Left stick press (hold) | Axis align to nearest trench |
| Circle | Reset rotation to alliance perspective |

### Operator (Port 1, PS5)

| Input | Action |
|-------|--------|
| Right trigger (hold) | ShootCommand fixed-speed (noDistance=true, AASHOOT mode) |
| Left trigger (hold) | IntakeCommand |
| D-pad up (hold) | Extend extender |
| D-pad down (hold) | Retract extender |
| D-pad left (hold) | Decrement aim angle offset by 5° |
| D-pad right (hold) | Increment aim angle offset by 5° |
| Cross (hold) | JiggleCommand |

*Note: Climber bindings are commented out. Square button spit binding is commented out on both controllers.*

### Drive Request Config

Field-centric with 5% translation deadband, 10% rotation deadband, OpenLoopVoltage drive, Position steer, DesaturateWheelVelocities, OperatorPerspective.

## Hub Shift Tracking (`util/HubShift.java`)

Tracks whether our alliance's hub is active during teleop. It uses FMS game data (`'R'`/`'B'` names the alliance that goes inactive first) and match time for the TRANSITION → SHIFTS 1–4 → END GAME schedule. It only works with a real countdown (FMS or DS practice mode) and once game data has arrived; `isKnown()` reports whether both are true. `ControlBoard.displayUI()` publishes the results under `Hub/*`.

## Field Constants (`FieldConstants.java`)

Uses `GameElement` enum for all field elements (hubs, towers, trenches, outposts) with alliance-aware helpers:
- `getAllianceHub()` — returns hub Pose2d for current alliance
- `getNearestTrench(robotPose)` — returns closest alliance trench
- `GameElement.getColor(isBlue)` / `GameElement.getByType(type)` — filter elements

WPILib Blue-origin coordinates: origin at bottom-right of Blue wall, +X toward Red, +Y left.

## Autonomous

PathPlanner-based. AutoBuilder configured in `SwerveSubsystem` constructor. `RobotContainer.java` registers named commands for use in PathPlanner autos: `Shoot`/`StopShoot`, `Jiggle`/`StopJiggle`, `Intake`/`StopIntake`, `Spit`/`StopSpit`, `Retract`, `Transfer`/`StopTransfer`. The auto chooser is `AutoBuilder.buildAutoChooser()` wrapped in AdvantageKit's `LoggedNetworkChooser`. In 2027 that builder returns a `Selectable<Command>`, since `SendableChooser` is gone. It lists every `.auto` in `src/main/deploy/pathplanner/autos/` (the `disabled/` subfolder holds retired autos), so new autos need no code changes. Robot mass/MOI/gearing for PathPlanner live in `src/main/deploy/pathplanner/settings.json`.

### Mirroring Autos

To mirror an auto for the opposite side of the field, create **new** path files (never edit the originals) and a new `.auto` file referencing them. Always make sure that reset odometry is turned off for all autos unless you are specifically told to leave it on.

**Field dimensions** (2026 values; once the 2027 field is published, use `FieldConstants.FIELD_LENGTH`/`FIELD_WIDTH` instead of these numbers):
- Field length (X): `16.540988` m (from `FieldConstants.FIELD_LENGTH`)
- Field width (Y): `8.052` m

**Flip formulas:**

| Mirror type | X | Y | Rotation |
|---|---|---|---|
| Blue ↔ Red (X-flip) | `16.540988 - oldX` | unchanged | `180 - oldRotation` |
| Top ↔ Bottom (Y-flip) | unchanged | `8.052 - oldY` | `-oldRotation` |
| Both (X+Y flip) | `16.540988 - oldX` | `8.052 - oldY` | `oldRotation - 180` |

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

## Commands (`commands/`)

- **IntakeCommand** — coordinates intake sequence
- **ShootCommand** — runs ShooterSubsystem + TransferSubsystem together; accepts `noDistance` boolean (true = AASHOOT fixed-speed mode); both go idle on end
- **JiggleCommand** — oscillates extender in/out while coordinating intake/transfer/shooter; used to unstick game pieces
- **SpitCommand** — reverses transfer + spits intake + extends extender; all mechanisms idle/retract on end
- **SimpleUnstuck** — reverses transfer while held, restores the prior `TransferState` on release
- **WiggleCommand** — empty stub, not yet implemented

## Simulation

IronMaple library (`org.ironmaple.simulation`) + Dyn4j physics at 200Hz (5ms loop via `Notifier`). Includes `SwerveDriveSimulation` and `IntakeSimulation`. The 2026 REBUILT arena (`seasonspecific/rebuilt2026`) was removed, and there is no arena until maple-sim releases its 2027 one: `SimulatedArena.getInstance()` throws, so the drivetrain sim won't start. Run with `./gradlew simulateJava`. Connect AdvantageScope to `localhost` for 3D viz.

Vision is simulated: `PhotonVisionSim` (sim-only, created at the end of the `Robot()` constructor) runs photonlib's `VisionSystemSim` from MapleSim ground truth (`SwerveSubsystem.getGroundTruthPose()`), so `PhotonVisionSubsystem`/`Odometry` run unchanged. `SwerveSubsystem.SIM_USE_ESTIMATED_POSE = true` makes sim `getPose()` return the CTRE estimator (wheel + vision) like the real robot. Set it to false for a perfect ground-truth pose. `Sim/PoseErrorMeters` = estimator vs truth. Sim can't catch wrong camera-transform signs, because it places and solves with the same transform. The sim robot always spawns at (2.5, 4, 0°), so a sim run of a `resetOdom:false` auto from disabled only verifies pose **seeding**, not the auto path (it then starts from the wrong spot).

**maple-sim is vendored as source only.** `src/main/java/org/ironmaple/` is a partial copy of maple-sim, edited to go through `Dashboard`, with the 2026 arena removed, and ported to 2027 by hand. The maple-sim vendordep was removed because it has no 2027 build. Its physics dependency, dyn4j, is declared directly in `build.gradle`. Change sim behavior in the source copy.

## Vendordeps

All from WPILib's `vendor-json-repo` `2027_alpha7` folder (alpha 8 uses alpha 7 vendordeps): Phoenix 6 `26.70.0-alpha-2` (needs device firmware 26.70.x), AdvantageKit `27.0.0-alpha-7`, PathPlannerLib `2027.0.0-alpha-4.1`, and WPILib's `CommandsV2`. `build.gradle` reads `vendordeps/AdvantageKit.json` for the `akit-autolog` annotation processor, so keep that filename. Jackson and dyn4j are plain Maven Central dependencies in `build.gradle` (Jackson was for the deleted `LimelightHelpers`; check whether the 2027 photonlib needs it before removing it).

**PhotonLib has no vendordep yet, so the vision code does not compile.** Its only 2027 release (`v2027.0.0-alpha-2`) is built against WPILib alpha 6. Wait for a release built on alpha 7 or 8, add its vendordep, and re-image the coprocessor with the same PhotonVision version (see `UPGRADE_2027.md`, "Vision"). REVLib was removed because nothing used it.

## Utility Classes (`frc.lib`)

- **CTREConfig** — Builder for CTRE devices: `.withName()`, `.withCanID()`, `.withBus()`, `.createDevice(TalonFX::new)`
- **CTREUtil** — `tryUntilOK()` retries CTRE calls up to 10x. `applyConfiguration()` for TalonFX/CANcoder/etc.
- **PS5Controller** — WPILib Joystick wrapper. All axes inverted (up/left = positive). Fields: `leftVerticalJoystick`, `rightHorizontalJoystick`, `leftBumper`, `rightTrigger`, `crossButton`, etc.
- **TunableParameter** — Live SmartDashboard tuning: `new TunableParameter("key", default, callback)`. Polled in `robotPeriodic()`.

## Adding a New Subsystem

1. Create `subsystems/mysubsystem/MySubsystem.java` with singleton pattern
2. Create `MySubsystemConstants.java` with `CTREConfig` motor configs
3. Add CAN IDs to `frc.robot.util.Constants`
4. Add reference in `Superstructure.java`
5. Initialize in `Robot.java` if needed outside Superstructure
6. Add controller bindings in `ControlBoard.java`
7. Follow request-based state machine pattern

## Detailed Documentation

See `docs/` for comprehensive reference. It was written for the 2026 robot on WPILib 2026, so where it disagrees with the code or `UPGRADE_2027.md`, trust the code.
- `docs/architecture.md` — System design, lifecycle, data flow
- `docs/swerve-drive.md` — Hardware, PID tuning, CTRE API
- `docs/vision-and-odometry.md` — PhotonVision, filters/std devs, telemetry, coprocessor bring-up checklist, on-robot validation
- `docs/autonomous.md` — PathPlanner, creating autos
- `docs/simulation.md` — MapleSim, AdvantageScope
- `docs/subsystems.md` — Subsystem reference, templates
- `docs/field-constants.md` — FieldConstants and GameElement reference
- `docs/utilities.md` — CTREConfig, CTREUtil, TunableParameter, PS5Controller reference
- `docs/getting-started.md` — Setup for new contributors
- `docs/external-resources.md` — All vendor docs and links
