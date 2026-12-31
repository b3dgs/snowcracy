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
package com.b3dgs.snowcracy.isometric;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The light of the hour on an isometric view: a color for all that is drawn, and how much the lamps are needed.
 */
public final class IsometricLight
{
    /** The part of the light in the shade. */
    private static final double DIFFUSE = 0.35;
    /** The darkest night. */
    private static final double DARKEST = 0.3;
    /** The light under which the lamps start. */
    private static final double DUSK = 0.8;
    /** The light under which they are all lit. */
    private static final double DARK = 0.5;
    /** The bits of a channel. */
    private static final int CHANNEL = 8;
    /** The largest value of a channel. */
    private static final int MOST = 0xFF;

    /** The color. */
    private int tint = CommandBuffer.NO_TINT;
    /** How much the lamps are lit. */
    private double lamps;

    /**
     * Create the light of the day.
     */
    public IsometricLight()
    {
        super();
    }

    /**
     * Take the light of the hour.
     * 
     * @param light The light.
     */
    public void set(Light light)
    {
        int color = MOST;
        double sum = 0;
        for (int i = 0; i < Light.COLORS; i++)
        {
            final double level = Maths.mix(light.getLit(i), light.getShade(i), DIFFUSE);
            sum += level / Light.COLORS;
            color = color << CHANNEL | (int) Math.round(Maths.clamp(level, DARKEST, 1) * MOST);
        }
        tint = color;
        lamps = 1 - Maths.smooth(DARK, DUSK, sum);
    }

    /**
     * Get the color of the light.
     * 
     * @return The tint of all that is drawn.
     */
    public int getTint()
    {
        return tint;
    }

    /**
     * Get how much the lamps are lit.
     * 
     * @return From 0 to 1.
     */
    public double getLamps()
    {
        return lamps;
    }
}
