package frc.robot.util;

import com.ctre.phoenix6.swerve.SwerveModule;
import com.ctre.phoenix6.swerve.SwerveRequest;
import frc.lib.PS5Controller;
import frc.robot.subsystems.drive.SwerveConstants;
import frc.robot.subsystems.drive.SwerveSubsystem;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.InstantCommand;
import org.wpilib.command2.StartEndCommand;
import org.wpilib.command2.button.Trigger;
import org.wpilib.driverstation.RobotState;

public class ControlBoard {
  private static ControlBoard instance;

  /* Controllers */
  private PS5Controller driver = null;
  private PS5Controller operator = null;
  private SwerveSubsystem drive = SwerveSubsystem.getInstance();
  private boolean preciseControl = false;
  private final SwerveRequest.SwerveDriveBrake xLockRequest = new SwerveRequest.SwerveDriveBrake();

  public boolean isBlue = false;

  private enum ControllerPreset {
    DRIVER(0),
    OPERATOR(1);

    private final int port;

    ControllerPreset(int port) {
      this.port = port;
    }

    public int port() {
      return port;
    }
  }

  private final SwerveRequest.FieldCentric driveRequest =
      new SwerveRequest.FieldCentric()
          .withDeadband(SwerveConstants.maxSpeed * 0.05)
          .withRotationalDeadband(SwerveConstants.maxAngularSpeed * 0.1)
          .withDriveRequestType(SwerveModule.DriveRequestType.OpenLoopVoltage)
          .withSteerRequestType(SwerveModule.SteerRequestType.Position)
          .withDesaturateWheelVelocities(true)
          .withForwardPerspective(SwerveRequest.ForwardPerspectiveValue.OperatorPerspective);

  private ControlBoard() {
    // DriverStation.silenceJoystickConnectionWarning was removed in WPILib 2027.
    tryInit();
  }

  public void tryInit() {
    if (driver == null) {
      driver = new PS5Controller(ControllerPreset.DRIVER.port());
      configureBindings(ControllerPreset.DRIVER, driver);

      drive.setDefaultCommand(drive.applyRequest(this::getDriverRequest));
      System.out.println("Driver Initialized");
    }

    if (operator == null) {
      operator = new PS5Controller(ControllerPreset.OPERATOR.port());
      configureBindings(ControllerPreset.OPERATOR, operator);
      System.out.println("Operator Initialized");
    }
  }

  /** Called every loop from Robot.robotPeriodic() to publish driver-facing dashboard values. */
  public void displayUI() {}

  public static ControlBoard getInstance() {
    if (instance == null) instance = new ControlBoard();
    return instance;
  }

  private void configureBindings(ControllerPreset preset, PS5Controller controller) {
    switch (preset) {
      case DRIVER -> configureDriverBindings(controller);
      case OPERATOR -> configureOperatorBindings(controller);
      default -> throw new IllegalStateException("Unexpected value: " + preset);
    }
  }

  /* Driver bindings */
  private void configureDriverBindings(PS5Controller controller) {

    controller.circleButton.onTrue(
        new InstantCommand(() -> drive.setRobotRotationByAlliance()).ignoringDisable(true));

    controller
        .rightBumper
        .and(RobotState::isTeleopEnabled)
        .whileTrue(
            new StartEndCommand(() -> preciseControl = true, () -> preciseControl = false)
                .withName("Precise Control Toggle")); // Fight me owen

    controller.createButton.whileTrue(
        new StartEndCommand(
                () -> Logger.recordOutput("Timestamp", true),
                () -> Logger.recordOutput("Timestamp", false))
            .ignoringDisable(true));

    controller
        .crossButton
        .and(RobotState::isTeleopEnabled)
        .whileTrue(drive.applyRequest(() -> xLockRequest).until(() -> driveSticksMoved()));

    /* Haptics */
    new Trigger(drive::hasCollided)
        .and(RobotState::isTeleopEnabled)
        .onTrue(controller.rumble(drive::collisionType).withTimeout(0.3));

    configureSharedHaptics(controller);
  }

  /* Haptics used by both driver and operator */
  private void configureSharedHaptics(PS5Controller controller) {}

  /* Operator bindings */
  private void configureOperatorBindings(PS5Controller controller) {
    controller.createButton.whileTrue(
        new StartEndCommand(
                () -> Logger.recordOutput("Timestamp", true),
                () -> Logger.recordOutput("Timestamp", false))
            .ignoringDisable(true));
  }

  public SwerveRequest getDriverRequest() {
    if (driver == null) return null;

    double scale = preciseControl ? 0.2 : 1.0;
    double rotScale = preciseControl ? 0.30 : 1.0;

    double rawStickRot = driver.rightHorizontalJoystick.getAsDouble();
    double rot =
        rotScale
            * SwerveConstants.maxAngularSpeed
            * (Math.copySign(rawStickRot * rawStickRot, rawStickRot));

    double x = driver.leftVerticalJoystick.getAsDouble();
    double y = driver.leftHorizontalJoystick.getAsDouble();
    return driveRequest
        .withVelocityX(SwerveConstants.maxSpeed * x * scale)
        .withVelocityY(SwerveConstants.maxSpeed * y * scale)
        .withRotationalRate(rot);
  }

  public boolean driveSticksMoved() {
    double scale = preciseControl ? 0.2 : 1.0;
    double rotScale = preciseControl ? 0.30 : 1.0;

    double translationThreshold = 0.05 / scale;
    double rotationThreshold = Math.sqrt(0.10 / rotScale);

    if (Math.hypot(
                driver.leftHorizontalJoystick.getAsDouble(),
                driver.leftVerticalJoystick.getAsDouble())
            > translationThreshold
        || Math.abs(driver.rightHorizontalJoystick.getAsDouble()) > rotationThreshold) {
      return true;
    }
    return false;
  }
}
