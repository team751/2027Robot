# Field Constants

This document describes how the field is represented in code.

## Overview

`FieldConstants.java` (`frc/robot/util/`) is **empty for now**. The 2026 REBUILT game elements (hubs, bumps, trenches, towers, depots, outposts), the field length and width, and the 2026 AprilTag layout JSONs were all deleted. Add the 2027 field elements here once the game and field drawings are released.

The class Javadoc keeps the coordinate convention, which doesn't change between seasons.

## Coordinate System

All coordinates use the **WPILib field coordinate system** (Blue alliance origin, meters):

```
                    RED ALLIANCE WALL
    ┌─────────────────────────────────────────┐
    │                                         │  ↑
    │              field length               │  │ +Y (left from Blue wall)
    │         ◄────────────────►              │  │
    │                                         │  │ field width
    │                                         │  │
    ├─────────────────────────────────────────┤  │
    │            BLUE ALLIANCE WALL           │  │
    └─────────────────(0,0)──────────────────┘  +X (toward Red) →
```

- Origin (0, 0) at the bottom-right corner of the BLUE alliance wall
- +X toward the RED wall
- +Y to the left (from the BLUE driver's perspective)

## Field Dimensions

Not defined yet. The 2026 field was 16.540988 m × 8.052 m; the 2027 values go in `FieldConstants` once the field is published. The auto mirroring formulas in `.claude/CLAUDE.md` use the field length and width.

## AprilTag Layout

There are no AprilTag layout files in `src/main/deploy/` right now (the 2026 ones were deleted). Add the 2027 layout once it's published, for the PhotonVision rewrite of vision (see [Vision & Odometry](vision-and-odometry.md)).

## In Simulation

The 2026 `Arena2026Rebuilt` simulation arena was removed; maple-sim's 2027 arena will replace it.
