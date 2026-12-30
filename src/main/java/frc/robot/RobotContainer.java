// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import com.pathplanner.lib.auto.AutoBuilder;
import org.wpilib.command2.Command;
import org.wpilib.tunable.Selectable;
import org.wpilib.tunable.Tunables;

public class RobotContainer {
  private final Selectable<Command> autoChooser;

  public RobotContainer() {
    // WPILib 2027 replaced SendableChooser with Selectable, and PathPlanner 2027's
    // AutoBuilder.buildAutoChooser() returns one. AdvantageKit 27 removed LoggedNetworkChooser:
    // it now logs and replays every published Tunable on its own (under TunableInputs/), so the
    // chooser is published straight through WPILib's Tunables API.
    // TODO(2027): it now shows up in NetworkTables at /Tunables/Auto Chooser, so point the Elastic
    // tile there, and check how Elastic shows it once alpha 8's Selectable shim is removed.
    autoChooser = AutoBuilder.buildAutoChooser();
    Tunables.publish("Auto Chooser", autoChooser);

    configureBindings();
    // DriverStation.silenceJoystickConnectionWarning was removed in WPILib 2027.
  }

  private void configureBindings() {}

  public Command getAutonomousCommand() {
    return autoChooser.getSelected();
  }
}
