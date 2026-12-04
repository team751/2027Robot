package frc.lib;

import java.util.function.DoubleSupplier;
import org.wpilib.command2.Command;
import org.wpilib.command2.Commands;
import org.wpilib.command2.button.JoystickButton;
import org.wpilib.command2.button.Trigger;
import org.wpilib.driverstation.GenericHID.RumbleType;
import org.wpilib.driverstation.Joystick;
import org.wpilib.driverstation.POVDirection;
import org.wpilib.driverstation.XboxController.Axis;
import org.wpilib.driverstation.XboxController.Button;

/**
 * PS5 controller running through DS4Windows as an emulated Xbox 360 controller (so the Driver
 * Station can send rumble). Fields keep PlayStation names for the physical buttons, but read the
 * Xbox (XInput) indices that the Driver Station actually sees.
 */
public class PS5Controller {
  /* How far a trigger has to be pressed to count as held */
  private static final double TRIGGER_THRESHOLD = 0.5;

  /* Axes */
  public final DoubleSupplier leftVerticalJoystick;
  public final DoubleSupplier leftHorizontalJoystick;
  public final DoubleSupplier rightHorizontalJoystick;
  public final DoubleSupplier rightVerticalJoystick;

  /* Controllers */
  public final Joystick joystick;

  /* Triggers */
  public final Trigger leftTrigger;
  public final Trigger rightTrigger;

  /* Joystick Buttons */
  public final JoystickButton leftJoystickButton;
  public final JoystickButton rightJoystickButton;

  /* Bumpers */
  public final JoystickButton leftBumper;
  public final JoystickButton rightBumper;

  /* Buttons */
  public final JoystickButton triangleButton;
  public final JoystickButton circleButton;
  public final JoystickButton squareButton;
  public final JoystickButton crossButton;

  /* D-Pad */
  public final Trigger dUp;
  public final Trigger dRight;
  public final Trigger dDown;
  public final Trigger dLeft;

  /* Center buttons (DS4Windows: Create -> Back/View, Options -> Start/Menu).
   * TODO(2027): the 2027 Driver Station uses a standard gamepad layout, so check every PS5 button
   * and axis on the real DS; DS4Windows may no longer be needed. */
  public final JoystickButton createButton;
  public final JoystickButton optionsButton;

  public PS5Controller(int port) {
    joystick = new Joystick(port);

    leftVerticalJoystick = () -> -joystick.getRawAxis(Axis.LEFT_Y.value);
    leftHorizontalJoystick = () -> -joystick.getRawAxis(Axis.LEFT_X.value);
    rightHorizontalJoystick = () -> -joystick.getRawAxis(Axis.RIGHT_X.value);
    rightVerticalJoystick = () -> -joystick.getRawAxis(Axis.RIGHT_Y.value);

    // Xbox triggers are analog axes (0 to 1), not buttons
    leftTrigger =
        new Trigger(() -> joystick.getRawAxis(Axis.LEFT_TRIGGER.value) > TRIGGER_THRESHOLD);
    rightTrigger =
        new Trigger(() -> joystick.getRawAxis(Axis.RIGHT_TRIGGER.value) > TRIGGER_THRESHOLD);

    leftBumper = new JoystickButton(joystick, Button.LEFT_BUMPER.value);
    rightBumper = new JoystickButton(joystick, Button.RIGHT_BUMPER.value);

    leftJoystickButton = new JoystickButton(joystick, Button.LEFT_STICK.value);
    rightJoystickButton = new JoystickButton(joystick, Button.RIGHT_STICK.value);

    // DS4Windows maps by position: Cross -> A, Circle -> B, Square -> X, Triangle -> Y
    triangleButton = new JoystickButton(joystick, Button.Y.value);
    circleButton = new JoystickButton(joystick, Button.B.value);
    squareButton = new JoystickButton(joystick, Button.X.value);
    crossButton = new JoystickButton(joystick, Button.A.value);

    dUp = new Trigger(() -> joystick.getPOV() == POVDirection.UP);
    dRight = new Trigger(() -> joystick.getPOV() == POVDirection.RIGHT);
    dDown = new Trigger(() -> joystick.getPOV() == POVDirection.DOWN);
    dLeft = new Trigger(() -> joystick.getPOV() == POVDirection.LEFT);

    createButton = new JoystickButton(joystick, Button.VIEW.value);
    optionsButton = new JoystickButton(joystick, Button.MENU.value);
  }

  private void setRumble(double strength) {
    joystick.getHID().setRumble(RumbleType.LEFT_RUMBLE, strength);
    joystick.getHID().setRumble(RumbleType.RIGHT_RUMBLE, strength);
  }

  /**
   * Rumbles the controller while the returned command is running, then stops it on end.
   *
   * @param strength 0.0 to 1.0
   */
  public Command rumble(double strength) {
    return rumble(() -> strength);
  }

  /**
   * Rumbles the controller while the returned command is running, then stops it on end. The
   * strength is read when the command starts, not when it is created.
   *
   * @param strength 0.0 to 1.0
   */
  public Command rumble(DoubleSupplier strength) {
    // WPILib 2027 dropped RumbleType.kBothRumble, so set the left and right motors separately.
    return Commands.startEnd(() -> setRumble(strength.getAsDouble()), () -> setRumble(0.0))
        .ignoringDisable(true)
        .withName("Rumble");
  }

  public double getRightTrigger() {
    return 0.0;
  }
}
