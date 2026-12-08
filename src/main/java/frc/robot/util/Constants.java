package frc.robot.util;

/* Motor ID System:
 * Swerve modules are ID'd by corner in tens: Front Left 10s, Front Right 20s, Back Right 30s, Back
 * Left 40s (drive, steer, CANcoder = x0, x1, x2). The swerve IDs below are placeholders (0) until
 * the 2027 robot's IDs are set.
 *
 * Every other motor is ID'd based on how close it is to each swerve module (if its in the middle,
 * then based on the very back of the motor) and how high it is on the robot (higher on the robot =
 * lower number).
 */

public class Constants {
  public static class IDConstants {
    // Swerve Motor ID's
    // Front Left
    public static final int frontLeftDriveID = 0;
    public static final int frontLeftSteerID = 0;
    public static final int frontLeftEncoderID = 0;

    // Front Right
    public static final int frontRightDriveID = 0;
    public static final int frontRightSteerID = 0;
    public static final int frontRightEncoderID = 0;

    // Back Left
    public static final int backLeftDriveID = 0;
    public static final int backLeftSteerID = 0;
    public static final int backLeftEncoderID = 0;

    // Back Right
    public static final int backRightDriveID = 0;
    public static final int backRightSteerID = 0;
    public static final int backRightEncoderID = 0;
  }

  public static class VisionConstants {}
}
