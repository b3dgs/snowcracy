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
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Paints the rock of the steep ground: a wash of ochre and slate cut by gullies of snow along the way down, with ledges
 * of snow along the layers of the rock and fine strokes, as painters draw cliffs.
 */
final class RockPainter
{
    // CHECKSTYLE OFF: MagicNumber (weights of the rock, each read once beside what it weighs)

    /** The noise of the area. */
    private final Noise noise;
    /** The view. */
    private final Panorama panorama;
    /** How much of the pixel can be rock. */
    private double rock;
    /** The broad streak at the pixel. */
    private double streak;
    /** The broad streaks. */
    private final Streaks streaks;
    /** The color of the rock. */
    private final Tone wash = new Tone();
    /** The color of the rock in the sun. */
    private final Tone bright = new Tone();
    /** The color of the snow on the ledges. */
    private final Tone ledge = new Tone();

    /**
     * Create the painter.
     * 
     * @param noise The noise of the area.
     * @param panorama The view.
     * @param streaks The broad streaks.
     */
    RockPainter(Noise noise, Panorama panorama, Streaks streaks)
    {
        super();
        this.noise = noise;
        this.panorama = panorama;
        this.streaks = streaks;
    }

    /**
     * Paint a pixel, when there is rock.
     * 
     * @param spot The pixel.
     * @param deep How much the snow is deep around it, 0 for none: only the steepest rock stays in sight.
     * @param tone The tone to complete.
     * @return How much of the pixel is rock, from 0 to 1.
     */
    double paint(Spot spot, double deep, Tone tone)
    {
        double bare = 0;
        if (rock >= 0.02)
        {
            // Gullies stay white, and the edge is frayed by the brush.
            bare = Maths.smooth(0, 0.16, rock * 1.35 - 0.66 - 0.72 * streak + 0.2 * spot.getStroke() - deep)
                   * Maths.smooth(0.08, 0.32, rock);
            if (bare > 0.01)
            {
                paintFace(spot, bare, tone);
            }
        }
        return bare;
    }

    /**
     * Read how much of a pixel can be rock, before {@link #paint(Spot, double, Tone)}.
     * 
     * @param spot The pixel.
     */
    void read(Spot spot)
    {
        rock = getRock(spot);
        if (rock >= 0.02)
        {
            final int index = spot.getIndex();
            final int row = index / panorama.getWidth();
            streak = streaks.get((panorama.getLeft() + index % panorama.getWidth()) / panorama.getZoom(),
                                 (panorama.getTop() + row) / panorama.getZoom());
        }
    }

    /**
     * Get how much of the ground is rock.
     * 
     * @param spot The pixel.
     * @return The share, from 0 to 1.
     */
    private static double getRock(Spot spot)
    {
        final double fray = 0.1 * spot.getNoise(Grain.FRAY)
                            + 0.05 * spot.getNoise(Grain.FRAY_FINE)
                            + 0.09 * spot.getStroke();
        if (spot.isNear())
        {
            return Maths.smooth(0.82,
                                1.1,
                                spot.getSlope() + 0.2 * spot.getNoise(Grain.ROCK) + 0.12 * spot.getCurve() + fray);
        }
        // Far faces are all steep: rock keeps to scattered walls under the crests.
        final double wall = spot.getNoise(Grain.WALL) + 0.6 * spot.getNoise(Grain.WALL_FINE);
        return Maths.smooth(0.12, 0.95, 0.95 * wall + 0.6 * (Math.min(spot.getSlope(), 1.3) - 0.95) + fray)
               * Maths.smooth(0.5, 0.8, spot.getSlope());
    }

