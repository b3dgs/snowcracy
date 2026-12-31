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
package com.b3dgs.snowcracy.terrain;

import java.util.List;

import com.b3dgs.snowcracy.terrain.Massif.Summit;

/**
 * The mountains made by hand.
 */
final class Reliefs // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    // CHECKSTYLE OFF: MagicNumber (the shape of each mountain, told by the records it fills)

    /**
     * Create low round hills over a forest, with a small one before them.
     * 
     * @return The shape.
     */
    static Relief createHills()
    {
        return new Relief(11, 820, 0.8, true, 230, 3, new Relief.Spot(0.47, 0.215),
            List.of(new Summit(-0.25, 0.72, 0.7, 0.05), new Summit(0.13, 0.66, 0.74, 0.1),
                    new Summit(0.36, 0.76, 0.9, 0.12), new Summit(0.63, 0.7, 1, 0.14),
                    new Summit(0.88, 0.72, 0.78, 0.1), new Summit(1.25, 0.72, 0.65, 0)),
            List.of(spur(0.13, 0.05, 0.4, 0.14, 0.08, 1), spur(0.36, -0.03, 0.42, 0.13, 0.075, 2.2),
                    spur(0.63, 0.04, 0.42, 0.15, 0.085, 3.1), spur(0.88, -0.05, 0.4, 0.13, 0.07, 4.4)),
            List.of(new SideValley(0.25, 0.05, 0.42, 0.05), new SideValley(0.765, -0.04, 0.4, 0.05)),
            List.of(new Cone(new Oval(0.5, 0.47, 0.11, 0.1), 0.62, 0.8, 0.03, 4)),
            List.of(),
            List.of(new Oval(0.7, 0.19, 0.045, 0.012)));
    }

    /**
     * Create a ring of summits around a high plain with the village and a lake.
     * 
     * @return The shape.
     */
    static Relief createBowl()
    {
        return new Relief(23, 1400, 1, false, 260, 2, new Relief.Spot(0.45, 0.385),
            List.of(new Summit(-0.25, 0.5, 0.6, 0.1), new Summit(0.13, 0.45, 0.78, 0.12),
                    new Summit(0.25, 0.64, 0.9, 0.16), new Summit(0.5, 0.78, 1, 0.16),
                    new Summit(0.73, 0.66, 0.92, 0.18), new Summit(0.87, 0.45, 0.8, 0.12),
                    new Summit(1.25, 0.5, 0.6, 0)),
            List.of(spur(0.13, 0.1, 0.2, 0.15, 0.04, 0.5), spur(0.25, 0.09, 0.26, 0.17, 0.045, 1),
                    spur(0.38, 0.03, 0.26, 0.15, 0.035, 5.1), spur(0.5, -0.02, 0.3, 0.17, 0.04, 2.2),
                    spur(0.63, -0.04, 0.26, 0.15, 0.035, 4), spur(0.73, -0.09, 0.26, 0.17, 0.045, 3.1),
                    spur(0.87, -0.1, 0.2, 0.15, 0.04, 1.7)),
            List.of(),
            List.of(),
            List.of(new Shelf(new Oval(0.5, 0.41, 0.2, 0.1), 0.3, 0.09, 0.97, 0.55)),
            List.of(new Oval(0.56, 0.405, 0.05, 0.022)));
    }

    /**
     * Create an old volcano alone in its plain, with a smaller one beside it.
     * 
     * @return The shape.
     */
    static Relief createCone()
    {
        return new Relief(5, 1350, 0.62, true, 200, 2, new Relief.Spot(0.38, 0.215),
            List.of(new Summit(-0.25, 0.8, 0.4, 0.05), new Summit(0.1, 0.8, 0.42, 0.08),
                    new Summit(0.35, 0.82, 0.36, 0.06), new Summit(0.7, 0.82, 0.38, 0.06),
                    new Summit(0.93, 0.79, 0.46, 0.08), new Summit(1.25, 0.8, 0.4, 0)),
            List.of(),
            List.of(),
            List.of(new Cone(new Oval(0.52, 0.53, 0.36, 0.34), 1, 1.12, 0.12, 8),
                    new Cone(new Oval(0.25, 0.42, 0.13, 0.12), 0.42, 0.9, 0.06, 4)),
            List.of(new Shelf(new Oval(0.52, 0.525, 0.045, 0.035), 0.9, 0.1, 0.9, 0.55),
                    new Shelf(new Oval(0.34, 0.245, 0.06, 0.04), 0.055, 0.1, 0.9, 0.6)),
            List.of(new Oval(0.66, 0.19, 0.05, 0.014)));
    }

    /**
     * Create steep rock needles on both sides of a deep valley.
     * 
     * @return The shape.
     */
    static Relief createNeedles()
    {
        return new Relief(42, 1500, 1, false, 300, 2, new Relief.Spot(0.52, 0.205),
            List.of(new Summit(-0.25, 0.72, 0.7, 0.1), new Summit(0.1, 0.68, 0.8, 0.22),
                    new Summit(0.24, 0.72, 0.92, 0.26), new Summit(0.36, 0.75, 0.84, 0.3),
                    new Summit(0.62, 0.74, 0.95, 0.24), new Summit(0.74, 0.72, 1, 0.27),
                    new Summit(0.9, 0.67, 0.82, 0.2), new Summit(1.25, 0.72, 0.7, 0)),
            List.of(spur(0.1, 0.03, 0.36, 0.16, 0.045, 1), spur(0.24, 0.03, 0.44, 0.17, 0.045, 2.2),
                    spur(0.36, 0.05, 0.4, 0.15, 0.04, 0.6), spur(0.62, -0.05, 0.42, 0.16, 0.045, 3.1),
                    spur(0.74, -0.02, 0.44, 0.18, 0.045, 4.2), spur(0.9, -0.04, 0.38, 0.15, 0.045, 5.3)),
            List.of(new SideValley(0.51, -0.03, 0.66, 0.06)),
            List.of(),
            List.of(),
            List.of());
    }

    /**
     * Create two high plains over a wall, under quiet summits.
     * 
     * @return The shape.
     */
    static Relief createBalcony()
    {
        return new Relief(17, 1250, 0.9, true, 320, 2, new Relief.Spot(0.49, 0.208),
            List.of(new Summit(-0.25, 0.76, 0.75, 0.06), new Summit(0.16, 0.72, 0.86, 0.16),
                    new Summit(0.44, 0.78, 0.92, 0.18), new Summit(0.7, 0.72, 1, 0.18),
                    new Summit(0.92, 0.76, 0.8, 0.1), new Summit(1.25, 0.74, 0.7, 0)),
            List.of(spur(0.16, 0.03, 0.22, 0.13, 0.05, 1), spur(0.31, 0.01, 0.2, 0.1, 0.035, 4),
                    spur(0.44, 0.02, 0.22, 0.12, 0.045, 2.2), spur(0.57, -0.02, 0.2, 0.1, 0.035, 5),
                    spur(0.7, 0, 0.24, 0.14, 0.05, 3.1)),
            List.of(new SideValley(0.48, 0, 0.3, 0.05)),
            List.of(),
            List.of(new Shelf(new Oval(0.25, 0.42, 0.2, 0.14), 0.5, 0.09, 0.97, 0.82),
                    new Shelf(new Oval(0.71, 0.42, 0.2, 0.135), 0.54, 0.09, 0.97, 0.82)),
            List.of(new Oval(0.27, 0.385, 0.04, 0.014)));
    }

    /**
     * Create a ridge that comes down to the viewer.
     * 
     * @param u The place of its summit, from left to right.
     * @param lean How far it goes to the right on its way down.
     * @param length Its length.
     * @param height Its height, in shares of the highest summit.
     * @param width Its width.
     * @param phase Where its waves start.
     * @return The ridge.
     */
    private static Spur spur(double u, double lean, double length, double height, double width, double phase)
    {
        return new Spur(u, lean, length, new Spur.Shape(height, width, phase, 5 + phase, phase * 2));
    }

    /**
     * Private constructor.
     */
    private Reliefs()
    {
        throw new UnsupportedOperationException();
    }
}
