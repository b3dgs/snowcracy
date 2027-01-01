/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.snowcracy.resort;

import java.util.List;

import com.b3dgs.snowcracy.resort.Design.LiftLink;
import com.b3dgs.snowcracy.resort.Design.RunLink;
import com.b3dgs.snowcracy.terrain.Area;

/**
 * The lifts and runs of the mountains made by hand.
 */
final class Designs
{
    // CHECKSTYLE OFF: MagicNumber (the places of the stations, in sides of the area)

    /**
     * Get the lifts and runs of a mountain.
     * 
     * @param area The mountain.
     * @return The lifts and runs, <code>null</code> when chance makes them.
     */
    static Design get(Area area)
    {
        return switch (area)
        {
            case RANDOM -> null;
            case HILLS -> createHills();
            case BOWL -> createBowl();
            case CONE -> createCone();
            case NEEDLES -> createNeedles();
            case BALCONY -> createBalcony();
        };
    }

    /**
     * Two round summits over a forest, for families.
     * 
     * @return The lifts and runs.
     */
    private static Design createHills()
    {
        return new Design("area.hills",
                          List.of(new Place(0.47, 0.215),
                                  new Place(0.532, 0.487),
                                  new Place(0.273, 0.429),
                                  new Place(0.35, 0.751),
                                  new Place(0.597, 0.375),
                                  new Place(0.612, 0.742),
                                  new Place(0.224, 0.403),
                                  new Place(0.161, 0.614),
                                  new Place(0.801, 0.344),
                                  new Place(0.864, 0.687),
                                  new Place(0.518, 0.574),
                                  new Place(0.416, 0.671)),
                          List.of(new LiftLink(0, 1, LiftType.EXPRESS_6),
                                  new LiftLink(0, 4, LiftType.EXPRESS_4),
                                  new LiftLink(4, 5, LiftType.GONDOLA),
                                  new LiftLink(2, 3, LiftType.GONDOLA),
                                  new LiftLink(6, 7, LiftType.EXPRESS_4),
                                  new LiftLink(8, 9, LiftType.GONDOLA),
                                  new LiftLink(10, 11, LiftType.PLATTER)),
                          List.of(new RunLink(1, 0, RunLevel.BLUE),
                                  new RunLink(4, 0, RunLevel.GREEN),
                                  new RunLink(10, 2, RunLevel.BLUE),
                                  new RunLink(5, 4, RunLevel.BLUE),
                                  new RunLink(2, 0, RunLevel.GREEN),
                                  new RunLink(3, 2, RunLevel.BLUE),
                                  new RunLink(3, 2, RunLevel.RED),
                                  new RunLink(5, 10, RunLevel.BLUE),
                                  new RunLink(11, 2, RunLevel.BLUE),
                                  new RunLink(3, 6, RunLevel.BLUE),
                                  new RunLink(3, 10, RunLevel.BLUE),
                                  new RunLink(1, 0, RunLevel.RED),
                                  new RunLink(1, 4, RunLevel.BLUE),
                                  new RunLink(5, 8, RunLevel.RED),
                                  new RunLink(9, 8, RunLevel.BLUE),
                                  new RunLink(7, 6, RunLevel.RED),
                                  new RunLink(1, 2, RunLevel.BLUE),
                                  new RunLink(7, 6, RunLevel.BLUE),
                                  new RunLink(10, 4, RunLevel.GREEN),
                                  new RunLink(6, 0, RunLevel.GREEN),
                                  new RunLink(11, 10, RunLevel.BLUE),
                                  new RunLink(9, 8, RunLevel.RED),
                                  new RunLink(8, 0, RunLevel.GREEN),
                                  new RunLink(5, 4, RunLevel.RED)),
                          0,
                          1,
                          List.of(new Place(0.13, 0.66),
                                  new Place(0.36, 0.76),
                                  new Place(0.5, 0.47),
                                  new Place(0.63, 0.7),
                                  new Place(0.88, 0.72)));
    }

