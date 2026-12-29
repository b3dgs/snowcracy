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

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The gusts of wind, drawn as long strokes that cross the map. A breeze has none.
 */
final class GustLayer
{
    /** The gusts from which the wind is seen, in kilometers per hour. */
    static final double SEEN = 30;
    /** The gusts of the strongest wind shown, in kilometers per hour. */
    private static final double STRONGEST = 90;
    /** The strokes that start each second in the strongest wind. */
    private static final double RATE = 10;
    /** The most strokes. */
    private static final int CAPACITY = 32;
    /** How long a stroke lasts, in seconds. */
    private static final ParticleRange LIFE = new ParticleRange(1.4, 2.4);
    /** The length of a stroke, in units. */
    private static final ParticleRange LENGTH = new ParticleRange(3.2, 5.6);
    /** The speed of a stroke, in units per second. */
    private static final ParticleRange SPEED = new ParticleRange(2.5, 4.5);
    /** How opaque a stroke is at its middle. */
    private static final double OPACITY = 1;
    /** Brings the middle of a stroke that comes and goes to 1. */
    private static final double PEAK = 4;

    /** The picture of the strokes. */
    private final WeatherPicture picture;
    /** Smooths them. */
    private final Material smooth;
    /** The view. */
    private final WeatherView view;
    /** The particles. */
    private final ParticleEmitter emitter;
    /** The part of a stroke still to start. */
    private double owed;
    /** How opaque they are in this frame. */
    private double shown;
    /** The light on it. */
    private int light;

    /**
     * Create the layer.
     * 
     * @param picture The picture of the strokes.
     * @param smooth Smooths them.
     * @param view The view.
     * @param textures The textures of the renderer.
     */
    GustLayer(WeatherPicture picture, Material smooth, WeatherView view, TextureStore textures)
    {
        super();
        this.picture = picture;
        this.smooth = smooth;
        this.view = view;
        emitter = new ParticleEmitter(new ParticleDefinitionBuilder().direction(0, 0)
                                                                     .speed(SPEED)
                                                                     .life(LIFE)
                                                                     .size(LENGTH, LENGTH)
                                                                     .build(),
                                      CAPACITY,
                                      new RandomSource(CAPACITY),
                                      textures);
    }

    /**
     * Let the wind blow.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param gusts The gusts, in kilometers per hour.
     */
    void update(double seconds, double gusts)
    {
        owed += seconds * RATE * Maths.clamp((gusts - SEEN) / (STRONGEST - SEEN), 0, 1);
        final int count = (int) owed;
        owed -= count;
        emitter.setPosition(view.getLeft() + view.getWidth() / 2, view.getBottom() + WeatherView.HEIGHT / 2);
        emitter.burst(count, view.getWidth(), WeatherView.HEIGHT);
        emitter.update(seconds);
    }

    /**
     * Get the number of strokes.
     * 
     * @return The count.
     */
    int getCount()
    {
        return emitter.getCount();
    }

    /**
     * Draw the strokes.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param strength How much of them is shown, from 0 to 1.
     * @param tint The light on it.
     */
    void draw(CommandBuffer commands, double alpha, double strength, int tint)
    {
        shown = OPACITY * strength;
        light = tint;
        emitter.render(commands, view.getUnit(), view.getOffsetX(), view.getOffsetY(), alpha, this::paint);
    }

    /**
     * Release the particles.
     */
    void close()
    {
        emitter.close();
    }

    /**
     * Draw a stroke, which comes and goes softly.
     * 
     * @param commands The frame.
     * @param source The particles.
     * @param index The index of the particle.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     */
    private void paint(CommandBuffer commands, ParticleEmitter source, int index, double x, double y)
    {
        final double share = source.getParticles().getShare(index);
        final double size = source.getParticles().getSize(index);
        final float scale = (float) (size * view.getUnit() / picture.width());
        commands.add(picture.texture(),
                     0,
                     WeatherPicture.getCell(size) * picture.height(),
                     picture.width(),
                     picture.height())
                .pivot((float) (picture.width() / 2.0), (float) (picture.height() / 2.0))
                .position((float) x, (float) y)
                .scale(scale, scale)
                .alpha((float) (shown * PEAK * share * (1 - share)))
                .tint(light)
                .material(smooth);
    }
}
