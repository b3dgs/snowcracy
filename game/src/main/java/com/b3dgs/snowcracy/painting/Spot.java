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
import com.b3dgs.snowcracy.terrain.Sun;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What the picture shows at a pixel. It moves from pixel to pixel, so that nothing is created for each of them.
 */
final class Spot
{
    // CHECKSTYLE OFF: MagicNumber (weights of the light, each read once beside what it weighs)

    /** The view. */
    private final Panorama panorama;
    /** The noise of the area. */
    private final Noise noise;
    /** The light. */
    private final Sun sunlight;
    /** The relief of the ski area. */
    private final Relief near;
    /** The relief of the far ranges. */
    private final Relief far;
    /** The strokes of the brush. */
    private final Brush brush;
    /** How many times finer than the whole picture the details are, as a power of 2. */
    private final double detail;
    /** The light under which snow is in the shade. */
    private final double threshold;
    /** The noise of each grain. */
    private final GrainRow[] grains = new GrainRow[Grain.values().length];
    /** The index of the pixel. */
    private int index;
    /** The column on a picture of the reference size. */
    private double x;
    /** The line on a picture of the reference size. */
    private double y;
    /** The place from left to right. */
    private double u;
    /** The place from left to right on the first panel of the map. */
    private double mapU;
    /** The place from front to back. */
    private double v;
    /** The slope, in meters per meter. */
    private double slope;
    /** How much it goes up to the right, in meters per meter. */
    private double slopeX;
    /** How much it goes up to the back, in meters per meter. */
    private double slopeY;
    /** How much a small bump goes up to the right. */
    private double roughX;
    /** How much a small bump goes up to the back. */
    private double roughY;
    /** The altitude, in meters. */
    private double altitude;
    /** How much it is over the ground around it, from -1 to 1. */
    private double curve;
    /** How deep it is in a shadow, from 0 to 1. */
    private double shadow;
    /** The light over the threshold of the shade. */
    private double light;
    /** How much it is in the light, from 0 to 1. */
    private double sunny;

    /**
     * Create a spot.
     * 
     * @param subject What is painted.
     * @param near The relief of the ski area.
     * @param far The relief of the far ranges.
     * @param brush The strokes of the brush.
     */
    Spot(Subject subject, Relief near, Relief far, Brush brush)
    {
        super();
        panorama = subject.panorama();
        noise = subject.terrain().getNoise();
        sunlight = subject.terrain().getSun();
        this.near = near;
        this.far = far;
        this.brush = brush;
        threshold = sunlight.z() - 0.13;
        detail = Math.log(panorama.getZoom()) / Math.log(2);
        for (final Grain grain : Grain.values())
        {
            grains[grain.ordinal()] = new GrainRow(noise, panorama, grain, detail);
        }
    }

    /**
     * Move to a pixel.
     * 
     * @param pixel The index of the pixel.
     */
    void move(int pixel)
    {
        index = pixel;
        final int column = pixel % panorama.getWidth();
        final int line = panorama.getTop() + pixel / panorama.getWidth();
        x = (panorama.getMapLeft() + column) / panorama.getSize();
        y = line / panorama.getSize();
        v = panorama.getDepth(pixel);
        if (v >= 0)
        {
            u = panorama.getU(column + 0.5, v);
            mapU = panorama.getTerrain().getFirstU(u, v);
            read(v <= 1 ? near : far);
        }
    }

    /**
     * Read the relief.
     * 
     * @param relief The relief at the pixel.
     */
    private void read(Relief relief)
    {
        final double column = relief.heights().getColumn(u);
        final double row = relief.heights().getRow(v);
        if (detail > 0)
        {
            slopeX = relief.slopeX().sampleSmooth(column, row);
            slopeY = relief.slopeY().sampleSmooth(column, row);
            roughen();
        }
        else
        {
            slopeX = relief.slopeX().sample(column, row);
            slopeY = relief.slopeY().sample(column, row);
        }
        final double sharp = sunlight.getLight(slopeX + roughX, slopeY + roughY);
        final double soft = sunlight.getLight(relief.softX().sample(column, row) + 0.6 * roughX,
                                              relief.softY().sample(column, row) + 0.6 * roughY);
        slope = Maths.length(slopeX + 0.5 * roughX, slopeY + 0.5 * roughY);
        altitude = relief.heights().grid().sample(column, row);
        curve = relief.curves().sample(column, row);
        shadow = relief.shadows().sample(column, row);
        light = 0.45 * sharp + 0.55 * soft - threshold;
        // Light or shade: a clean edge, feathered along the way down by the brush.
        final double edge = light + getStroke() * 0.035 + 0.02 * getNoise(Grain.LIGHT);
        sunny = Maths.smooth(-0.085, 0.06, edge) * (1 - Maths.smooth(0.03, 0.22, shadow + 0.05 * getStroke()));
    }

