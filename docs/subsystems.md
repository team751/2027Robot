# Subsystems Reference

This document is a reference for the subsystems in the robot code, plus a template for adding new ones.

## Subsystem Index

| Subsystem | Package | Status | Singleton |
|-----------|---------|--------|-----------|
| [SwerveSubsystem](#swervesubsystem) | `frc.robot.subsystems.drive` | Active | Yes |
| [Odometry](#odometry) | `frc.robot.subsystems.drive` | WIP (doesn't compile) | Yes |

### Removed subsystems

These were deleted and can be recovered from git history if needed:

| Subsystem | Deleted in |
|-----------|-----------|
| Climber | b2ba3fd |
| Superstructure (empty stub) | 0486f24 |
| Shooter, Intake, Extender, Transfer (2026 mechanisms) | 314487c |
| Their commands (Intake, Shoot, Jiggle, Spit, SimpleUnstuck) | 5ae141d |
| LimelightSubsystem / LimelightConstants | 09f550c |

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
| `getPose()` | `Pose2d` | Current robot pose (sim-aware) |
| `getChassisVelocities()` | `ChassisVelocities` | Current chassis velocities from state |
| `getRobotRelativeSpeeds()` | `ChassisVelocities` | Velocities from kinematics calculation |
| `resetPose(Pose2d)` | void | Reset odometry to specified pose (sim-aware) |
| `setRobotRotationByAlliance()` | void | Reset pose to (0, 0) facing away from our alliance wall |
| `setOperatorPerspectiveAndAdjustPose(Rotation2d)` | void | Set operator forward direction with pose correction |
| `hasCollided()` / `collisionType()` | `boolean` / `double` | Collision this loop, and its size |
| `sysIdQuasistatic(Direction)` | `Command` | SysId quasistatic test |
| `sysIdDynamic(Direction)` | `Command` | SysId dynamic test |

### Periodic Behavior

Every 20ms:
1. Logs drive state (pose, module velocities/targets/positions, chassis velocity, Pigeon data) to AdvantageKit
2. Publishes pose (X, Y, rotation) to the dashboard through `Dashboard`
3. Updates collision detection (`Robot G-FORCE`, `Collision`)

---

## Odometry

**File**: `frc/robot/subsystems/drive/Odometry.java`
**Extends**: `SubsystemBase`

See [Vision & Odometry Documentation](vision-and-odometry.md) for full details.

### Summary

Fuses vision measurements with swerve wheel odometry to provide accurate robot positioning. **It is WIP**: it still reads the deleted `LimelightSubsystem` and uses `LimelightConstants`, so it doesn't compile until it's rewritten for PhotonVision.

### Methods

| Method | Returns | Description |
|--------|---------|-------------|
| `getInstance()` | `Odometry` | Singleton access |
| `getPose()` | `Pose2d` | Current fused robot pose |
| `getYaw()` | `Rotation2d` | Current heading (from the gyro) |
| `resetPose(Pose2d)` | void | Delegates to `SwerveSubsystem.resetPose()` |
| `getSecondsWithoutVision()` | `double` | Seconds since either camera had a valid estimate |
| `isPoseStable()` / `isFrontStable()` / `isSideStable()` | `boolean` | Whether vision agrees with odometry |

### Dependencies

- `SwerveSubsystem` - for pose estimation and vision measurement injection
- A vision source (was `LimelightSubsystem`; PhotonVision next)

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