    /**
     * A high village by a lake, in the middle of a ring of summits.
     * 
     * @return The lifts and runs.
     */
    private static Design createBowl()
    {
        return new Design("area.bowl",
                          List.of(new Place(0.45, 0.385),
                                  new Place(0.346, 0.176),
                                  new Place(0.361, 0.398),
                                  new Place(0.434, 0.575),
                                  new Place(0.497, 0.772),
                                  new Place(0.608, 0.584),
                                  new Place(0.633, 0.328),
                                  new Place(0.697, 0.576),
                                  new Place(0.193, 0.52),
                                  new Place(0.772, 0.204),
                                  new Place(0.207, 0.279),
                                  new Place(0.543, 0.679),
                                  new Place(0.633, 0.499)),
                          List.of(new LiftLink(0, 3, LiftType.EXPRESS_6),
                                  new LiftLink(12, 5, LiftType.EXPRESS_4),
                                  new LiftLink(3, 4, LiftType.CABLE_CAR),
                                  new LiftLink(1, 2, LiftType.GONDOLA),
                                  new LiftLink(6, 7, LiftType.EXPRESS_4),
                                  new LiftLink(10, 8, LiftType.EXPRESS_4),
                                  new LiftLink(9, 6, LiftType.EXPRESS_4),
                                  new LiftLink(5, 11, LiftType.CHAIR_4)),
                          List.of(new RunLink(4, 3, RunLevel.RED),
                                  new RunLink(4, 3, RunLevel.BLACK),
                                  new RunLink(5, 0, RunLevel.RED),
                                  new RunLink(6, 9, RunLevel.RED),
                                  new RunLink(2, 1, RunLevel.RED),
                                  new RunLink(0, 1, RunLevel.BLUE),
                                  new RunLink(5, 6, RunLevel.RED),
                                  new RunLink(8, 2, RunLevel.BLUE),
                                  new RunLink(8, 10, RunLevel.RED),
                                  new RunLink(7, 6, RunLevel.RED),
                                  new RunLink(11, 5, RunLevel.BLACK),
                                  new RunLink(3, 0, RunLevel.RED),
                                  new RunLink(2, 10, RunLevel.BLUE),
                                  new RunLink(0, 9, RunLevel.BLUE),
                                  new RunLink(8, 0, RunLevel.BLUE),
                                  new RunLink(6, 9, RunLevel.BLUE),
                                  new RunLink(10, 1, RunLevel.BLUE),
                                  new RunLink(7, 12, RunLevel.RED),
                                  new RunLink(3, 12, RunLevel.RED),
                                  new RunLink(8, 1, RunLevel.RED),
                                  new RunLink(12, 6, RunLevel.BLUE),
                                  new RunLink(11, 0, RunLevel.RED)),
                          2,
                          1,
                          List.of(new Place(0.32, 0.67),
                                  new Place(0.25, 0.64),
                                  new Place(0.48, 0.77),
                                  new Place(0.73, 0.66),
                                  new Place(0.58, 0.7)));
    }

    /**
     * A mountain that stands alone, with runs on all its sides.
     * 
     * @return The lifts and runs.
     */
    private static Design createCone()
    {
        return new Design("area.cone",
                          List.of(new Place(0.38, 0.215),
                                  new Place(0.43, 0.297),
                                  new Place(0.483, 0.47),
                                  new Place(0.484, 0.177),
                                  new Place(0.592, 0.457),
                                  new Place(0.688, 0.242),
                                  new Place(0.734, 0.441),
                                  new Place(0.614, 0.526),
                                  new Place(0.243, 0.213),
                                  new Place(0.226, 0.428),
                                  new Place(0.38, 0.517)),
                          List.of(new LiftLink(0, 1, LiftType.EXPRESS_6),
                                  new LiftLink(0, 10, LiftType.GONDOLA),
                                  new LiftLink(1, 2, LiftType.CABLE_CAR),
                                  new LiftLink(3, 4, LiftType.GONDOLA),
                                  new LiftLink(8, 9, LiftType.EXPRESS_4),
                                  new LiftLink(5, 6, LiftType.EXPRESS_4),
                                  new LiftLink(6, 7, LiftType.EXPRESS_4)),
                          List.of(new RunLink(1, 0, RunLevel.RED),
                                  new RunLink(2, 1, RunLevel.BLACK),
                                  new RunLink(9, 8, RunLevel.RED),
                                  new RunLink(2, 1, RunLevel.RED),
                                  new RunLink(1, 3, RunLevel.RED),
                                  new RunLink(4, 3, RunLevel.RED),
                                  new RunLink(7, 3, RunLevel.RED),
                                  new RunLink(4, 5, RunLevel.RED),
                                  new RunLink(4, 0, RunLevel.RED),
                                  new RunLink(6, 3, RunLevel.RED),
                                  new RunLink(9, 0, RunLevel.BLUE),
                                  new RunLink(10, 8, RunLevel.RED),
                                  new RunLink(6, 3, RunLevel.RED),
                                  new RunLink(7, 6, RunLevel.RED),
                                  new RunLink(10, 0, RunLevel.RED),
                                  new RunLink(5, 3, RunLevel.BLUE),
                                  new RunLink(6, 5, RunLevel.RED)),
                          0,
                          0,
                          List.of(new Place(0.52, 0.54),
                                  new Place(0.25, 0.42)));
    }

