# External Resources

Comprehensive links to all vendor documentation, APIs, learning resources, and tools used in this project.

## Core Framework

### WPILib (FRC Robot Framework)

**Version in project: GradleRIO 2027.1-1.0-beta (beta 1, Systemcore only)**

| Resource | URL |
|----------|-----|
| Official Documentation | https://docs.wpilib.org/en/stable/ |
| Java API Reference (Javadoc) | https://github.wpilib.org/allwpilib/docs/release/java/ |
| GitHub Repository | https://github.com/wpilibsuite/allwpilib |
| Installation Guide | https://docs.wpilib.org/en/stable/docs/zero-to-robot/step-2/wpilib-setup.html |
| Zero to Robot | https://docs.wpilib.org/en/stable/docs/zero-to-robot/introduction.html |
| Releases (2027 pre-releases) | https://github.com/wpilibsuite/allwpilib/releases |
| Yearly Changelog | https://docs.wpilib.org/en/stable/docs/yearly-overview/yearly-changelog.html |
| Command-Based Programming | https://docs.wpilib.org/en/stable/docs/software/commandbased/index.html |
| Structuring Command-Based Projects | https://docs.wpilib.org/en/latest/docs/software/commandbased/structuring-command-based-project.html |
| WPILib Website | https://wpilib.org/ |

### GradleRIO

**Version in project: 2027.1-1.0-beta** (plugin id `org.wpilib.GradleRIO`)

| Resource | URL |
|----------|-----|
| GitHub Repository | https://github.com/wpilibsuite/GradleRIO |
| Advanced GradleRIO Docs | https://docs.wpilib.org/en/stable/docs/software/advanced-gradlerio/ |

---

## Motor Controllers & Sensors

### CTRE Phoenix 6

