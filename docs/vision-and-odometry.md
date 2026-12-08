# Vision & Odometry

This document covers how the robot knows where it is on the field: wheel odometry, AprilTag vision, and how `Odometry.java` fuses them.

> **Vision is being rewritten.** The Limelight code (`LimelightSubsystem`, `LimelightConstants`, `LimelightHelpers`) and the `PhotonvisionConstants` stub were deleted, and there is no vision subsystem right now. Vision is moving to **PhotonVision** once it has a 2027 vendordep. `Odometry.java` is marked WIP and still contains the old Limelight fusion code, so **the build fails** until it's rewritten. The fusion design below is what that code does, and what the rewrite is expected to keep.

## How the Robot Knows Where It Is

The robot determines its position on the field using two complementary systems:

### 1. Wheel Odometry (Dead Reckoning)

The swerve drive measures every rotation of its wheels and uses kinematics to estimate how far the robot has moved. This is handled internally by CTRE's `SwerveDrivetrain` class.

**Pros**: Always available, very high update rate (250Hz on CAN FD)
**Cons**: Drifts over time due to wheel slip, collisions, and encoder error

### 2. Vision (AprilTag Localization)

Cameras detect [AprilTags](https://docs.wpilib.org/en/stable/docs/software/vision-processing/apriltag/apriltag-intro.html) placed around the field. Each AprilTag has a known position on the field, so the robot can work out its own position from where the tags appear in the image.

**Pros**: Provides absolute position (no drift), corrects accumulated wheel odometry error
**Cons**: Only available when AprilTags are visible, lower update rate, susceptible to lighting issues

There are no AprilTag layout files in the repo right now (the 2026 ones were deleted). The 2027 layout is needed once the field is published.

### 3. Sensor Fusion

`Odometry.java` combines both systems: wheel odometry provides continuous tracking, and vision measurements periodically correct the estimate. This is done via `SwerveSubsystem.addVisionMeasurement()`, which feeds CTRE's built-in pose estimator.

**Important**: Only the **translation** (x, y) from vision is used. The **heading** (rotation) always comes from the Pigeon 2 gyro, which is more reliable than vision-derived heading.

## Odometry.java

**File**: `frc/robot/subsystems/drive/Odometry.java`

A singleton `SubsystemBase`, created in the `Robot()` constructor so vision logs from boot. It reads two cameras (front and side) every loop.

### What It Does Every Periodic Cycle

1. Reads each camera's pose estimate once.
2. Logs each camera's raw pose (or an empty array when it sees no tags, so AdvantageScope clears the old pose).
3. Updates the "seconds without vision" timer (`getSecondsWithoutVision()`).
4. Rejects all vision this loop if the robot is spinning faster than a set yaw rate.
5. For each valid estimate, calls `drive.addVisionMeasurement()` with:
   - the vision **translation** and the gyro **heading**
   - a timestamp on the CTRE clock (`Utils.getCurrentTimeSeconds()` minus the pipeline latency). CTRE's odometry buffer uses this clock, not FPGA time.
   - standard deviations scaled by the average tag distance, and lowered further when more than one tag is seen
6. Tracks a per-camera "stable" counter: it goes up while vision agrees with odometry (within a set distance) and resets when it doesn't.
7. Logs the fused pose and stability flags, and updates the `Field2d`.

A valid estimate has at least one tag and isn't at (0, 0).

### Key Design Decision: Vision Translation Only

```java
new Pose2d(estimate.pose.getX(), estimate.pose.getY(), drive.getPose().getRotation())
```

This uses the **translation (x, y) from vision** but keeps the **rotation from the gyro**, because:
- The Pigeon 2 gyro provides very accurate heading
- Vision-derived heading can be noisy, especially with single-tag views
- Using gyro heading prevents the robot from "spinning" its estimated heading when AprilTags are partially visible

### Tuning Constants

The thresholds came from the deleted `LimelightConstants` and need a new home in the PhotonVision rewrite: the per-camera base standard deviations, the multi-tag factor, the maximum yaw rate for accepting vision, and the stability count and distance.

### Telemetry

| Key | Where | Value |
|-----|-------|-------|
| `Vision/Front/*`, `Vision/Side/*` | AdvantageKit + Dashboard | Raw pose, tag count, average tag distance, latency |
| `Vision/Seconds Lost` | Dashboard | Seconds since either camera had a valid estimate |
| `Odometry/VisionRejected` | AdvantageKit + Dashboard | Vision ignored this loop (spinning too fast) |
| `Odometry/Robot` | AdvantageKit | Fused robot pose |
| `Odometry/PoseStable`, `FrontStable`, `SideStable` | AdvantageKit + Dashboard | Whether vision agrees with odometry |
| `Field` | Dashboard (`/Telemetry/Field`) | Field2d visualization data |

## Vision Resources

- [PhotonVision Docs](https://docs.photonvision.org/)
- [WPILib AprilTag Introduction](https://docs.wpilib.org/en/stable/docs/software/vision-processing/apriltag/apriltag-intro.html)
- [WPILib Pose Estimators](https://docs.wpilib.org/en/stable/docs/software/advanced-controls/state-space/state-space-pose-estimators.html)
