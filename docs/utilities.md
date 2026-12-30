# Utilities

This document covers the reusable library classes in `frc.lib` and the utility classes in `frc.robot.util`.

## Library Classes (frc.lib)

These are general-purpose utilities that could be reused across FRC projects.

---

### TunableParameter

**File**: `frc/lib/TunableParameter.java`

Meant for live-tuning numeric values from the dashboard without redeploying: each parameter publishes a number, and `updateAll()` calls its callback when the value changes.

> **Not working on WPILib 2027.** `SmartDashboard` is gone, so its `putNumber`/`getNumber` calls are commented out, and `fetch()` reads a hardcoded `0.0`. If `updateAll()` were called (it's commented out in `Robot.robotPeriodic()`), every callback would get 0. The 2027 replacement is WPILib's Tunables API.

#### API

| Method / Constructor | Description |
|---------------------|-------------|
| `TunableParameter(String name, double initialValue, DoubleConsumer callback)` | Creates a tunable parameter and auto-registers it |
| `static updateAll()` | Polls all registered parameters for changes |

#### Internal Design

- All `TunableParameter` instances auto-register into a static `ArrayList<TunableParameter>`
- `updateAll()` iterates through every registered parameter and calls `fetch()`
- `fetch()` compares the current value to the cached one and fires the callback only when it changed
- The callback is NOT called on construction — only when the value changes at runtime

---

### PS5Controller

**File**: `frc/lib/PS5Controller.java`

A wrapper around WPILib's `Joystick` for a PS5 controller running through **DS4Windows as an emulated Xbox 360 controller** (so the Driver Station can send rumble). Fields keep the PlayStation names for the physical buttons but read the Xbox (XInput) indices the Driver Station sees.

> **TODO(2027):** the 2027 Driver Station uses a standard gamepad layout, so every button and axis needs checking on the real DS. DS4Windows may no longer be needed.

#### Available Inputs

**Joystick Axes** (all inverted so up/left = positive):
| Field | Type | Description |
|-------|------|-------------|
| `leftVerticalJoystick` | `DoubleSupplier` | Left stick Y (up = positive) |
| `leftHorizontalJoystick` | `DoubleSupplier` | Left stick X (left = positive) |
| `rightVerticalJoystick` | `DoubleSupplier` | Right stick Y (up = positive) |
| `rightHorizontalJoystick` | `DoubleSupplier` | Right stick X (left = positive) |

**Triggers** (analog axes, count as held past 50%):
| Field | Type | Description |
|-------|------|-------------|
| `leftTrigger` | `Trigger` | L2 trigger |
| `rightTrigger` | `Trigger` | R2 trigger |

**Bumpers:**
| Field | Type | Description |
|-------|------|-------------|
| `leftBumper` | `JoystickButton` | L1 bumper |
| `rightBumper` | `JoystickButton` | R1 bumper |

**Face Buttons** (DS4Windows maps by position):
| Field | Type | Xbox button |
|-------|------|-------------|
| `triangleButton` | `JoystickButton` | Y |
| `circleButton` | `JoystickButton` | B |
| `squareButton` | `JoystickButton` | X |
| `crossButton` | `JoystickButton` | A |

**D-Pad** (POV hat, compared with WPILib 2027's `POVDirection`):
| Field | Type | Direction |
|-------|------|-----------|
| `dUp` | `Trigger` | `POVDirection.UP` |
| `dRight` | `Trigger` | `POVDirection.RIGHT` |
| `dDown` | `Trigger` | `POVDirection.DOWN` |
| `dLeft` | `Trigger` | `POVDirection.LEFT` |

**Other:**
| Field | Type | Description |
|-------|------|-------------|
| `createButton` | `JoystickButton` | Create (Xbox View/Back) |
| `optionsButton` | `JoystickButton` | Options (Xbox Menu/Start) |
| `leftJoystickButton` | `JoystickButton` | L3 (left stick press) |
| `rightJoystickButton` | `JoystickButton` | R3 (right stick press) |

#### Rumble

`rumble(double strength)` and `rumble(DoubleSupplier strength)` return a command that rumbles the controller while it runs and stops on end (it also runs while disabled). WPILib 2027 dropped `RumbleType.kBothRumble`, so it sets the left and right motors separately.

#### Usage in ControlBoard

```java
PS5Controller driver = new PS5Controller(0);  // Port 0

// Button bindings
driver.circleButton.onTrue(
    new InstantCommand(() -> drive.setRobotRotationByAlliance()).ignoringDisable(true));
driver.rightBumper.whileTrue(new StartEndCommand(
    () -> preciseControl = true,
    () -> preciseControl = false
));

// Reading axes
double x = driver.leftVerticalJoystick.getAsDouble();
double y = driver.leftHorizontalJoystick.getAsDouble();
double rot = driver.rightHorizontalJoystick.getAsDouble();
```

#### Axis Inversion

All axes are negated (`-joystick.getRawAxis(...)`) because:
- WPILib's raw axis convention: pushing up returns negative, pushing left returns negative
- FRC convention (and this code): up/left should be positive
- This matches WPILib field coordinates: +X = forward, +Y = left

---

### CTREConfig

**File**: `frc/lib/CTREConfig.java`

A generic builder pattern for configuring and creating CTRE Phoenix 6 devices. Simplifies the boilerplate of creating a motor controller with a specific CAN ID, bus, and configuration.

#### Builder Pattern

```java
// Define configuration
CTREConfig<TalonFX, TalonFXConfiguration> motorConfig =
    new CTREConfig<>(TalonFXConfiguration::new)
        .withName("Example Motor")
        .withCanID(15)
        .withBus(Robot.gamepiecebus)
        .withOptimizeBus(true);

// Configure motor settings
TalonFXConfiguration config = motorConfig.config;
config.Slot0.kP = 0.5;
config.CurrentLimits.StatorCurrentLimit = 40;

// Create the device
TalonFX motor = motorConfig.createDevice(TalonFX::new);
```

#### What `createDevice()` Does

1. Creates the device using the supplied constructor (`TalonFX::new`)
2. Checks if the device is connected (the error message is commented out, so nothing is logged)
3. Applies the configuration via `CTREUtil.applyConfiguration()`
4. If `optimizeBus` is true AND the device is a TalonFX:
   - Sets position, velocity, voltage, stator current, supply current signals to 50Hz update rate
   - Calls `optimizeBusUtilization()` to reduce CAN traffic

#### Fields

| Field | Type | Default | Description |
|-------|------|---------|-------------|
| `name` | `String` | `"UNNAMED"` | Human-readable device name |
| `canID` | `int` | `0` | CAN bus ID |
| `canbus` | `CANBus` | `Robot.gamepiecebus` | Which CAN bus the device is on |
| `config` | `Config` | Supplier result | Device-specific configuration object |
| `optimizeBus` | `boolean` | `true` | Whether to optimize CAN bus utilization |

#### DeviceSupplier Interface

```java
public interface DeviceSupplier<Device> {
    Device get(int canID, CANBus canbus);
}
```

Usage: `motorConfig.createDevice(TalonFX::new)` — TalonFX's constructor matches this signature.

---

### CTREUtil

**File**: `frc/lib/CTREUtil.java`

Static utility methods for CTRE Phoenix 6 error handling. CTRE API calls return `StatusCode` values that can indicate transient failures — these utilities retry operations to improve reliability.

#### Methods

| Method | Description |
|--------|-------------|
| `tryUntilOK(Supplier<StatusCode>, int deviceId)` | Retries a CTRE operation up to 10 times until it returns `StatusCode.OK`. Reports an error via `DriverStationErrors` if all retries fail. |
| `applyConfiguration(TalonFX, TalonFXConfiguration)` | Applies a TalonFX configuration with retry logic |
| `applyConfiguration(CANrange, CANrangeConfiguration)` | Applies a CANrange configuration with retry logic |
| `applyConfiguration(CANcoder, CANcoderConfiguration)` | Applies a CANcoder configuration with retry logic |
| `applyConfiguration(CANdle, CANdleConfiguration)` | Applies a CANdle configuration with retry logic |
| `applyConfiguration(ParentDevice, ParentConfiguration)` | Generic version that dispatches to the correct typed method |
| `refreshConfiguration(TalonFX, TalonFXConfiguration)` | Reads current motor configuration with retry logic |

#### Error Handling

```java
// Retries up to 10 times
public static StatusCode tryUntilOK(Supplier<StatusCode> function, int deviceId) {
    for (int i = 0; i < 10; i++) {
        StatusCode code = function.get();
        if (code == StatusCode.OK) return code;
    }
    DriverStationErrors.reportError("Error calling " + function + " on ctre device id " + deviceId + ": " + statusCode, true);
    return statusCode;
}
```

#### Why This Exists

CTRE Phoenix 6 API calls communicate over CAN bus, which can experience transient failures (bus congestion, device booting up, etc.). Without retry logic, a single CAN frame drop during initialization could leave a motor unconfigured. These utilities ensure reliable device setup.

---

## Robot Utility Classes (frc.robot.util)

### ControlBoard

**File**: `frc/robot/util/ControlBoard.java`

The central hub for all controller input and command bindings. Manages two PS5 controllers (driver and operator) and creates the default drive command.

#### Lazy Initialization

The `ControlBoard` uses lazy initialization for controllers:
1. Constructor calls `tryInit()` immediately
2. `Robot.driverStationConnected()` calls `tryInit()` again
3. `tryInit()` only creates controllers if they're `null`

This handles the case where the Driver Station hasn't connected yet when the robot boots.

#### Controller Ports

| Role | Port | PS5Controller Field |
|------|------|-------------------|
| Driver | 0 | `driver` |
| Operator | 1 | `operator` |

#### Driver Bindings

| Button | Action |
|--------|--------|
| Left stick | Translation (forward/backward, left/right) |
| Right stick X | Rotation (squared) |
| Right bumper (hold) | Precise control mode (20% speed, 30% rotation) |
| Circle | Reset pose to (0, 0) facing away from our alliance wall |
| Create (hold) | Logs a `Timestamp` marker (works while disabled) |

The driver's controller also rumbles when `SwerveSubsystem` detects a collision during teleop.

#### Operator Bindings

| Button | Action |
|--------|--------|
| Create (hold) | Logs a `Timestamp` marker (works while disabled) |

The 2026 mechanism bindings, auto-aim and trench axis-align were deleted with the 2026 game code.

#### Drive Request Configuration

```java
SwerveRequest.FieldCentric driveRequest = new SwerveRequest.FieldCentric()
    .withDeadband(maxSpeed * 0.05)                    // 5% translation deadband
    .withRotationalDeadband(maxAngularSpeed * 0.1)    // 10% rotation deadband
    .withDriveRequestType(OpenLoopVoltage)             // Open-loop drive
    .withSteerRequestType(Position)                    // Closed-loop steer
    .withDesaturateWheelVelocities(true)               // Prevent wheel velocity saturation
    .withForwardPerspective(OperatorPerspective);      // Alliance-aware
```

#### Speed Scaling

```java
velocityX = maxSpeed * x * scale
velocityY = maxSpeed * y * scale
rotationalRate = maxAngularSpeed * rot^2 * rotScale  // Squared (sign kept) for sensitivity

// Precise mode: 20% translation, 30% rotation
scale = preciseControl ? 0.2 : 1.0
rotScale = preciseControl ? 0.30 : 1.0
```

---

### Dashboard

**File**: `frc/robot/util/Dashboard.java`

The one place for dashboard (Elastic) values, because WPILib 2027 removed `SmartDashboard`. Never call `SmartDashboard` directly.

| Method | Publishes to |
|--------|--------------|
| `putNumber(key, value)` | `/SmartDashboard/<key>` (raw NetworkTables) |
| `putBoolean(key, value)` | `/SmartDashboard/<key>` |
| `putString(key, value)` | `/SmartDashboard/<key>` |
| `putField(key, Field2d)` | `/Telemetry/<key>` (2027 Telemetry API) |

Publishers are cached per key in `ConcurrentHashMap`s, because the maple-sim code calls `Dashboard` from the 200Hz sim thread. The plan is to move every method to the Telemetry API, which changes the default keys to `/Telemetry/...`; see the class Javadoc and `UPGRADE_2027.md` for the two options.

---

### FieldConstants

**File**: `frc/robot/util/FieldConstants.java`

Empty for now. The 2026 game elements and field size were removed, and the 2027 field hasn't been added yet. The class Javadoc keeps the WPILib coordinate convention. See [Field Constants Documentation](field-constants.md).

---

### Constants

**File**: `frc/robot/util/Constants.java`

Holds the CAN IDs (`IDConstants`). Right now it only has the swerve drive, steer and encoder IDs, and **they are all placeholders (0)** until the 2027 robot's IDs are set. `TunerConstants` reads them. `VisionConstants` is empty. (`frc.robot.Constants` is a separate, unused WPILib stub.)
