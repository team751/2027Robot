# Autonomous

This document covers how autonomous routines work, how PathPlanner is integrated, and how to create new autonomous paths and routines.

> **There are no autos yet.** The 2026 paths, autos, `settings.json` and `navgrid.json` were deleted with the rest of the 2026 game code, so `src/main/deploy/pathplanner/` doesn't exist right now. The auto chooser only offers "None" until new autos are added.

## Overview

During the autonomous period (first portion of each match), the robot runs pre-programmed routines without driver input. This project uses [PathPlanner](https://pathplanner.dev/) (PathPlannerLib `2027.0.0-alpha-4.1`) for path creation and trajectory following.

### How It Works

1. **Before the match**: The drive team selects an autonomous routine from the "Auto Chooser" on the dashboard
2. **Auto starts**: `Robot.autonomousStart()` schedules the selected command
3. **During auto**: PathPlanner follows the trajectory, calling `SwerveSubsystem.drive()` with calculated velocities
4. **Auto ends**: `Robot.autonomousExit()` cancels the auto command

## PathPlanner Integration

### AutoBuilder Configuration

PathPlanner's `AutoBuilder` is configured in the `SwerveSubsystem` constructor:

```java
AutoBuilder.configure(
    this::getPose,                     // How to get current robot pose
    this::resetPose,                   // How to reset odometry (for starting position)
    this::getRobotRelativeSpeeds,      // How to get current chassis velocities
    this::drive,                       // How to command the drivetrain
    new PPHolonomicDriveController(
        new PIDConstants(5, 0.0, 0.04),    // Translation PID
        new PIDConstants(5, 0.0, 0.0)      // Rotation PID
    ),
    SwerveConstants.robotConfig,       // Robot physical configuration
    () -> false,                       // Alliance flip supplier (flipping is turned off)
    this                               // Subsystem requirement
);
```

### Drive Method for Autonomous

PathPlanner calls the `drive()` method with robot-relative `ChassisVelocities` and `DriveFeedforwards`:

```java
private void drive(ChassisVelocities robotSpeeds, DriveFeedforwards feedForward) {
    this.setControl(m_pathApplyRobotSpeeds.withVelocity(robotSpeeds));
}
```

The `ApplyRobotVelocity` request uses **velocity drive** (closed-loop) and **position steer** (closed-loop) for maximum path accuracy. The feedforwards are not used.

### Auto Chooser

The auto chooser is built in the `RobotContainer` constructor:

```java
autoChooser = AutoBuilder.buildAutoChooser();
Tunables.publish("Auto Chooser", autoChooser);
```

WPILib 2027 removed `SendableChooser`, so PathPlanner's `buildAutoChooser()` returns a `Selectable<Command>`, and `getAutonomousCommand()` returns `autoChooser.getSelected()`. It scans `src/main/deploy/pathplanner/autos/` for all `.auto` files, so no code changes are needed when adding new auto files.

`Tunables.publish` puts the chooser on NetworkTables at **`/Tunables/Auto Chooser`**. AdvantageKit 27 logs and replays every published Tunable on its own (under `TunableInputs/`), so it no longer needs a wrapper (`LoggedNetworkChooser` was removed in AdvantageKit 27.0.0-beta-1). The Elastic tile has to point at the new key. Elastic currently shows the chooser through WPILib alpha 8's `Selectable` compatibility shim, which is planned to be removed before kickoff (see `UPGRADE_2027.md`).

### Alliance Flipping

The flip supplier in `AutoBuilder.configure()` always returns `false`, so PathPlanner does **not** mirror paths for the Red alliance. Red autos need their own path files (see "Mirroring Autos" in `.claude/CLAUDE.md`).

## Robot Configuration

The PathPlanner robot configuration is defined in two places:

### In Code (SwerveConstants.java)

```java
// PathPlanner RobotConfig
ModuleConfig moduleConfig = new ModuleConfig(
    0.05,                           // Wheel radius (meters)
    10,                             // Max drive velocity (m/s)
    1.0,                            // Wheel COF
    DCMotor.getKrakenX60Foc(1),     // Drive motor model
    30400,                          // Drive current limit (amps)
    1                               // Number of drive motors per module
);

Translation2d[] moduleOffsets = {
    new Translation2d(-0.263525, 0.263525),
    new Translation2d(0.263525, 0.263525),
    new Translation2d(-0.263525, -0.263525),
    new Translation2d(0.263525, -0.263525)
};

RobotConfig robotConfig = new RobotConfig(50, 5, moduleConfig, moduleOffsets);
// Mass: 50 kg, MOI: 5 kg*m^2
```

This is the configuration used at runtime.

### In the PathPlanner GUI (settings.json)

The GUI keeps its own robot settings (size, mass, MOI, max velocities, module positions) in `src/main/deploy/pathplanner/settings.json`. That file was deleted, so set it up again in the GUI's settings for the 2027 robot. Keep it in sync with `SwerveConstants.robotConfig`: the GUI uses its copy for path generation, and the robot uses the code's copy.

## File Structure

```
src/main/deploy/pathplanner/      # recreated by the PathPlanner GUI
  settings.json     # Robot configuration for the PathPlanner GUI
  navgrid.json      # Navigation grid for pathfinding
  autos/            # Autonomous routines (.auto files)
  paths/            # Individual path segments (.path files)
```

### Auto Files (.auto)

Auto files define a sequence of commands to execute. They can include path-following commands, named commands, and parallel/sequential groups.

### Path Files (.path)

Path files define waypoints with positions, headings, and constraints. These are created in the PathPlanner GUI and stored as JSON.

## Creating New Autonomous Routines

### Step 1: Open PathPlanner

Download PathPlanner from [pathplanner.dev](https://pathplanner.dev/) and open the project directory.

### Step 2: Create Paths

1. Go to the **Paths** tab
2. Click **New Path**
3. Place waypoints on the field by clicking
4. Adjust headings by dragging the heading arrows
5. Set constraints (max velocity, acceleration) per segment if needed
6. Save the path (stored as `.path` in `src/main/deploy/pathplanner/paths/`)

### Step 3: Compose Autos

1. Go to the **Autos** tab
2. Click **New Auto**
3. Add path-following commands by referencing saved paths
4. Add named commands (must be registered in code - see below)
5. Use sequential/parallel groups to compose complex routines
6. Make sure **reset odometry is turned off** (the team rule for all autos)
7. Save the auto (stored as `.auto` in `src/main/deploy/pathplanner/autos/`)

### Step 4: Register Named Commands (Optional)

If your auto uses named commands (e.g., "shoot", "intake"), register them in the `RobotContainer` constructor. No named commands are registered right now.

```java
NamedCommands.registerCommand("intake", new InstantCommand(() -> intake.requestIntake()));
```

This must happen before `AutoBuilder.buildAutoChooser()` is called. PathPlanner skips (with a warning) any named command that isn't registered.

### Step 5: Test

1. Deploy to the robot or run in simulation
2. Select your new auto from the "Auto Chooser" on the dashboard
3. Enable autonomous mode
4. Watch the robot follow the path and verify behavior

## Tuning Autonomous Performance

### Path Following PID

If the robot deviates from the planned path:

| Problem | Solution |
|---------|----------|
| Robot consistently lags behind path | Increase translation kP (currently 5) |
| Robot overshoots waypoints | Decrease translation kP or add kD (currently 0.04) |
| Robot heading doesn't match plan | Increase rotation kP (currently 5) |
| Robot heading oscillates | Decrease rotation kP or add rotation kD |

### Velocity/Acceleration Limits

Path velocity and acceleration limits are set per path, or as defaults in the PathPlanner GUI's settings. `SwerveConstants.AutoConstants` (7.0 m/s, 5.5 m/s²) is not used by PathPlanner.

### Starting Position

Leave `"resetOdom"` off in every `.auto` file unless you've been told otherwise. With it off, the robot keeps the pose it already has instead of jumping to the path's starting waypoint.

## PathPlanner Documentation

- [PathPlanner Home](https://pathplanner.dev/)
- [Getting Started Guide](https://pathplanner.dev/pplib-getting-started.html)
- [Java API Reference](https://pathplanner.dev/api/java/)
- [AutoBuilder API](https://pathplanner.dev/api/java/com/pathplanner/lib/auto/AutoBuilder.html)
- [PathPlanner GUI Guide](https://pathplanner.dev/pathplanner-gui.html)
- [Pathfinding](https://pathplanner.dev/pplib-pathfinding.html)
- [GitHub Repository](https://github.com/mjansen4857/pathplanner)
