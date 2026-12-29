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
 * Paints the ground without snow: grass, then earth on the steep and high ground.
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

    /**
     * Get the depth of the snow that hides half of a pixel: little on grass, a lot on the steep and broken ground. It
     * changes from a place to the next, so that a thin snow lets the ground show in patches.
     * 
     * @param spot The pixel.
     * @param groomed How much the pixel is groomed, from 0 to 1.
     * @return The depth, in centimeters.
     */
    static double getSnowNeed(Spot spot, double groomed)
    {
        final double broken = Maths.smooth(0.4, 1.1, spot.getSlope() + 0.15 * spot.getNoise(30, 21, 40));
        final double wild = (11 + 34 * broken)
                            * (1 + 0.6 * spot.getNoise(26, 13, 20) + 0.35 * spot.getNoise(7, 4, 60))
                            * (1 + 0.35 * spot.getStroke())
                            * (1 - 0.4 * spot.getHollow());
        return Maths.mix(Math.max(3, wild), 5, groomed);
    }

    /** The noise of the area. */
    private final Noise noise;
    /** The color of the grass, then of the ground. */
    private final Tone ground = new Tone();
    /** The color of the earth. */
    private final Tone earth = new Tone();

    /**
     * Create the painter.
     * 
     * @param noise The noise of the area.
     */
    MeadowPainter(Noise noise)
    {
        super();
        this.noise = noise;
    }

    /**
     * Get the altitude a pixel is worth for the snow. Snow stays longer in the hollows, in the shade and on the runs.
     * It depends on the ground only, never on the size of the picture.
     * 
     * @param spot The pixel.
     * @param groomed How much the pixel is groomed, from 0 to 1.
     * @return The altitude, in meters: the ground is bare when the snow ends over it.
     */
    double getSnowAltitude(Spot spot, double groomed)
    {
        return spot.getAltitude()
               - 110 * noise.get(spot.getU() * 38 + 6, spot.getV() * 38 + 2)
               - 130 * noise.getFractal(spot.getU() * 150 + 8, spot.getV() * 150 + 4, 2)
               - 170 * (spot.getLight() - 0.04)
               + 110 * spot.getHollow()
               + 170 * groomed;
    }

    /**
     * Paint a pixel of bare ground.
     * 
     * @param spot The pixel.
     * @param tone The tone to complete.
     */
    void paint(Spot spot, Tone tone)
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
        tone.mix(ground, 0.96);
    }
}