**Version in project: 27.0.0-beta-1** (device firmware likely needs updating to match; check CTRE's release notes)

| Resource | URL |
|----------|-----|
| Official Documentation | https://v6.docs.ctr-electronics.com/en/stable/ |
| Latest Documentation | https://v6.docs.ctr-electronics.com/en/latest/ |
| Java API Reference (Javadoc) | https://api.ctr-electronics.com/phoenix6/stable/java/ |
| API Overview | https://v6.docs.ctr-electronics.com/en/stable/docs/api-reference/api-usage/api-overview.html |
| Installation (FRC) | https://v6.docs.ctr-electronics.com/en/latest/docs/installation/installation-frc.html |
| Changelog | https://api.ctr-electronics.com/changelog.html |
| GitHub (Documentation) | https://github.com/CrossTheRoadElec/Phoenix6-Documentation |
| GitHub (Releases) | https://github.com/CrossTheRoadElec/Phoenix-Releases |

#### CTRE Swerve API

| Resource | URL |
|----------|-----|
| Swerve Overview | https://v6.docs.ctr-electronics.com/en/latest/docs/api-reference/mechanisms/swerve/swerve-overview.html |
| Swerve Builder API | https://v6.docs.ctr-electronics.com/en/stable/docs/api-reference/mechanisms/swerve/swerve-builder-api.html |
| Swerve Requests | https://v6.docs.ctr-electronics.com/en/latest/docs/api-reference/mechanisms/swerve/swerve-requests.html |
| SwerveDrivetrain Javadoc | https://api.ctr-electronics.com/phoenix6/stable/java/com/ctre/phoenix6/swerve/SwerveDrivetrain.html |
| Tuner X Swerve Generator | https://v6.docs.ctr-electronics.com/en/latest/docs/tuner/tuner-swerve/index.html |
| Creating Your Swerve Project | https://v6.docs.ctr-electronics.com/en/latest/docs/tuner/tuner-swerve/creating-your-project.html |
| Swerve System Requirements | https://v6.docs.ctr-electronics.com/en/latest/docs/tuner/tuner-swerve/swerve-system-requirements.html |
| Swerve Drive Example (GitHub) | https://github.com/CrossTheRoadElec/SwerveDriveExample |

#### Phoenix Tuner X

| Resource | URL |
|----------|-----|
| Tuner X Documentation | https://v6.docs.ctr-electronics.com/en/stable/docs/tuner/index.html |

---

## Autonomous

### PathPlanner

**Version in project: 2027.0.0-alpha-4.1**

| Resource | URL |
|----------|-----|
| Official Documentation | https://pathplanner.dev/ |
| PathPlannerLib Overview | https://pathplanner.dev/pathplannerlib.html |
| Getting Started Guide | https://pathplanner.dev/pplib-getting-started.html |
| Java API Reference | https://pathplanner.dev/api/java/ |
| AutoBuilder Javadoc | https://pathplanner.dev/api/java/com/pathplanner/lib/auto/AutoBuilder.html |
| PathPlannerPath Javadoc | https://pathplanner.dev/api/java/com/pathplanner/lib/path/PathPlannerPath.html |
| Pathfinding | https://pathplanner.dev/pplib-pathfinding.html |
| PathPlanner GUI Guide | https://pathplanner.dev/pathplanner-gui.html |
| GitHub Repository | https://github.com/mjansen4857/pathplanner |
| Releases | https://github.com/mjansen4857/pathplanner/releases |

---

## Vision

### PhotonVision

**photonlib version in project: not added yet.** The WPILib beta 1 build is `v2027.0.0-beta-1`. The coprocessor must run exactly the same PhotonVision version as the vendordep.

| Resource | URL |
|----------|-----|
| Official Documentation | https://docs.photonvision.org/en/latest/ |
| Coprocessor Networking | https://docs.photonvision.org/en/latest/docs/quick-start/networking.html |
| Camera Matching (USB ports) | https://docs.photonvision.org/en/latest/docs/quick-start/camera-matching.html |
| Selecting Hardware | https://docs.photonvision.org/en/latest/docs/hardware/selecting-hardware.html |
| Camera Calibration | https://docs.photonvision.org/en/latest/docs/calibration/calibration.html |
| MultiTag Localization | https://docs.photonvision.org/en/latest/docs/apriltag-pipelines/multitag.html |
| PhotonLib Overview | https://docs.photonvision.org/en/latest/docs/programming/photonlib/index.html |
| Robot Pose Estimator | https://docs.photonvision.org/en/latest/docs/programming/photonlib/robot-pose-estimator.html |
| Simulation (Java) | https://docs.photonvision.org/en/latest/docs/simulation/simulation-java.html |
| Common Errors | https://docs.photonvision.org/en/latest/docs/troubleshooting/common-errors.html |
| Java API Reference (Javadoc) | https://javadocs.photonvision.org/release/ |
| GitHub Repository | https://github.com/PhotonVision/photonvision |
| Releases (coprocessor images) | https://github.com/PhotonVision/photonvision/releases |

The Limelight code and the YALL / `LimelightHelpers` libraries were removed in the PhotonVision cutover.

---

## Logging

### AdvantageKit

**Version in project: 27.0.0-beta-1**

| Resource | URL |
|----------|-----|
| Official Documentation | https://docs.advantagekit.org/ |
| GitHub Repository | https://github.com/Mechanical-Advantage/AdvantageKit |
| Releases | https://github.com/Mechanical-Advantage/AdvantageKit/releases |

---

## Simulation

### MapleSim

**In project:** a source copy in `org.ironmaple`, ported to 2027 by hand (maple-sim has no 2027 vendordep)

| Resource | URL |
|----------|-----|
| Official Documentation | https://shenzhen-robotics-alliance.github.io/maple-sim/ |
| GitHub Repository | https://github.com/Shenzhen-Robotics-Alliance/maple-sim |
| GitHub Releases | https://github.com/Shenzhen-Robotics-Alliance/maple-sim/releases |
| README | https://github.com/Shenzhen-Robotics-Alliance/maple-sim/blob/main/README.md |
| Chief Delphi Thread | https://www.chiefdelphi.com/t/maple-sim-alpha-bringing-robot-simulations-to-the-next-level-with-physics-engines/473238 |

### dyn4j Physics Engine

| Resource | URL |
|----------|-----|
| Official Website | https://dyn4j.org/ |
| GitHub Repository | https://github.com/dyn4j/dyn4j |
| Getting Started | https://dyn4j.org/pages/getting-started.html |
| Advanced Documentation | https://dyn4j.org/pages/advanced.html |
| Javadoc (latest) | https://javadoc.io/doc/org.dyn4j/dyn4j/latest/index.html |

### AdvantageScope

| Resource | URL |
|----------|-----|
| Official Documentation | https://docs.advantagescope.org/ |
| What's New | https://docs.advantagescope.org/whats-new/ |
| 3D Field Visualization | https://docs.advantagescope.org/tab-reference/3d-field/ |
| 2D Field Visualization | https://docs.advantagescope.org/tab-reference/2d-field/ |
| Custom Assets | https://docs.advantagescope.org/more-features/custom-assets/ |
| Coordinate Systems | https://docs.advantagescope.org/more-features/coordinate-systems/ |
| GitHub Repository | https://github.com/Mechanical-Advantage/AdvantageScope |
| Releases | https://github.com/Mechanical-Advantage/AdvantageScope/releases |
| WPILib Integration | https://docs.wpilib.org/en/stable/docs/software/dashboards/advantagescope.html |

---

## FRC 2027 Game

Not released yet. Add the game manual, field drawings and WPILib game data links here after kickoff.

| Resource | URL |
|----------|-----|
| Official Game & Season Page | https://www.firstinspires.org/programs/frc/game-and-season |
| Season Materials (FIRST) | https://www.firstinspires.org/resources/library/frc/season-materials |

---

## Community Resources

| Resource | URL |
|----------|-----|
| Chief Delphi (FRC Forum) | https://www.chiefdelphi.com/ |
| FRC Discord | https://discord.gg/frc |
| The Blue Alliance | https://www.thebluealliance.com/ |
| Statbotics | https://www.statbotics.io/ |
| FRC Command-Based Best Practices | https://www.chiefdelphi.com/t/command-based-best-practices-for-2025-community-feedback/465602 |

---

## Version Summary

| Library | Version | Source |
|---------|---------|--------|
| GradleRIO (WPILib) | 2027.1-1.0-beta | `build.gradle` |
| Java | 25 | `build.gradle` |
| Gradle | 9.4.1 | `gradle/wrapper/gradle-wrapper.properties` |
| CTRE Phoenix 6 | 27.0.0-beta-1 | `vendordeps/Phoenix6-frc2027.1-1-beta-1.json` |
| PathPlannerLib | 2027.0.0-alpha-4.1 (no beta 1 build yet) | `vendordeps/PathplannerLibSystemCoreAlpha.json` |
| AdvantageKit | 27.0.0-beta-1 | `vendordeps/AdvantageKit.json` |
| photonlib (PhotonVision) | not added yet (`v2027.0.0-beta-1` is the beta 1 build) | |
| Commands V2 (WPILib) | 2027 | `vendordeps/CommandsV2.json` |
| MapleSim | source copy | `src/main/java/org/ironmaple/` |
| dyn4j | 5.0.2 | `build.gradle` |
| Spotless | 8.6.0 | `build.gradle` |
