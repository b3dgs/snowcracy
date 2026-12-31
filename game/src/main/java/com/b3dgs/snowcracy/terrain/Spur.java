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

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A ridge that comes down from the crest to the viewer.
 * 
 * @param u Its place from left to right on the crest.
 * @param lean How far it leans to the right on its way.
 * @param length Its length.
 * @param ridge The shape of its ridge.
 */
record Spur(double u, double lean, double length, Shape ridge)
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the ridge, each read once beside what it shapes)

    /**
     * Get the height of the spur at a place.
     * 
     * @param place The place from left to right.
     * @param along The place on the way down, from 0 on the crest to 1 at the end.
     * @return The height, in meters.
     */
    double getHeight(double place, double along)
    {
        final double center = u + lean * along + 0.025 * Maths.sin(along * 5 + ridge.bend());
        final double side = Math.abs(place - center) / (ridge.width() * (0.7 + 0.9 * along));
        if (side > 3)
        {
            return 0;
        }
        return ridge.height()
               * Maths.smooth(-0.15, 0.08, along)
               * Maths.pow(Math.max(0, 1 - along), 0.8)
               * (1 + 0.38 * Maths.sin(along * ridge.knolls() + ridge.phase()))
               * Maths.exp(-Maths.pow(side, 1.2));
    }

    /**
     * Get the same spur with another height.
     * 
     * @param factor What the height is multiplied by.
     * @return The spur.
     */
    Spur scale(double factor)
    {
        return new Spur(u,
                        lean,
                        length,
                        new Shape(ridge.height * factor, ridge.width, ridge.bend, ridge.knolls, ridge.phase));
    }

    /**
     * The shape of the ridge of a spur.
     * 
     * @param height Its height, in meters.
     * @param width Its width.
     * @param bend The phase of its bends.
     * @param knolls The number of its knolls, as an angle.
     * @param phase The phase of its knolls.
     */
    record Shape(double height, double width, double bend, double knolls, double phase)
    {
        // Values only.
    }
}
