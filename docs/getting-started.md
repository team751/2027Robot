# Getting Started

This guide walks you through setting up your development environment and getting the robot code running.

## Prerequisites

### Required Software

1. **WPILib 2027 beta 1** (`2027.1-1.0-beta`; includes VS Code, the Java 25 JDK, and Gradle)
   - Download from the [allwpilib releases](https://github.com/wpilibsuite/allwpilib/releases) (2027 pre-releases aren't on the main install guide)
   - Needs 64-bit Windows 11, macOS 15+, or Ubuntu 26.04. Windows 10 is not supported.
   - The project needs **Java 25**. Gradle fails before compiling on any other JDK, so point `JAVA_HOME` at the JDK WPILib installs if your system Java is different.

2. **Git** for version control
   - macOS: `xcode-select --install` or [git-scm.com](https://git-scm.com/)
   - Windows: [Git for Windows](https://gitforwindows.org/)

3. **CTRE Phoenix Tuner X** (for motor controller configuration)
   - Download from the [Microsoft Store](https://apps.microsoft.com/store/detail/phoenix-tuner-x/9NVV4PWDW27Z) or [CTRE Downloads](https://v6.docs.ctr-electronics.com/en/stable/docs/tuner/index.html)
   - Required to configure motor IDs, tune PIDs, and generate swerve constants
   - Phoenix 6 is `27.0.0-beta-1`; device firmware likely needs updating to match (check CTRE's release notes)
   - `TunerConstants.java` has to be regenerated with the 2027 beta Tuner X (see `UPGRADE_2027.md`)

4. **PathPlanner** (for autonomous path design)
   - Download from [pathplanner.dev](https://pathplanner.dev/) or the Microsoft Store
   - GUI tool for designing autonomous paths and routines

### Optional but Recommended

- **AdvantageScope** - Data visualization and log replay tool ([docs.advantagescope.org](https://docs.advantagescope.org/)), included with WPILib
- **Elastic** - Driver dashboard, included with WPILib
- **PhotonVision Web UI** - `http://10.7.51.11:5800` on the robot network. `Robot.java` also forwards port 5800 for a USB tether, but the Systemcore tether hostname hasn't been checked yet. See [Vision & Odometry](vision-and-odometry.md#coprocessor-bring-up-checklist).

## Cloning the Repository

```bash
git clone <repository-url>
cd 2027Robot
```

## Building the Code

The project uses Gradle via the GradleRIO plugin. You do NOT need to install Gradle separately.

```bash
# Build the project (compiles, checks for errors)
./gradlew build

# On Windows, use:
gradlew.bat build
```

The first build will take several minutes to download dependencies. Subsequent builds are much faster.

> The build is currently broken while `Odometry` is rewritten for PhotonVision. See [Vision & Odometry](vision-and-odometry.md).

### Common Build Commands

```bash
# Full build (compile + tests)
./gradlew build

# Build without running tests
./gradlew assemble

# Format all code (Google Java Format via Spotless)
./gradlew spotlessApply

# Check if code is formatted correctly (CI runs this)
./gradlew spotlessCheck

# Clean build artifacts
./gradlew clean
```

CI runs `./gradlew build` and `./gradlew spotlessCheck` on Java 25 for every push and pull request. `spotlessApply` isn't part of the build, so run it before you push.

## Deploying to the Robot

The robot runs on a **Systemcore** (WPILib 2027 has no roboRIO support).

```bash
./gradlew deploy
```

This compiles the code and uploads it to the Systemcore, which GradleRIO finds by its default host name for team 751. Files in `src/main/deploy/` are copied to `/home/systemcore/deploy` on the robot. Running on a robot needs Systemcore image 14 or later and FIRST Driver Station alpha 7 or later.

### Troubleshooting Deploy

- **Can't find the Systemcore**: Make sure you're connected to the robot's network, and that `.wpilib/wpilib_preferences.json` has team number 751.
- **Build fails**: Run `./gradlew build` first to see compilation errors
- **Old code running**: Restart the robot code from the Driver Station or redeploy

## Running Simulation

Simulation lets you test your code without a physical robot.

```bash
# Launch simulation with GUI
./gradlew simulateJava
```

This opens:
1. **Simulation GUI** - Shows robot state, lets you enable/disable modes
2. **Simulated Driver Station** - Acts as the FRC Driver Station

> The drivetrain sim won't start right now: there is no 2027 maple-sim arena yet, so `SimulatedArena.getInstance()` throws. See [Simulation](simulation.md).

### Using Simulation

1. In the Simulation GUI, drag "Autonomous" or "Teleop" to the robot state
2. Open **AdvantageScope** and connect to `localhost` (NetworkTables) to visualize the robot
3. The MapleSim physics engine simulates swerve drive physics and field collisions
4. Use a gamepad connected to your computer to drive in teleop

See [Simulation Documentation](simulation.md) for details.

## Project Organization

### Package Structure

- `frc.robot` - Main robot code (Robot, Main, RobotContainer)
- `frc.robot.subsystems.drive` - Swerve drive and odometry
- `frc.robot.subsystems.vision` - PhotonVision AprilTag cameras
- `frc.robot.subsystems.simulation` - Simulation-only code
- `frc.robot.util` - Utility classes (ControlBoard, Dashboard, Constants, FieldConstants)
- `frc.lib` - Reusable library classes (PS5Controller, TunableParameter, CTRE utilities)
- `org.ironmaple` - MapleSim physics engine (source copy)

### Key Design Patterns

1. **Singleton Pattern** - All subsystems use `getInstance()`. Never call `new SubsystemName()`.
2. **Command-Based** - Uses WPILib's command-based framework. Subsystems define capabilities, commands compose behavior.
3. **Request-Based State Machines** - Mechanism subsystems use `request*()` methods to transition between states.
4. **Separation of Constants** - Each subsystem has its own constants file (e.g., `SwerveConstants.java`, `PhotonVisionConstants.java`).
5. **Dashboard** - Put dashboard values through `frc.robot.util.Dashboard`, never `SmartDashboard` (WPILib 2027 removed it).

## Common Development Tasks

### Adding a New Subsystem

1. Create `NewSubsystem.java` in a new package under `frc.robot.subsystems`
2. Extend `SubsystemBase`
3. Add the singleton pattern:
   ```java
   private static NewSubsystem instance;
   public static NewSubsystem getInstance() {
       if (instance == null) instance = new NewSubsystem();
       return instance;
   }
   private NewSubsystem() { /* constructor */ }
   ```
4. Initialize in the `Robot.java` constructor if it has to exist before anything else calls `getInstance()`
5. Create a constants file if needed (e.g., `NewSubsystemConstants.java`), and add CAN IDs to `frc.robot.util.Constants`

See [Subsystems Reference](subsystems.md) for a full template.

### Adding a Controller Binding

1. Open `ControlBoard.java`
2. Add bindings in `configureDriverBindings()` or `configureOperatorBindings()`
3. Use the `PS5Controller` fields: `controller.crossButton`, `controller.leftTrigger`, etc.
4. Example:
   ```java
   controller.crossButton.onTrue(new InstantCommand(() -> subsystem.requestAction()));
   ```

### Adding a PathPlanner Auto

1. Open the PathPlanner GUI on this project (the `src/main/deploy/pathplanner/` folder was deleted, so the first save recreates it and its `settings.json`)
2. Create paths in the Paths tab
3. Compose paths into autos in the Autos tab
4. Save - files are stored in `src/main/deploy/pathplanner/`
5. The auto chooser picks up new autos automatically

See [Autonomous](autonomous.md) for details.

## Getting Help

- **WPILib Docs**: https://docs.wpilib.org/en/stable/
- **CTRE Phoenix 6 Docs**: https://v6.docs.ctr-electronics.com/en/stable/
- **Chief Delphi** (FRC community forum): https://www.chiefdelphi.com/
- **FRC Discord**: https://discord.gg/frc
