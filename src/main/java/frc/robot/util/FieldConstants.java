package frc.robot.util;

import frc.robot.subsystems.vision.PhotonVisionConstants;

/**
 * Field element positions and dimensions. Empty until the 2027 game and field are released.
 *
 * <p>All coordinates use the WPILib field coordinate system (meters):
 *
 * <ul>
 *   <li>Origin (0, 0) at the bottom-right corner of the BLUE alliance wall
 *   <li>+X toward the RED wall
 *   <li>+Y to the left (from BLUE driver perspective)
 * </ul>
 */
public class FieldConstants {
    public static final double FIELD_LENGTH = PhotonVisionConstants.FIELD_LAYOUT.getFieldLength();
    public static final double FIELD_WIDTH = PhotonVisionConstants.FIELD_LAYOUT.getFieldWidth();
}
