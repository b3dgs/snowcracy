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
package com.b3dgs.snowcracy.atmosphere;

import com.b3dgs.lionengine.graphics.ParticleDefinition;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleRange;

/**
 * What falls. The sizes and the speeds are in units, ten from top to bottom of the display.
 */
enum FallKind
{
    /** The flakes far from the eye. */
    FAR_SNOW(true, 5, 0.75, 0.055, 0.9),
    /** The flakes near the eye. */
    NEAR_SNOW(true, 1.6, 1.3, 0.11, 1),
    /** The drops of rain. */
    RAIN(false, 5, 10, 0.7, 0.9);

    /** How fast what falls takes the speed of the wind, per second. */
    private static final double DRAG = 3;
    /** How far from the mean one the sizes go. */
    private static final double SPREAD = 0.4;
    /** Longer than what falls takes to cross the display, in seconds. */
    private static final double LIFE = 60;
    /** The width of a drop against the one of its picture. */
    private static final double THIN = 0.55;
    /** How fast the wind carries what falls: units per second for each kilometer per hour. */
    private static final double WIND = 0.045;

    /** Whether it is snow. */
    private final boolean snow;
    /** How many fall in a square unit on a day of heavy snow. */
    private final double density;
    /** The speed of the fall, in units per second. */
    private final double speed;
    /** The mean size, in units. */
    private final double size;
    /** How opaque it is, from 0 to 1. */
    private final double opacity;

    /**
     * Create a kind.
     * 
     * @param snow Whether it is snow.
     * @param density How many fall in a square unit on a day of heavy snow.
     * @param speed The speed of the fall, in units per second.
     * @param size The mean size, in units.
     * @param opacity How opaque it is, from 0 to 1.
     */
    FallKind(boolean snow, double density, double speed, double size, double opacity)
    {
        this.snow = snow;
        this.density = density;
        this.speed = speed;
        this.size = size;
        this.opacity = opacity;
    }

    /**
     * Create the definition of its particles.
     * 
     * @return The definition.
     */
    ParticleDefinition createDefinition()
    {
        final ParticleRange sizes = new ParticleRange(size * (1 - SPREAD), size * (1 + SPREAD));
        return new ParticleDefinitionBuilder().gravity(0, -speed * DRAG)
                                              .drag(DRAG)
                                              .life(ParticleRange.of(LIFE))
                                              .size(sizes, sizes)
                                              .build();
    }

    /**
     * Tell whether it is snow.
     * 
     * @return <code>false</code> if it is rain.
     */
    boolean isSnow()
    {
        return snow;
    }

    /**
     * Get how many fall in a square unit on a day of heavy snow.
     * 
     * @return The count.
     */
    double getDensity()
    {
        return density;
    }

    /**
     * Get how fast the wind carries it.
     * 
     * @param gusts The gusts, in kilometers per hour.
     * @return The speed to the right, in units per second.
     */
    double getWind(double gusts)
    {
        return gusts * WIND;
    }

    /**
     * Get the speed of the fall.
     * 
     * @return The speed, in units per second.
     */
    double getSpeed()
    {
        return speed;
    }

    /**
     * Get how wide it is drawn: the drops look thin because they are fast.
     * 
     * @return The width against the one of the picture.
     */
    double getWidth()
    {
        return snow ? 1 : THIN;
    }

    /**
     * Get how opaque it is.
     * 
     * @return The opacity, from 0 to 1.
     */
    double getOpacity()
    {
        return opacity;
    }
}
