# Architecture Overview

This document describes the high-level architecture of the robot code, the control flow, and the design patterns used throughout the codebase.

## System Diagram

```
Main.java
  └─ Robot.java (LoggedRobot / AdvantageKit, 50Hz)
       ├─ CommandScheduler (runs all subsystem periodic + commands)
       │    ├─ SwerveSubsystem (drive control, PathPlanner AutoBuilder)
       │    │    └─ [sim] MapleSimSwerveDrivetrain (200Hz physics)
       │    ├─ PhotonVisionSubsystem (drains front/side PhotonVision cameras once per loop)
       │    ├─ Odometry (filters + fuses vision into the swerve pose estimator, Field2d)
       │    └─ [sim] PhotonVisionSim (fake cameras driven by MapleSim ground truth)
       ├─ RobotContainer (auto chooser)
       └─ ControlBoard (PS5 controller bindings → SwerveRequests)
```

## Robot Lifecycle

`Robot` extends AdvantageKit's `LoggedRobot`, which runs WPILib's timed robot loop at **50Hz** (20ms period). WPILib 2027 removed `robotInit()`, so everything that used to be there runs at the end of the constructor.

### Initialization Sequence

```
1. JVM starts → Main.main() → RobotBase.startRobot(Robot::new)
2. Robot() constructor:
   a. AdvantageKit Logger setup     ← MUST run before any subsystem is created
   b. CommandScheduler.getInstance()
   c. SwerveSubsystem.getInstance() ← configures PathPlanner AutoBuilder; starts the sim thread in sim
   d. ControlBoard.getInstance()    ← creates controllers (wrapped in try/catch)
   e. [real robot only] PortForwarder 5800 → PhotonVision coprocessor (10.7.51.11), PV UI only
   f. new RobotContainer()          ← builds the auto chooser
   g. Odometry.getInstance()        ← creates PhotonVisionSubsystem first, then Odometry (private constructor)
   h. [sim] PhotonVisionSim.getInstance()
```

**Important**: The initialization order matters.
- AdvantageKit's `Logger` must be started before any subsystem exists.
- `ControlBoard` depends on `SwerveSubsystem` being initialized.
- `PhotonVisionSubsystem` and `Odometry` are created at the end of the `Robot()` constructor, **before the first scheduler loop**, so vision fuses while disabled and in auto. `resetOdom: false` autos rely on vision having seeded the pose before the match.
- `PhotonVisionSubsystem` must be created **before** `Odometry`. Subsystem `periodic()` methods run in registration order, so PhotonVision drains this loop's camera frames before `Odometry.periodic()` reads them. `Odometry.getInstance()` handles this itself, so `Robot` only calls `Odometry.getInstance()`.
- The PortForwarder only carries the PV web UI. Camera preview streams use other ports, so calibrate cameras over the radio or Ethernet.

### Periodic Loop (50Hz)

Every 20ms, WPILib calls:

```
robotPeriodic():
  1. CommandScheduler.run()          ← runs all registered subsystem periodic() + scheduled commands
     ├─ SwerveSubsystem.periodic()  ← logs drive state, publishes pose (+ Sim/PoseErrorMeters in sim), collision detection
     ├─ PhotonVisionSubsystem.periodic() ← drains camera frames → VisionObservations
     ├─ Odometry.periodic()         ← filters + fuses vision, accept/reject counts, Field2d update
     ├─ [sim] PhotonVisionSim.periodic() ← renders fake camera frames from ground truth (read next loop)
     └─ [active commands execute]
  2. ControlBoard.displayUI()        ← currently empty
```

`TunableParameter.updateAll()` is commented out (see [Utilities](utilities.md)).

### Mode Transitions

| Event | Method Called | What Happens |
|-------|-------------|--------------|
| DS connects | `driverStationConnected()` | `ControlBoard.tryInit()` — binds controllers if not already done |
| Auto starts | `autonomousStart()` | Schedules the selected auto from the auto chooser |
| Auto ends | `autonomousEnd()` | Cancels the running auto command |
| Teleop starts | `teleopStart()` | Sets the alliance-based operator perspective |
| Disabled | `disabledStart()` | Stops `SignalLogger` |

## Design Patterns

### 1. Singleton Subsystems

Every subsystem uses the singleton pattern to ensure exactly one instance exists:

```java
public class MySubsystem extends SubsystemBase {
    private static MySubsystem instance;

    public static MySubsystem getInstance() {
        if (instance == null) instance = new MySubsystem();
        return instance;
    }

    private MySubsystem() {
        // Private constructor prevents external instantiation
    }
}
```

**Why**: Subsystems represent physical hardware (one drivetrain, one shooter). Multiple instances would conflict on hardware resources. The singleton pattern also enables any class to access a subsystem without dependency injection.

### 2. Request-Based State Machines

Subsystems that have multiple operating modes use a request-based state machine pattern:

```java
// State definition
enum SubsystemState { IDLE, ACTIVE, ... }

// Request fields
boolean requestIdle = false;
boolean requestActive = false;

// Request methods (public API)
public void requestIdle() {
    unsetAllRequests();
    requestIdle = true;
}

// State transitions happen in periodic()
@Override
public void periodic() {
    SubsystemState nextState = currentState;
    if (requestIdle) nextState = SubsystemState.IDLE;
    else if (requestActive) nextState = SubsystemState.ACTIVE;

    if (nextState != currentState) {
        currentState = nextState;
        unsetAllRequests();
        // Apply state-specific behavior
    }
}
```

**Why**: This decouples "what we want to do" from "when the transition happens." Commands call request methods; the subsystem decides when and how to transition. This prevents race conditions and ensures transitions are atomic within a single periodic cycle.

No current subsystem uses this (the 2026 mechanisms that did were deleted), but new mechanism subsystems should follow it.

### 3. Command-Based Framework

This project uses WPILib's [command-based framework](https://docs.wpilib.org/en/stable/docs/software/commandbased/index.html) (Commands v2, `org.wpilib.command2`):

- **Subsystems** own hardware and define capabilities
- **Commands** compose subsystem actions into behaviors
- **CommandScheduler** manages command lifecycle (scheduling, interruption, requirements)
- **Triggers** (button presses, conditions) schedule commands

There is no Superstructure. Mechanisms are coordinated by commands bound in `ControlBoard` and, for autos, PathPlanner named commands registered in `RobotContainer`.

### 4. CAN Bus Architecture

Three CAN buses are defined as static fields in `Robot.java`:

```
CAN Bus "drivebus" (Robot.drivebus)     CAN Bus "gamepiecebus" (Robot.gamepiecebus)
├─ FL Drive / Steer / CANcoder          └─ Nothing yet (held the 2026 mechanisms);
├─ FR Drive / Steer / CANcoder             default bus in CTREConfig
├─ BL Drive / Steer / CANcoder
├─ BR Drive / Steer / CANcoder          CAN Bus "rio" (Robot.riobus)
└─ Pigeon 2 IMU (2)                     └─ Nothing (was the climber)
```

The swerve CAN IDs live in `frc.robot.util.Constants` and are currently **placeholders (all 0)** until the 2027 robot's IDs are set.

**Why**: Swerve drives generate heavy CAN traffic (8 motors + 4 encoders + 1 gyro updating at 250Hz). A dedicated CAN bus keeps it from starving other devices of bandwidth.

## File Organization

### Subsystem Package Convention

Each subsystem is organized in its own package:

```
subsystems/
  drive/
    SwerveSubsystem.java      # Main subsystem class
    SwerveConstants.java      # Constants for this subsystem
    Odometry.java             # Related helper subsystem
    generated/
      TunerConstants.java     # Auto-generated, do not edit
  vision/
    PhotonVisionSubsystem.java
    PhotonVisionConstants.java
    PhotonVisionSim.java      # Sim only
  simulation/
    MapleSimSwerveDrivetrain.java
    MapSimSwerveTelemetry.java
```

### Library vs Robot Code

- `frc.lib` — Reusable utilities not specific to this robot (could be used on any FRC robot)
- `frc.robot` — Robot-specific code
- `frc.robot.util` — Robot-specific utilities (ControlBoard, Dashboard, Constants, FieldConstants)
- `org.ironmaple` — Third-party simulation code, kept as a source copy

## Data Flow

### Telemetry Pipeline

```
Subsystems ─┬─ Logger.recordOutput(...) ──► AdvantageKit: .wpilog file + NT4 (AdvantageScope)
            └─ Dashboard.put*(...) ──────► NetworkTables (Elastic)
```

AdvantageKit's `Logger` records everything for AdvantageScope and log replay. `Dashboard` is the one place for Elastic values, because WPILib 2027 removed `SmartDashboard`. It still publishes under `/SmartDashboard/...`, except the `Field` widget, which goes through the 2027 Telemetry API and lands at `/Telemetry/Field`. See `UPGRADE_2027.md` for the planned key change.

Key telemetry published:
- `Swerve/*` (AdvantageKit) — pose, module velocities/targets/positions, chassis velocity, Pigeon pitch/roll/yaw rate, stability flags
- `Swerve/Pose x`, `Swerve/Pose y`, `Swerve/Rotation` (Dashboard) — robot pose
- `Robot G-FORCE`, `Collision` (Dashboard) — collision detection
- `Vision/Front/*`, `Vision/Side/*` — raw PhotonVision poses, tags used, strategy, reprojection error, last reject reason, and accepted/rejected counts (see [Vision & Odometry](vision-and-odometry.md#telemetry-advantagescope))
- `Odometry/*` — fused pose, spin gate, and vision/odometry agreement
- `Sim/PoseErrorMeters` (Dashboard) — fused pose vs MapleSim ground truth (simulation only)
- `Field` — Field2d visualization data
