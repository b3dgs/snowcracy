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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Paints the sky, lighter towards the mountains.
 */
final class SkyPainter
{
    // CHECKSTYLE OFF: MagicNumber (weights of the colors, each read once beside what it weighs)

    /** The line of the end of the sky on a picture of the reference size. */
    private static final double END = 0.34 * Panorama.MODEL_HEIGHT;

    /**
     * Private constructor.
     */
    private SkyPainter()
    {
        throw new UnsupportedOperationException();
    }

    /**
     * Paint a pixel.
     * 
     * @param spot The pixel.
     * @param tone The tone to set.
     */
    static void paint(Spot spot, Tone tone)
    {
        final double low = Maths.clamp(spot.getY() / END, 0, 1);
        tone.set(Ink.SKY_TOP)
            .mix(Ink.SKY_MIDDLE, Maths.smooth(0, 0.6, low))
            .mix(Ink.SKY_LOW, Maths.smooth(0.5, 1.0, low))
            .add(5 * spot.getNoise(Grain.SKY) * (0.3 + low) + 2.5 * spot.getNoise(Grain.SKY_FINE));
    }
}
