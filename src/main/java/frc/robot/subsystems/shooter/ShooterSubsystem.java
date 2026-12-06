package frc.robot.subsystems.shooter;

import com.ctre.phoenix6.controls.Follower;
import com.ctre.phoenix6.controls.VelocityVoltage;
import com.ctre.phoenix6.controls.VoltageOut;
import com.ctre.phoenix6.hardware.TalonFX;
import com.ctre.phoenix6.signals.MotorAlignmentValue;
import frc.robot.subsystems.drive.SwerveSubsystem;
import frc.robot.util.FieldConstants;
import org.littletonrobotics.junction.Logger;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.math.geometry.Pose2d;

public class ShooterSubsystem extends SubsystemBase {
  private static ShooterSubsystem instance;

  // Motors
  private final TalonFX flywheelMotor =
      ShooterConstants.flywheelMotorConfig.createDevice(TalonFX::new);
  private final VelocityVoltage flywheelControl = new VelocityVoltage(0);

  private final TalonFX followMotor = ShooterConstants.followMotorConfig.createDevice(TalonFX::new);
  private final Follower followControl =
      new Follower(ShooterConstants.flywheelMotorConfig.canID, MotorAlignmentValue.Opposed);

  private final TalonFX shooterTransferMotor =
      ShooterConstants.transferMotorConfig.createDevice(TalonFX::new);
  // private final Follower shooterTransferControl = new
  // Follower(ShooterConstants.flywheelMotorConfig.canID, MotorAlignmentValue.Aligned);
  private final VoltageOut shooterTransferControl = new VoltageOut(0);

  private double targetRPS;
  public Boolean isAuto = false;

  /* State Machine Logic */
  private enum ShooterState {
    IDLE,
    AASHOOT,
    REVERSE,
    SHOOT
  }

  private ShooterState state = ShooterState.IDLE;

  public static ShooterSubsystem getInstance() {
    if (instance == null) instance = new ShooterSubsystem();
    return instance;
  }

  private ShooterSubsystem() {
    flywheelMotor.setControl(flywheelControl);
    followMotor.setControl(followControl);
    shooterTransferMotor.setControl(shooterTransferControl);

    setShooterMotor(0);
  }

  @Override
  public void periodic() {
    switch (state) {
      case IDLE -> {
        // Stop the feed immediately; don't wait for the flywheel to spin down
        setShooterMotor(0);
        setTransferMotor(0);
      }
      case AASHOOT ->
          setShooterSpeed(ShooterConstants.flywheelSpeed, ShooterConstants.transferVoltage);
      case REVERSE -> setTransferMotor(ShooterConstants.transferSpitVoltage);
      case SHOOT -> setShooterSpeed(calculateShooterSpeed(), ShooterConstants.transferVoltage);
    }

    Logger.recordOutput("Shooter/State", state);
    Logger.recordOutput("Shooter/TargetRPS", targetRPS);
    Logger.recordOutput("Shooter/ActualRPS", flywheelMotor.getVelocity().getValueAsDouble());
    Logger.recordOutput(
        "Shooter/FlywheelError", targetRPS - flywheelMotor.getVelocity().getValueAsDouble());
    Logger.recordOutput(
        "Shooter/FlywheelCurrent", flywheelMotor.getStatorCurrent().getValueAsDouble());
    Logger.recordOutput("Shooter/FollowCurrent", followMotor.getStatorCurrent().getValueAsDouble());
    Logger.recordOutput("Shooter/DistanceFromHubCM", getRobotDistanceFromHub());
    Logger.recordOutput("Shooter/CanShoot", canShoot());
    Logger.recordOutput("Shooter/CalculatedSpeed", calculateShooterSpeed());
    Logger.recordOutput("Shooter/IsAuto", isAuto);
  }

  /** Runs just the main flywheel motor */
  private void setShooterMotor(double flywheelVelocity) {
    flywheelMotor.setControl(flywheelControl.withVelocity(flywheelVelocity));
    targetRPS = flywheelVelocity;
  }

  /** Runs just the transfer motor on shooter */
  // TODO: change to private, made public for testing stuff
  public void setTransferMotor(double transferVoltage) {
    shooterTransferMotor.setControl(shooterTransferControl.withOutput(transferVoltage));
  }

  /** Runs both the main shooter motor and transfer motor */
  private void setShooterSpeed(double flywheelVelocity, double transferVoltage) {
    flywheelMotor.setControl(flywheelControl.withVelocity(flywheelVelocity));
    targetRPS = flywheelVelocity;
    if (Math.abs(flywheelVelocity - flywheelMotor.getVelocity().getValueAsDouble())
            < flywheelVelocity * (5.0 / 100.0)
        || isAuto) {
      shooterTransferMotor.setControl(shooterTransferControl.withOutput(transferVoltage));
    }
  }

  private double getRobotDistanceFromHub() {
    SwerveSubsystem swerve = SwerveSubsystem.getInstance();
    Pose2d hubPose = FieldConstants.getAllianceHub();
    Pose2d robotPose = swerve.getPose();
    return 100 * Math.hypot(hubPose.getX() - robotPose.getX(), hubPose.getY() - robotPose.getY());
  }

  private boolean canShoot() {
    double distanceCM = getRobotDistanceFromHub();
    return distanceCM >= ShooterConstants.minShootingDistance
        && distanceCM <= ShooterConstants.maxShootingDistance;
  }

  private double calculateShooterSpeed() {
    if (!canShoot()) {
      return ShooterConstants.flywheelSpeed;
    }

    double distanceCM = getRobotDistanceFromHub();
    return ((distanceCM - ShooterConstants.shooterDistanceCurveYIntercept)
            / ShooterConstants.shooterDistanceCurveSlope)
        - 1.7;
  }

  /** True when the shooter is shooting and the flywheel is within 5% of its target speed. */
  public boolean isAtSpeed() {
    double target;
    switch (state) {
      case SHOOT -> target = calculateShooterSpeed();
      case AASHOOT -> target = ShooterConstants.flywheelSpeed;
      default -> {
        return false;
      }
    }
    return Math.abs(target - flywheelMotor.getVelocity().getValueAsDouble()) < target * 0.05;
  }

  public void requestIdle() {
    state = ShooterState.IDLE;
  }

  public void requestAutoAimlessShoot() {
    state = ShooterState.AASHOOT;
  }

  public void requestShoot() {
    state = ShooterState.SHOOT;
  }

  public void requestSpit() {
    state = ShooterState.REVERSE;
  }
}