    /**
     * Steep needles on both sides of a gorge, for good skiers.
     * 
     * @return The lifts and runs.
     */
    private static Design createNeedles()
    {
        return new Design("area.needles",
                          List.of(new Place(0.52, 0.205),
                                  new Place(0.585, 0.459),
                                  new Place(0.633, 0.688),
                                  new Place(0.376, 0.417),
                                  new Place(0.319, 0.624),
                                  new Place(0.17, 0.262),
                                  new Place(0.263, 0.322),
                                  new Place(0.855, 0.359),
                                  new Place(0.705, 0.556),
                                  new Place(0.746, 0.226),
                                  new Place(0.757, 0.634)),
                          List.of(new LiftLink(0, 1, LiftType.GONDOLA),
                                  new LiftLink(0, 3, LiftType.GONDOLA),
                                  new LiftLink(1, 2, LiftType.CABLE_CAR),
                                  new LiftLink(3, 4, LiftType.EXPRESS_4),
                                  new LiftLink(9, 8, LiftType.GONDOLA),
                                  new LiftLink(9, 7, LiftType.EXPRESS_4),
                                  new LiftLink(5, 6, LiftType.CHAIR_2),
                                  new LiftLink(7, 10, LiftType.EXPRESS_6)),
                          List.of(new RunLink(6, 5, RunLevel.BLUE),
                                  new RunLink(3, 0, RunLevel.BLUE),
                                  new RunLink(3, 0, RunLevel.RED),
                                  new RunLink(3, 5, RunLevel.RED),
                                  new RunLink(2, 1, RunLevel.BLACK),
                                  new RunLink(6, 5, RunLevel.RED),
                                  new RunLink(4, 0, RunLevel.RED),
                                  new RunLink(1, 0, RunLevel.RED),
                                  new RunLink(5, 0, RunLevel.GREEN),
                                  new RunLink(9, 0, RunLevel.GREEN),
                                  new RunLink(5, 0, RunLevel.BLUE),
                                  new RunLink(10, 7, RunLevel.BLACK),
                                  new RunLink(3, 5, RunLevel.BLUE),
                                  new RunLink(1, 9, RunLevel.RED),
                                  new RunLink(6, 0, RunLevel.BLUE),
                                  new RunLink(3, 6, RunLevel.BLUE),
                                  new RunLink(7, 9, RunLevel.RED),
                                  new RunLink(8, 9, RunLevel.RED),
                                  new RunLink(8, 9, RunLevel.BLACK),
                                  new RunLink(10, 7, RunLevel.RED),
                                  new RunLink(4, 3, RunLevel.BLACK),
                                  new RunLink(1, 0, RunLevel.BLUE),
                                  new RunLink(4, 3, RunLevel.RED),
                                  new RunLink(7, 9, RunLevel.BLUE)),
                          1,
                          0,
                          List.of(new Place(0.1, 0.68),
                                  new Place(0.24, 0.72),
                                  new Place(0.36, 0.75),
                                  new Place(0.62, 0.74),
                                  new Place(0.74, 0.72),
                                  new Place(0.9, 0.67)));
    }

    /**
     * Sunny plains over a wall of rock, reached by cable.
     * 
     * @return The lifts and runs.
     */
    private static Design createBalcony()
    {
        return new Design("area.balcony",
                          List.of(new Place(0.49, 0.208),
                                  new Place(0.346, 0.472),
                                  new Place(0.604, 0.353),
                                  new Place(0.284, 0.373),
                                  new Place(0.108, 0.686),
                                  new Place(0.337, 0.769),
                                  new Place(0.651, 0.55),
                                  new Place(0.667, 0.697),
                                  new Place(0.815, 0.412),
                                  new Place(0.788, 0.711),
                                  new Place(0.518, 0.487),
                                  new Place(0.525, 0.688)),
                          List.of(new LiftLink(0, 2, LiftType.CABLE_CAR),
                                  new LiftLink(0, 1, LiftType.GONDOLA),
                                  new LiftLink(6, 7, LiftType.EXPRESS_6),
                                  new LiftLink(3, 5, LiftType.GONDOLA),
                                  new LiftLink(3, 4, LiftType.GONDOLA),
                                  new LiftLink(2, 6, LiftType.PLATTER),
                                  new LiftLink(8, 9, LiftType.EXPRESS_6),
                                  new LiftLink(10, 11, LiftType.EXPRESS_4),
                                  new LiftLink(3, 1, LiftType.PLATTER)),
                          List.of(new RunLink(1, 0, RunLevel.RED),
                                  new RunLink(5, 3, RunLevel.BLUE),
                                  new RunLink(10, 0, RunLevel.RED),
                                  new RunLink(7, 6, RunLevel.RED),
                                  new RunLink(4, 3, RunLevel.RED),
                                  new RunLink(6, 10, RunLevel.BLUE),
                                  new RunLink(10, 0, RunLevel.BLUE),
                                  new RunLink(6, 2, RunLevel.GREEN),
                                  new RunLink(5, 3, RunLevel.RED),
                                  new RunLink(7, 8, RunLevel.RED),
                                  new RunLink(9, 6, RunLevel.RED),
                                  new RunLink(5, 1, RunLevel.BLUE),
                                  new RunLink(7, 10, RunLevel.RED),
                                  new RunLink(5, 10, RunLevel.RED),
                                  new RunLink(4, 3, RunLevel.BLUE),
                                  new RunLink(11, 10, RunLevel.RED),
                                  new RunLink(5, 10, RunLevel.BLUE),
                                  new RunLink(11, 10, RunLevel.BLUE),
                                  new RunLink(1, 3, RunLevel.BLUE),
                                  new RunLink(11, 0, RunLevel.RED)),
                          0,
                          0,
                          List.of(new Place(0.16, 0.72),
                                  new Place(0.44, 0.78),
                                  new Place(0.7, 0.72),
                                  new Place(0.57, 0.76)));
    }

    /**
     * Private constructor.
     */
    private Designs()
    {
        throw new UnsupportedOperationException();
    }
}
