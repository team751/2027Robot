# Team 751 - 2027 Robot Documentation

Documentation for FRC Team 751's 2027 robot code. The repo was seeded from the 2026 (REBUILT) robot, imported to WPILib 2027, and then cleared of all 2026 game code. What's left is the part that carries over between seasons: swerve drive, odometry, dashboard and logging, the shared library classes, and the simulation plumbing. See [`UPGRADE_2027.md`](../UPGRADE_2027.md) for the import history and open items.

> **The build is currently broken.** Gradle won't load the project until PathPlanner publishes a WPILib 2027 beta 1 vendordep. After that, `TunerConstants` still has to be regenerated with the 2027 Tuner X (it needs the real robot), and the PhotonVision code still needs the PhotonLib vendordep and a few fixes. See [`UPGRADE_2027.md`](../UPGRADE_2027.md) and [Vision & Odometry](vision-and-odometry.md).

## Documentation Index

| Document | Description |
|----------|-------------|
| [Getting Started](getting-started.md) | Setup guide for new developers: tools, environment, building, deploying |
| [Architecture Overview](architecture.md) | High-level system design, control flow, and design patterns |
| [Swerve Drive](swerve-drive.md) | Swerve drivetrain: hardware, CTRE Phoenix 6 API, tuning, operator controls |
| [Vision & Odometry](vision-and-odometry.md) | PhotonVision cameras, AprilTag localization, sensor fusion, coprocessor bring-up and validation |
| [Autonomous](autonomous.md) | PathPlanner setup, path creation, trajectory following |
| [Simulation](simulation.md) | MapleSim physics simulation, AdvantageScope visualization, running in sim |
| [Subsystems Reference](subsystems.md) | Reference for the current subsystems, plus a template for new ones |
| [Utilities](utilities.md) | Library classes: TunableParameter, PS5Controller, CTREConfig, CTREUtil |
| [Field Constants](field-constants.md) | Field coordinate system (2027 field elements not added yet) |
| [External Resources](external-resources.md) | Links to vendor docs, APIs, and learning resources |

## Quick Reference

```bash
# Build
./gradlew build

# Deploy to robot
./gradlew deploy

# Run simulation
./gradlew simulateJava

# Format code
./gradlew spotlessApply
```

**Team Number:** 751
**Game:** 2027 (not released yet)
**Language:** Java 25
**Framework:** WPILib 2027 beta 1 (Systemcore) Command-Based + CTRE Phoenix 6 Swerve + AdvantageKit

## Project Structure

```
src/main/java/
  frc/
    lib/                          # Reusable utility classes
      CTREConfig.java             # CTRE device configuration builder
      CTREUtil.java               # CTRE retry/error handling
      PS5Controller.java          # PS5 controller wrapper
      TunableParameter.java       # Live tuning (not working on 2027 yet)
    robot/
      Constants.java              # Empty WPILib stub (not used)
      Main.java                   # Entry point (do not modify)
      Robot.java                  # LoggedRobot lifecycle, logger setup, CAN bus definitions
      RobotContainer.java         # Auto chooser
      subsystems/
        drive/
          Odometry.java           # Vision + wheel odometry fusion (WIP)
          SwerveConstants.java    # Drive speed limits, PathPlanner config
          SwerveSubsystem.java    # Swerve drive subsystem (singleton)
          generated/
            TunerConstants.java   # Tuner X generated swerve config
            OldTunerConstants.java       # Commented-out backup of the pre-2027-Tuner-X config
            SuperOldTunerConstants.java  # Commented-out backup of an even older config
        simulation/
          MapleSimSwerveDrivetrain.java  # CTRE ↔ MapleSim bridge
          MapSimSwerveTelemetry.java     # Sim telemetry publisher (not registered)
        vision/
          PhotonVisionConstants.java # Camera names, coprocessor IP, offsets, filters
          PhotonVisionSubsystem.java # Drains both PV cameras → VisionObservations
          PhotonVisionSim.java       # Sim-only fake cameras (VisionSystemSim)
      util/
        Constants.java            # CAN IDs (swerve only, placeholders)
        ControlBoard.java         # Controller bindings, drive request
        Dashboard.java            # All dashboard values go through here
        FieldConstants.java       # Empty; 2027 field not added yet
  org/ironmaple/                  # MapleSim physics sim (source copy, ported to 2027)
    simulation/
      SimulatedArena.java         # Central physics world (no 2027 arena yet)
      IntakeSimulation.java       # Game piece intake sim (not used right now)
      Goal.java                   # Scoring target simulation
      drivesims/                  # Drive train simulation
      gamepieces/                 # Game piece physics
      motorsims/                  # Motor simulation
    utils/                        # Math and field mirroring utilities

src/main/deploy/                  # Files copied to the Systemcore (only example.txt for now)

vendordeps/                       # Vendor dependency JSON files
```