    /**
     * Find the small bumps of the ground, finer than what was measured: steep ground is rough, gentle snow is smooth.
     */
    private void roughen()
    {
        roughX = 0;
        roughY = 0;
        final double steep = Maths.smooth(0.25, 1.1, Maths.length(slopeX, slopeY));
        // Nothing is finer than three pixels.
        final double finest = 3000 / panorama.getScale(v);
        final double strength = (0.035 + 0.26 * steep) * Math.min(1, detail);
        double size = v > 1 ? 80 : 26;
        int octave = 0;
        while (size > finest)
        {
            final double share = strength * Math.min(1, size / finest - 1);
            final double right = mapU * Terrain.SIZE / size + 17 * octave;
            final double back = v * Terrain.SIZE / size + 31 * octave;
            final int squareX = (int) Math.floor(right);
            final int squareY = (int) Math.floor(back);
            final double shareX = Maths.ease(right - squareX);
            final double shareY = Maths.ease(back - squareY);
            roughX += share * noise.get(squareX, squareY, shareX, shareY);
            roughY += share * noise.get(squareX + 97, squareY + 53, shareX, shareY);
            size *= 0.47;
            octave++;
        }
    }

    /**
     * Get how many times the details are twice finer than those of the whole picture.
     * 
     * @return The count, 0 on the whole picture.
     */
    double getDetail()
    {
        return detail;
    }

    /**
     * Get the pixel.
     * 
     * @return Its index.
     */
    int getIndex()
    {
        return index;
    }

    /**
     * Tell whether it shows the ski area.
     * 
     * @return <code>true</code> in the ski area, <code>false</code> on the far ranges.
     */
    boolean isNear()
    {
        return v <= 1;
    }

    /**
     * Get the column.
     * 
     * @return The column on a picture of the reference size.
     */
    double getX()
    {
        return x;
    }

    /**
     * Get the line.
     * 
     * @return The line on a picture of the reference size.
     */
    double getY()
    {
        return y;
    }

    /**
     * Get the place from left to right.
     * 
     * @return The place, in sides of the area.
     */
    double getU()
    {
        return u;
    }

    /**
     * Get the place from left to right on the first panel of the map, to read a noise that goes on over all the panels.
     * 
     * @return The place, in sides of the area.
     */
    double getMapU()
    {
        return mapU;
    }

    /**
     * Get the place from front to back.
     * 
     * @return The place, in sides of the area, under 0 in the sky.
     */
    double getV()
    {
        return v;
    }

    /**
     * Get the slope.
     * 
     * @return The slope, in meters per meter.
     */
    double getSlope()
    {
        return slope;
    }

    /**
     * Get how much it goes up to the right.
     * 
     * @return The slope, in meters per meter.
     */
    double getSlopeX()
    {
        return slopeX;
    }

    /**
     * Get how much it goes up to the back.
     * 
     * @return The slope, in meters per meter.
     */
    double getSlopeY()
    {
        return slopeY;
    }

    /**
     * Get the altitude.
     * 
     * @return The altitude, in meters.
     */
    double getAltitude()
    {
        return altitude;
    }

    /**
     * Get how much it is over the ground around it.
     * 
     * @return The share, from -1 in a hollow to 1 on a crest.
     */
    double getCurve()
    {
        return curve;
    }

    /**
     * Get how much it is in a hollow.
     * 
     * @return The share, from 0 to 1.
     */
    double getHollow()
    {
        return Maths.clamp(-curve, 0, 1);
    }

    /**
     * Get how deep it is in a shadow.
     * 
     * @return The share, from 0 in the light to 1.
     */
    double getShadow()
    {
        return shadow;
    }

    /**
     * Get the light it receives.
     * 
     * @return The light over the threshold of the shade, under 0 in the shade.
     */
    double getLight()
    {
        return light;
    }

    /**
     * Get how much it is in the light.
     * 
     * @return The share, from 0 to 1.
     */
    double getSunny()
    {
        return sunny;
    }

    /**
     * Get the stroke of the brush.
     * 
     * @return The stroke, about from -1 to 1.
     */
    double getStroke()
    {
        return brush.get(index);
    }

    /**
     * Get the noise of a grain.
     * 
     * @param grain The grain.
     * @return The noise, about from -1 to 1.
     */
    double getNoise(Grain grain)
    {
        final int width = panorama.getWidth();
        return grains[grain.ordinal()].get(index % width, index / width);
    }
}
