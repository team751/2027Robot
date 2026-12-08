// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import com.pathplanner.lib.auto.AutoBuilder;
import org.littletonrobotics.junction.networktables.LoggedNetworkChooser;
import org.wpilib.command2.Command;

// import com.pathplanner.lib.auto.NamedCommands;
// import org.wpilib.command2.InstantCommand;
// import org.wpilib.command2.ParallelCommandGroup;
// import org.wpilib.command2.RunCommand;
// import org.wpilib.command2.SequentialCommandGroup;

public class RobotContainer {
  private final LoggedNetworkChooser<Command> autoChooser;

  public RobotContainer() {
    // WPILib 2027 replaced SendableChooser with Selectable. PathPlanner 2027's
    // AutoBuilder.buildAutoChooser() returns a Selectable<Command>, and AdvantageKit 27's
    // LoggedNetworkChooser (which replaced LoggedDashboardChooser) wraps it, so the selected auto
    // is still recorded to the log. TODO(2027): check how the chooser shows up in Elastic; alpha
    // 8's
    // Selectable compatibility shim is planned to be removed before kickoff.
    autoChooser = new LoggedNetworkChooser<>("Auto Chooser", AutoBuilder.buildAutoChooser());

    configureBindings();
    // DriverStation.silenceJoystickConnectionWarning was removed in WPILib 2027.
  }

  private void configureBindings() {}

  public Command getAutonomousCommand() {
    return autoChooser.get();
  }
}