    /**
     * Paint the rock of a pixel.
     * 
     * @param spot The pixel.
     * @param bare How much of it is seen, from 0 to 1.
     * @param tone The tone to complete.
     */
    private void paintFace(Spot spot, double bare, Tone tone)
    {
        final double stroke = spot.getStroke();
        final double sunny = spot.getSunny();
        final double far = spot.isNear() ? 0 : Maths.smooth(1, 2.6, spot.getV());
        // The layers follow the altitude, tilted and folded.
        final double layer = (spot.getAltitude() + 0.16 * spot.getX() + 26 * spot.getNoise(Grain.FOLD))
                             / (spot.isNear() ? 26 : 52)
                             + 0.35 * spot.getNoise(Grain.FOLD_FINE);
        final double number = Math.floor(layer);
        final double height = layer - number;
        final double broken = noise.get(spot.getX() / 9 + 8, number * 3.7)
                              + 0.4 * noise.get(spot.getX() / 4, number * 5.1);
        final double warm = Maths.smooth(-0.45, 0.5, spot.getNoise(Grain.WARM) + 0.35 * spot.getNoise(Grain.WARM_FINE));
        bright.set(Ink.ROCK_DARK).mix(Ink.SHADE, 0.42).mix(Ink.ROCK, warm);
        wash.set(Ink.ROCK_DARK)
            .mix(Ink.DEEP, 0.25)
            .mix(bright, Maths.clamp(0.22 + 0.7 * sunny + 0.16 * stroke + 0.12 * broken, 0, 1));
        tone.mix(wash, bare * (0.88 - 0.42 * far));
        final double strokes = 0.42 + 0.3 * Maths.smooth(-0.2, 0.5, noise.get(spot.getX() / 23, spot.getY() / 19 + 50));
        tone.mix(Ink.ROCK_STROKE, bare * Maths.smooth(0.3, 0.75, stroke) * strokes * (1 - 0.55 * far));
        // From close, a ledge ends little by little.
        final double fade = Math.min(1, spot.getDetail());
        if (broken > 0.05)
        {
            final double under = Maths.smooth(0.62, 0.78, height) * (1 - Maths.smooth(0.84, 0.9, height));
            tone.mix(Ink.ROCK_LEDGE,
                     bare * 0.45 * under * (1 - 0.6 * far) * Maths.mix(1, Maths.smooth(0.05, 0.3, broken), fade));
        }
        if (broken > 0.22)
        {
            ledge.set(Ink.SHADE).mix(Ink.SNOW, sunny);
            tone.mix(ledge,
                     bare * 0.7
                            * Maths.smooth(0.8, 0.92, height + 0.1 * stroke)
                            * Maths.mix(1, Maths.smooth(0.22, 0.42, broken), fade));
        }
        if (spot.getDetail() > 1)
        {
            paintCracks(spot, layer, bare * Math.min(1, spot.getDetail() - 1) * (1 - 0.5 * far), tone);
        }
    }

    /**
     * Paint what is seen of the rock from close only: thin layers between the ledges, blocks lit on one side, and some
     * snow on them.
     * 
     * @param spot The pixel.
     * @param layer The layers of the rock.
     * @param share How much they are seen, from 0 to 1.
     * @param tone The color to complete.
     */
    private void paintCracks(Spot spot, double layer, double share, Tone tone)
    {
        final double thin = layer * 5 + 0.7 * spot.getNoise(Grain.CRACK);
        final double number = Math.floor(thin);
        final double height = thin - number;
        final double across = spot.getX() / 5.5 + 0.8 * spot.getNoise(Grain.BLOCK);
        final double block = noise.get(across + number * 7.3, number * 2.9);
        tone.tint(1 + 0.2 * share * block);
        tone.mix(Ink.ROCK_LEDGE, 0.5 * share * Maths.smooth(0.16, 0.02, height) * Maths.smooth(-0.3, 0.3, block));
        ledge.set(Ink.SHADE).mix(Ink.SNOW, spot.getSunny());
        tone.mix(ledge,
                 0.75 * share
                        * Maths.smooth(0.62, 0.9, height + 0.12 * spot.getStroke())
                        * Maths.smooth(0.18, 0.45, block));
    }
}
