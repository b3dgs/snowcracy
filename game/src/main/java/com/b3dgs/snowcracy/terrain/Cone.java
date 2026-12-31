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
 * A mountain that stands alone before the crest.
 * 
 * @param place Its middle and its reach.
 * @param height Its height over the valley, in shares of the highest summit.
 * @param power How hollow its sides are: 1 for even sides, less for a round top, more for a sharp one.
 * @param ribs How deep the gullies of its sides are, from 0.
 * @param count The number of its gullies.
 */
record Cone(Oval place, double height, double power, double ribs, int count)
{
    // CHECKSTYLE OFF: MagicNumber (weights that shape the mountain, each read once beside what it shapes)

    /** How softly it stands on the ground around it, in shares of the highest summit. */
    private static final double SOFT = 0.12;

    /**
     * Raise the ground to the mountain.
     * 
     * @param u The place from left to right.
     * @param v The place from front to back.
     * @param ground The height of the ground, in shares of the highest summit.
     * @return The height, in shares of the highest summit.
     */
    double raise(double u, double v, double ground)
    {
        final double angle = Maths.angle((v - place.v()) / place.depth(), (u - place.u()) / place.width());
        final double wave = 0.6 * Maths.sin(angle * count + 1.3) + 0.4 * Maths.sin(angle * (count * 2 + 1) + 4.1);
        final double distance = place.getDistance(u, v);
        final double far = distance * (1 + ribs * wave * Maths.smooth(0.08, 0.5, distance));
        final double own = height * Maths.pow(Math.max(0, 1 - far), power);
        // The highest of both, rounded where they meet.
        final double near = Math.max(0, SOFT - Math.abs(own - ground)) / SOFT;
        return Math.max(own, ground) + near * near * SOFT / 4 * Maths.smooth(0, SOFT, own);
    }
}
