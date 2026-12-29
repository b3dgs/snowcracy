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
 * Paints the sky and the ground: snow in calm tones with clean shadows, bare ground, rock and water, hidden by the haze
 * in the distance.
 */
final class GroundPainter
{
    // CHECKSTYLE OFF: MagicNumber (weights of the colors, each read once beside what it weighs)

    /** What is painted. */
    private final Subject subject;
    /** The view. */
    private final Panorama panorama;
    /** The groomed snow. */
    private final Grooming grooming;
    /** The lake, from 0 to 1 in the water. */
    private final Field lake;
    /** Paints the ground under the snow line. */
    private final MeadowPainter meadow;
    /** Paints the rock. */
    private final RockPainter rock;
    /** The color of the pixel. */
    private final Tone tone = new Tone();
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
        meadow = new MeadowPainter(noise, subject.snowLine());
        rock = new RockPainter(noise, streaks);
    }

    /**
     * Paint every pixel.
     * 
     * @param spot Reads the relief.
     * @param pixels The pixels to set.
     */
    void paint(Spot spot, int[] pixels)
    {
        for (int i = 0; i < pixels.length; i++)
        {
            subject.terrain().getPause().take(i, panorama.getWidth());
            spot.move(i);
            if (spot.getV() < 0)
            {
                SkyPainter.paint(spot, tone);
            }
            else
            {
                paintGround(spot);
            }
            pixels[i] = tone.getColor();
        }
    }

    /**
     * Paint the ground at a pixel.
     * 
     * @param spot The pixel.
     */
    private void paintGround(Spot spot)
    {
        final int index = spot.getIndex();
        paintSnow(spot);
        if (spot.isNear())
        {
            final double groomed = grooming.get(index);
            if (subject.snowLine() > 0)
            {
                meadow.paint(spot, groomed, tone);
            }
            if (subject.isSnowy(spot.getAltitude() + 170))
            {
                tone.mix(Ink.SNOW, 0.34 * groomed);
            }
        }
        rock.paint(spot, rock.getStreaks().get(index % panorama.getWidth(), index / panorama.getWidth()), tone);
        if (spot.isNear() && lake.get(spot.getU(), spot.getV()) > 0.5)
        {
            paintWater(spot);
        }
        paintCrest(index, spot.getV());
        tone.mix(Ink.HAZE, Maths.smooth(0.45, 3.1, spot.getV()) * 0.7);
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
        tone.set(Ink.DEEP)
            .mix(Ink.SHADE, Maths.smooth(0.08, 0.6, ambient))
            .mix(Ink.SNOW_COOL, 0.45 * Maths.smooth(0.6, 1.0, ambient))
            .mix(sunny, spot.getSunny());
    }

    /**
     * Paint the lake at a pixel.
     * 
     * @param spot The pixel.
     */
    private void paintWater(Spot spot)
    {
        tone.set(Ink.WATER_DARK)
            .mix(Ink.WATER, 0.5 + 0.5 * spot.getNoise(60, 9))
            .mix(Ink.SNOW, 0.55 * Maths.smooth(0.45, 0.8, spot.getNoise(45, 5, 7)));
    }

    /**
     * Paint a light line on the crests, and a darker one just behind them.
     * 
     * @param index The index of the pixel.
     * @param v The place it shows from front to back.
     */
    private void paintCrest(int index, double v)
    {
        final int width = panorama.getWidth();
        if (index >= width && index < width * (panorama.getHeight() - 1))
        {
            final double over = panorama.getDepth(index - width);
            if (over - v > 0.02 || over < 0)
            {
                tone.mix(Ink.SNOW, 0.5);
            }
            if (v - panorama.getDepth(index + width) > 0.03)
            {
                tone.mix(Ink.DEEP, 0.3);
            }
        }
    }
}
