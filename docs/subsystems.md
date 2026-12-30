# Subsystems Reference

This document is a reference for the subsystems in the robot code, plus a template for adding new ones.

## Subsystem Index

| Subsystem | Package | Status | Singleton |
|-----------|---------|--------|-----------|
| [SwerveSubsystem](#swervesubsystem) | `frc.robot.subsystems.drive` | Active | Yes |
| [Odometry](#odometry) | `frc.robot.subsystems.drive` | WIP (doesn't compile yet) | Yes |
| [PhotonVisionSubsystem](#photonvisionsubsystem) | `frc.robot.subsystems.vision` | WIP (needs the PhotonLib vendordep) | Yes |

### Removed subsystems

These were deleted and can be recovered from git history if needed:

| Subsystem | Deleted in |
|-----------|-----------|
| Climber | b2ba3fd |
| Superstructure (empty stub) | 0486f24 |
| Shooter, Intake, Extender, Transfer (2026 mechanisms) | 314487c |
| Their commands (Intake, Shoot, Jiggle, Spit, SimpleUnstuck) | 5ae141d |
| LimelightSubsystem / LimelightConstants (replaced by PhotonVision) | 09f550c |

## SwerveSubsystem

**File**: `frc/robot/subsystems/drive/SwerveSubsystem.java`
**Extends**: `TunerSwerveDrivetrain` (CTRE Phoenix 6) + implements `Subsystem` (WPILib)
**Constants**: `SwerveConstants.java`, `TunerConstants.java` (generated)

See [Swerve Drive Documentation](swerve-drive.md) for full details.

### Summary

The swerve drive subsystem controls the robot's 4-module swerve drivetrain. It:
- Manages all 8 drive/steer motors and 4 CANcoders
- Provides pose estimation (real or simulated)
- Configures PathPlanner's AutoBuilder for autonomous
- Manages alliance-aware operator perspective
- Detects collisions and robot tilt from the Pigeon 2
- Supports SysId characterization
- Starts MapleSim simulation thread when in sim mode

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getInstance()` | `SwerveSubsystem` | Singleton access |
| `applyRequest(Supplier<SwerveRequest>)` | `Command` | Command that continuously applies a swerve request |
| `getPose()` | `Pose2d` | Current fused robot pose. In sim: the CTRE estimator when `SIM_USE_ESTIMATED_POSE` (default), otherwise MapleSim ground truth |
| `getGroundTruthPose()` | `Pose2d` | Sim: MapleSim's true pose (drives `PhotonVisionSim`). Real robot: same as `getPose()` |
| `getChassisVelocities()` | `ChassisVelocities` | Current chassis velocities from state |
| `getRobotRelativeSpeeds()` | `ChassisVelocities` | Velocities from kinematics calculation |
| `resetPose(Pose2d)` | void | Real robot: resets the pose estimate. Sim: teleports MapleSim and the vision sim (`PhotonVisionSim.onTeleport`), waits 50 ms, resets the estimate and stamps `lastResetFpgaTime` |
| `getLastResetFpgaTime()` | `double` | Sim only: time of the last pose reset. Odometry rejects vision frames captured before it (`before reset`). Always −∞ on the real robot |
| `setRobotRotationByAlliance()` | void | Reset pose to (0, 0) facing away from our alliance wall |
| `setOperatorPerspectiveAndAdjustPose(Rotation2d)` | void | Set operator forward direction and rotate the pose by the same delta. Sim: rotates ground truth in place first, then the estimate, separately (never teleports truth onto the estimate) |
| `hasCollided()` / `collisionType()` | `boolean` / `double` | Collision this loop, and its size |
| `sysIdQuasistatic(Direction)` | `Command` | SysId quasistatic test |
| `sysIdDynamic(Direction)` | `Command` | SysId dynamic test |

### Periodic Behavior

Every 20ms:
1. Logs drive state (pose, module velocities/targets/positions, chassis velocity, Pigeon data) to AdvantageKit
2. Publishes pose (X, Y, rotation) to the dashboard through `Dashboard`
3. Updates collision detection (`Robot G-FORCE`, `Collision`)
4. Sim only: publishes `Sim/PoseErrorMeters` (fused pose vs MapleSim ground truth)

---

## Odometry

**File**: `frc/robot/subsystems/drive/Odometry.java`
**Extends**: `SubsystemBase`

See [Vision & Odometry Documentation](vision-and-odometry.md) for full details.

### Summary

Filters PhotonVision pose estimates and fuses the good ones into the swerve drive's CTRE pose estimator. Only translation is fused. Heading always comes from the Pigeon 2. Created by `Odometry.getInstance()` at the end of the `Robot()` constructor, so it fuses from the first loop (disabled and auto included). The constructor is private: `getInstance()` creates `PhotonVisionSubsystem` first, so PV's `periodic()` drains frames before Odometry's runs.

**It is WIP**: it doesn't compile on beta 1 yet. `UPGRADE_2027.md` item 8 lists what's left.

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getInstance()` | `Odometry` | Singleton access (creates `PhotonVisionSubsystem` first) |
| `getPose()` | `Pose2d` | Current fused robot pose |
| `getYaw()` | `Rotation2d` | Heading from the drivetrain (Pigeon) |
| `resetPose(Pose2d)` | void | Delegates to `SwerveSubsystem.resetPose()` |
| `getSecondsWithoutVision()` | `double` | Seconds since either camera had an accepted estimate |
| `isPoseStable()` | `boolean` | Both cameras have 10+ consecutive accepted estimates within 0.10 m of the pose odometry had at capture time, the latest within the last 0.5 s (dashboard only) |
| `isFrontStable()` / `isSideStable()` | `boolean` | Same, per camera |

### Periodic Behavior

Every 20ms:
1. If the Pigeon yaw rate is above `MAX_ANGULAR_VELOCITY_DPS` (720°/s), skips fusing this loop (`Odometry/VisionRejected` = true)
2. Otherwise, for each cached `VisionObservation` from the front and side cameras:
   - `getRejectReason()`, in order: `non-finite`, `latency`, `before reset`, `not on floor`, `off field`, then single-tag only `ambiguous` and `single tag too far`. On rejection only, the reason goes to `Vision/<Cam>/RejectReason` (so it sticks) and `RejectedCount` goes up.
   - Stability: compares the vision x/y with `drive.samplePoseAt(capture time)` **before** fusing. Within 0.10 m adds 1, otherwise resets to 0.
   - `computeStdDevs()`: multi-tag base if the strategy is multi-tag, unless it's ≤ 2 tags past `FAR_TAG_PAIR_DIST_M` (5 m); otherwise single-tag base. Then × `1 + d²/30`.
   - `drive.addVisionMeasurement(Pose2d(x, y, gyro heading), Utils.fpgaToCurrentTime(ts), stdDevs)`, then `AcceptedCount` goes up
3. Per camera: resets the stability count if nothing was accepted for `POSE_STABLE_TIMEOUT_S` (0.5 s), and publishes `Vision/<Cam>/AcceptedCount` / `RejectedCount`
4. Reads the fused pose from `SwerveSubsystem.getPose()` and updates the `Field2d`
5. Publishes `Odometry/PoseStable`, `Odometry/FrontStable`, `Odometry/SideStable`, and `Vision/Seconds Lost`

### Dependencies

- `SwerveSubsystem` - pose estimator, vision measurement injection, Pigeon yaw rate
- `PhotonVisionSubsystem` - cached `VisionObservation` lists

---

## PhotonVisionSubsystem

**File**: `frc/robot/subsystems/vision/PhotonVisionSubsystem.java`
**Constants**: `PhotonVisionConstants.java`
**Extends**: `SubsystemBase`

See [Vision & Odometry Documentation](vision-and-odometry.md) for full details, the coprocessor bring-up checklist, and on-robot validation.

### Summary

Reads the two PhotonVision cameras (`front` and `side`) on the coprocessor at `10.7.51.11`. In `periodic()`, it drains each camera's `getAllUnreadResults()` exactly once per loop, inside a `try/catch`, so a PV version mismatch (different message format) can't crash the scheduler. Each frame becomes a pose estimate: coprocessor multi-tag first, lowest-ambiguity single tag as the fallback. The estimates are cached as `VisionObservation`s for Odometry, and raw telemetry is published under `Vision/Front` and `Vision/Side` when frames arrive. A camera that is disconnected, or whose drain threw, has its telemetry cleared (empty structs, numbers → NaN) every loop.

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getInstance()` | `PhotonVisionSubsystem` | Singleton access |
| `getFrontObservations()` | `List<VisionObservation>` | Front camera estimates from this loop's frames (no side effects) |
| `getSideObservations()` | `List<VisionObservation>` | Side camera estimates from this loop's frames (no side effects) |

`VisionObservation` is a record: `(EstimatedRobotPose estimate, List<Integer> tagIds, double avgTagDistanceMeters, double ambiguity, double reprojErrPx)`, with `tagCount()` = `tagIds.size()`. These are worked out from the frame, because photonlib's `targetsUsed` lists every target in view:
- `tagIds`: multi-tag uses the result's `fiducialIDsUsed`. Single-tag uses the target photonlib's fallback picked (same rule: lowest ambiguity below 10, skipping -1).
- `avgTagDistanceMeters`: averaged over just those tags. `+Infinity` if none of them are in the frame (Odometry rejects it as `non-finite`).
- `ambiguity`: single-tag pose ambiguity. Always 0 for multi-tag.
- `reprojErrPx`: multi-tag reprojection error in pixels. NaN for single-tag.

`Vision/<Cam>/TagsUsed` draws only `tagIds`, not every tag in view.

### Constants (PhotonVisionConstants.java)

```java
FRONT_CAMERA_NAME = "front"            // must match the PV UI nickname exactly
SIDE_CAMERA_NAME  = "side"
COPROCESSOR_IP    = "10.7.51.11"
FIELD_LAYOUT      = Fields.FRC_2026_REBUILT_WELDED // 2026 stand-in; must match the layout selected in the PV UI

// WPILib convention: +X fwd, +Y LEFT, +Z up, +pitch = nose DOWN, +yaw = LEFT
// TODO(measure): placeholders copied from the old Limelight mounts; Y may be mirrored on BOTH
FRONT_CAMERA_OFFSET = (0.0416, -0.1453, 0.4128) m, pitch -30 deg (tilted up)
SIDE_CAMERA_OFFSET  = (-0.2539, 0.1119, 0.2906) m, yaw -90 deg (sign unverified)

SINGLE_TAG_STD_DEVS = (4.0, 4.0, 99999)    // scaled by 1 + d^2 / STD_DEV_DISTANCE_DIVISOR (30)
MULTI_TAG_STD_DEVS  = (0.5, 0.5, 99999)
FAR_TAG_PAIR_DIST_M = 5.0                  // multi-tag with <= 2 tags past this gets single-tag trust
MAX_AMBIGUITY = 0.2, MAX_SINGLE_TAG_DIST_M = 4.0           // single-tag only
MAX_Z_ERROR_M = 0.25, MAX_LATENCY_S = 0.5, FIELD_BORDER_MARGIN_M = 0.5
MAX_ANGULAR_VELOCITY_DPS = 720
POSE_STABLE_EPSILON_METERS = 0.10, POSE_STABLE_THRESHOLD = 10, POSE_STABLE_TIMEOUT_S = 0.5
```

---

## Adding a New Subsystem

### Template

```java
package frc.robot.subsystems.mysubsystem;

import frc.robot.util.Dashboard;
import org.wpilib.command2.SubsystemBase;

public class MySubsystem extends SubsystemBase {
    private static MySubsystem instance;

    // Hardware
    // private final TalonFX motor = MySubsystemConstants.motorConfig.createDevice(TalonFX::new);

    // State machine
    private enum State { IDLE, ACTIVE }
    private State state = State.IDLE;
    private boolean requestIdle = false;
    private boolean requestActive = false;

    public static MySubsystem getInstance() {
        if (instance == null) instance = new MySubsystem();
        return instance;
    }

    private MySubsystem() {
        // Initialize hardware, set default states
    }

    @Override
    public void periodic() {
        State nextState = state;
        if (requestIdle) nextState = State.IDLE;
        else if (requestActive) nextState = State.ACTIVE;

        if (nextState != state) {
            state = nextState;
            unsetAllRequests();
            switch (state) {
                case IDLE -> { /* stop motors */ }
                case ACTIVE -> { /* run motors */ }
            }
        }

        // Telemetry (never SmartDashboard: WPILib 2027 removed it)
        Dashboard.putString("MySubsystem/State", state.toString());
    }

    private void unsetAllRequests() {
        requestIdle = false;
        requestActive = false;
    }

    public void requestIdle() { unsetAllRequests(); requestIdle = true; }
    public void requestActive() { unsetAllRequests(); requestActive = true; }
}
```

For AdvantageKit logs, also use `Logger.recordOutput("MySubsystem/State", state.toString())`.

### Integration Checklist

- [ ] Create subsystem class with singleton pattern
- [ ] Create constants file with hardware configuration (`CTREConfig`)
- [ ] Add CAN IDs to `frc.robot.util.Constants`
- [ ] Initialize the singleton in the `Robot.java` constructor if it has to exist before its first `getInstance()` call
- [ ] Add controller bindings in `ControlBoard.java`
- [ ] Add telemetry in `periodic()` through `Dashboard` and/or `Logger`
- [ ] Test in simulation before deploying
