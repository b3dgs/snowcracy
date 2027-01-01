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

import com.b3dgs.snowcracy.numeric.Field;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Noise;
import com.b3dgs.snowcracy.panorama.Panorama;

/**
 * Paints the sky and the ground twice, under the snow and bare: snow in calm tones with clean shadows, grass and earth,
 * rock and water, hidden by the haze in the distance.
 */
final class GroundPainter
{
    // CHECKSTYLE OFF: MagicNumber (weights of the colors, each read once beside what it weighs)

    /** How much the snow of the snowy picture hides the rock. */
    private static final double DEEP = 0.22;
    /** The depth that hides half of the rock which can be, in centimeters. */
    private static final double DEEPEST = 85;

    /** What is painted. */
    private final Subject subject;
    /** The view. */
    private final Panorama panorama;
    /** The groomed snow. */
    private final Grooming grooming;
    /** The lake, from 0 to 1 in the water. */
    private final Field lake;
    /** Paints the ground without snow. */
    private final MeadowPainter meadow;
    /** Paints the rock. */
    private final RockPainter rock;
    /** The color of the pixel. */
    private final Tone tone = new Tone();
    /** How much of the last pixel is rock. */
    private double rocky;
    /** The color of the snow on the pixel. */
    private final Tone snow = new Tone();
    /** The color of the snow in the sun. */
    private final Tone sunny = new Tone();

    /**
     * Create the painter.
     * 
     * @param subject What is painted.
     * @param streaks The broad streaks.
     */
    GroundPainter(Subject subject, Streaks streaks)
    {
        super();
        this.subject = subject;
        panorama = subject.panorama();
        lake = Field.ofArea(subject.terrain().getLake());
        final Noise noise = subject.terrain().getNoise();
        grooming = new Grooming(panorama, subject.resort());
        meadow = new MeadowPainter(noise);
        rock = new RockPainter(noise, panorama, streaks);
    }

    /**
     * Paint every pixel but those of the margin.
     * 
     * @param spot Reads the relief.
     * @param snowy The pixels to set with snow everywhere.
     * @param bare The pixels to set with snow on the far ranges only.
     * @param cover The altitude and the side of each pixel, to set.
     * @param margin The pixels left on each side.
     */
    void paint(Spot spot, int[] snowy, int[] bare, SnowCover cover, int margin)
    {
        final int width = panorama.getWidth();
        for (int y = margin; y < panorama.getHeight() - margin; y++)
        {
            subject.terrain().getPause().take();
            for (int x = margin; x < width - margin; x++)
            {
                paint(spot, y * width + x, snowy, bare, cover);
            }
        }
    }

    /**
     * Paint a pixel.
     * 
     * @param spot Reads the relief.
     * @param i The index of the pixel.
     * @param snowy The pixels to set with snow everywhere.
     * @param bare The pixels to set with snow on the far ranges only.
     * @param cover The altitude and the side of each pixel, to set.
     */
    private void paint(Spot spot, int i, int[] snowy, int[] bare, SnowCover cover)
    {
        spot.move(i);
        if (spot.getV() < 0)
        {
            SkyPainter.paint(spot, tone);
            snowy[i] = tone.getColor();
            bare[i] = snowy[i];
        }
        else
        {
            paintSnow(spot);
            rock.read(spot);
            snowy[i] = paintGround(spot, false);
            final double left = rocky;
            bare[i] = spot.isNear() ? paintGround(spot, true) : snowy[i];
            if (spot.isNear())
            {
                // Low rock goes under a deep snow, higher ones never do.
                final double hidden = DEEPEST * Maths.clamp(1.6 * (rocky - left), 0, 1);
                final double groomed = grooming.get(i);
                cover.set(i,
                          meadow.getSnowAltitude(spot, groomed),
                          Math.max(MeadowPainter.getSnowNeed(spot, groomed), hidden),
                          spot);
            }
        }
    }

    /**
     * Paint the ground at a pixel.
     * 
     * @param spot The pixel.
     * @param bare Whether there is no snow.
     * @return Its color.
     */
    private int paintGround(Spot spot, boolean bare)
    {
        final int index = spot.getIndex();
        tone.set(snow);
        if (bare)
        {
            meadow.paint(spot, tone);
        }
        else if (spot.isNear())
        {
            tone.mix(Ink.SNOW, 0.34 * grooming.get(index)).mix(Ink.SHADE, grooming.getMark(index));
        }
        rocky = rock.paint(spot, bare || !spot.isNear() ? 0 : DEEP, tone);
        if (spot.isNear() && lake.get(spot.getU(), spot.getV()) > 0.5)
        {
            paintWater(spot, bare);
        }
        paintCrest(index, spot.getV(), bare);
        tone.mix(Ink.HAZE, Maths.smooth(0.45, 3.1, spot.getV()) * 0.7);
        return tone.getColor();
    }

    /**
     * Paint the snow at a pixel: white in the sun, cooler where the slope turns away, blue in the shade.
     * 
     * @param spot The pixel.
     */
    private void paintSnow(Spot spot)
    {
        final double light = spot.getLight();
        final double stroke = spot.getStroke();
        sunny.set(Ink.SNOW_COOL)
             .mix(Ink.SHADE, 0.3)
             .mix(Ink.SNOW_COOL, Maths.smooth(-0.02, 0.1, light))
             .mix(Ink.SNOW, Maths.smooth(0.03, 0.27, light + stroke * 0.02) * (1 - 0.3 * spot.getHollow()));
        // Deeper where the slope turns well away, in the hollows and under the crests.
        final double ambient = 0.72 + 1.5 * light
                               - 0.34 * spot.getShadow()
                               + 0.2 * spot.getCurve()
                               + 0.07 * stroke
                               - 0.25 * Maths.smooth(0.5, 1.2, spot.getSlope());
        snow.set(Ink.DEEP)
            .mix(Ink.SHADE, Maths.smooth(0.08, 0.6, ambient))
            .mix(Ink.SNOW_COOL, 0.45 * Maths.smooth(0.6, 1.0, ambient))
            .mix(Ink.SHADE, 0.35 * Math.min(1, spot.getDetail()) * Maths.smooth(-0.6, 1, stroke))
            .mix(sunny, spot.getSunny());
    }

    /**
     * Paint the lake at a pixel.
     * 
     * @param spot The pixel.
     * @param bare Whether there is no snow on its ice.
     */
    private void paintWater(Spot spot, boolean bare)
    {
        tone.set(Ink.WATER_DARK).mix(Ink.WATER, 0.5 + 0.5 * spot.getNoise(Grain.WATER));
        if (!bare)
        {
            tone.mix(Ink.SNOW, 0.55 * Maths.smooth(0.45, 0.8, spot.getNoise(Grain.ICE)));
        }
    }

    /**
     * Paint a light line on the crests, and a darker one just behind them.
     * 
     * @param index The index of the pixel.
     * @param v The place it shows from front to back.
     * @param bare Whether there is no snow.
     */
    private void paintCrest(int index, double v, boolean bare)
    {
        final int row = Math.max(1, (int) Math.round(panorama.getZoom() / 2)) * panorama.getWidth();
        if (index >= row && index < panorama.getWidth() * panorama.getHeight() - row)
        {
            final double over = panorama.getDepth(index - row);
            if (over - v > 0.02 || over < 0)
            {
                tone.mix(Ink.SNOW, bare ? 0.2 : 0.5);
            }
            if (v - panorama.getDepth(index + row) > 0.03)
            {
                tone.mix(Ink.DEEP, 0.3);
            }
        }
    }
}
