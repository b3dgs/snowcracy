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
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Material;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.scenery.Precipitation;

/**
 * The snow or the rain that falls in front of the map: the snow over the high ground, the rain over the low one, as the
 * temperature says.
 */
final class FallLayer
{
    /** The most flakes or drops: more than a very wide display shows on the worst day. */
    private static final int CAPACITY = 4096;
    /** The degrees of half a turn. */
    private static final double HALF_TURN = 180;
    /** What is too pale to be drawn. */
    private static final double LEAST = 0.02;
    /** How much faster than the small ones the large flakes and drops fall. */
    private static final double SPREAD = 0.25;

    /** What falls. */
    private final FallKind kind;
    /** Its picture. */
    private final WeatherPicture picture;
    /** Smooths it. */
    private final Material smooth;
    /** The view. */
    private final WeatherView view;
    /** The air. */
    private final Air air;
    /** The particles. */
    private final ParticleEmitter emitter;
    /** Spreads them over the display. */
    private final Precipitation precipitation;
    /** How opaque they are in this frame. */
    private double opacity;
    /** How they lean in this frame, in degrees. */
    private float angle;
    /** The light on it. */
    private int light;

    /**
     * Create the layer.
     * 
     * @param kind What falls.
     * @param picture Its picture.
     * @param smooth Smooths it.
     * @param view The view.
     * @param air The air.
     * @param textures The textures of the renderer.
     */
    FallLayer(FallKind kind,
              WeatherPicture picture,
              Material smooth,
              WeatherView view,
              Air air,
              TextureStore textures)
    {
        super();
        this.kind = kind;
        this.picture = picture;
        this.smooth = smooth;
        this.view = view;
        this.air = air;
        emitter = new ParticleEmitter(kind.createDefinition(), CAPACITY, new RandomSource(kind.ordinal()), textures);
        precipitation = new Precipitation(emitter);
        precipitation.setFallSpread(SPREAD);
    }

    /**
     * Let it fall.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    void update(double seconds)
    {
        precipitation.setDensity(air.get(AirValue.FALL) * kind.getDensity());
        emitter.setWind(kind.getWind(air.get(AirValue.GUSTS)), 0);
        precipitation.update(seconds, view.getLeft(), view.getBottom(), view.getWidth(), WeatherView.HEIGHT);
    }

    /**
     * Forget what falls: the next weather fills the display at once.
     */
    void clear()
    {
        precipitation.clear();
    }

    /**
     * Get the number of flakes or drops.
     * 
     * @return The count, those that are not drawn included.
     */
    int getCount()
    {
        return emitter.getCount();
    }

    /**
     * Draw what falls.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param strength How much of it is shown, from 0 to 1.
     * @param tint The light on it.
     */
    void draw(CommandBuffer commands, double alpha, double strength, int tint)
    {
        opacity = kind.getOpacity() * strength;
        light = tint;
        final double lean = Math.atan2(kind.getWind(air.get(AirValue.GUSTS)), kind.getSpeed());
        angle = kind.isSnow() ? 0 : (float) (lean * HALF_TURN / Math.PI);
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
     * Draw a flake or a drop.
     * 
     * @param commands The frame.
     * @param source The particles.
     * @param index The index of the particle.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     */
    private void paint(CommandBuffer commands, ParticleEmitter source, int index, double x, double y)
    {
        if (!view.contains(x, y))
        {
            return;
        }
        final double share = air.getSnowShare(view.getAltitude(x, y));
        final double shown = opacity * (kind.isSnow() ? share : 1 - share);
        if (shown > LEAST)
        {
            final double size = source.getParticles().getSize(index);
            final float scale = (float) (size * view.getUnit() / picture.height());
            commands.add(picture.texture(),
                         WeatherPicture.getCell(size) * picture.width(),
                         0,
                         picture.width(),
                         picture.height())
                    .pivot((float) (picture.width() / 2.0), (float) (picture.height() / 2.0))
                    .position((float) x, (float) y)
                    .scale((float) (scale * kind.getWidth()), scale)
                    .rotation(angle)
                    .alpha((float) shown)
                    .tint(light)
                    .material(smooth);
        }
    }
}
