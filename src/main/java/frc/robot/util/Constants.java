package frc.robot.util;

/* Motor ID System:
 * Swerve motors are ID'd 0-2, 10-40 (10, 11, 12 or 30,31,32), starting from the Front Left and going clockwise around
 *
 * Every other motor is ID'd based on how close it is to each swerve module (if its in the middle, then based on the very back of the motor)
 * and how high it is on the robot (higher on the robot = lower number)
 *
 * For example, the main intake motor is on the front right of the robot, so it is closest to the front right of the robot. Despite being one of the
 * lowest motors on the robot, it is ID 23 because it is the only motor on the front right portion of the robot.
 *
 * The right transfer motor is ID 35 because it is on the back right of the robot. But there are two other motors (shooter motors) that are higher
 * than it, so it has a higher ID than those ones.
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
