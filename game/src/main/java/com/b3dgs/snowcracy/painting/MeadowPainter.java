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
import com.b3dgs.snowcracy.numeric.Noise;

/**
 * Paints the ground under the snow line: grass, then earth on the steep and high ground.
 */
final class MeadowPainter
{
    // CHECKSTYLE OFF: MagicNumber (weights of the ground, each read once beside what it weighs)

    /** Grass in the shade. */
    private static final int GRASS_DARK = 0xFF425C4A;
    /** Grass in the sun. */
    private static final int GRASS = 0xFF8A985C;
    /** Earth in the shade. */
    private static final int EARTH_DARK = 0xFF5C5450;
    /** Earth in the sun. */
    private static final int BARE_EARTH = 0xFF968062;

    /** The noise of the area. */
    private final Noise noise;
    /** The altitude under which the ground is bare, in meters. */
    private final double snowLine;
    /** The color of the grass, then of the ground. */
    private final Tone ground = new Tone();
    /** The color of the earth. */
    private final Tone earth = new Tone();

    /**
     * Create the painter.
     * 
     * @param noise The noise of the area.
     * @param snowLine The altitude under which the ground is bare, in meters.
     */
    MeadowPainter(Noise noise, double snowLine)
    {
        super();
        this.noise = noise;
        this.snowLine = snowLine;
    }

    /**
     * Paint a pixel, when the ground is bare. Snow stays longer in the hollows, in the shade and on the runs.
     * 
     * @param spot The pixel.
     * @param groomed How much the pixel is groomed, from 0 to 1.
     * @param tone The tone to complete.
     */
    void paint(Spot spot, double groomed, Tone tone)
    {
        final double line = snowLine + 110 * spot.getNoise(70, 45)
                            + 60 * spot.getStroke()
                            + 170 * (spot.getLight() - 0.04)
                            - 110 * spot.getHollow()
                            - 170 * groomed;
        final double bare = Maths.smooth(-30, 30, line - spot.getAltitude());
        if (bare > 0)
        {
            final double sunny = 0.2 + 0.8 * spot.getSunny();
            final double high = Maths.smooth(1750, 2350, spot.getAltitude() + 150 * spot.getNoise(50, 30));
            final double dry = noise.getFractal(spot.getX() / 90 + 3, spot.getY() / 55, 3)
                               + 0.5 * Maths.smooth(0.3, 0.7, spot.getSlope());
            earth.set(EARTH_DARK).mix(BARE_EARTH, sunny);
            ground.set(GRASS_DARK)
                  .mix(GRASS, sunny)
                  .mix(earth, Maths.smooth(0.05, 0.5, dry) * 0.7 + 0.3 * high)
                  .tint(1 + 0.05 * spot.getStroke() + 0.05 * spot.getNoise(9, 6));
            tone.mix(ground, bare * 0.96);
        }
    }
}
