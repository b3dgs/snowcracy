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

package com.b3dgs.snowcracy.avalancheview;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.graphics.ParticleDefinition;
import com.b3dgs.lionengine.graphics.ParticleDefinitionBuilder;
import com.b3dgs.lionengine.graphics.ParticleEmitter;
import com.b3dgs.lionengine.graphics.ParticleRange;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * An avalanche: the snow breaks, comes down in a cloud, and leaves its track on the slope.
 */
final class Slide
{
    /** The most puffs of its cloud. */
    private static final int PUFFS = 192;
    /** The puffs born in a second. */
    private static final double RATE = 46;
    /** The shortest and the longest life of a puff, in seconds. */
    private static final ParticleRange LIFE = new ParticleRange(1.6, 3.4);
    /** The size of a puff when it is born, in widths of the avalanche. */
    private static final ParticleRange SIZE = new ParticleRange(0.5, 0.95);
    /** How many times larger it gets. */
    private static final double GROWTH = 1.9;
    /** How fast a puff leaves the others, in widths of the avalanche for each second. */
    private static final ParticleRange SPEED = new ParticleRange(0, 0.28);
    /** How fast the air stops a puff, per second. */
    private static final double DRAG = 1.1;
    /** How the cloud rises, in widths of the avalanche per second, each second. */
    private static final double RISE = 0.16;
    /** How much of the speed of the snow a puff takes. */
    private static final double CARRIED = 0.45;
    /** How far behind the front the puffs are born, in shares of the way. */
    private static final double TAIL = 0.3;
    /** The part of the life of a puff in which it appears. */
    private static final double BIRTH = 0.1;
    /** Spreads the sizes of the puffs over the looks. */
    private static final double SPREAD = 7919;
    /** The most a puff is turned to a side, in degrees. */
    private static final double TURN = 25;
    /** The degrees of a whole turn: a puff goes any way. */
    private static final double WHOLE = 360;
    /** How flat the place where the puffs are born is. */
    private static final double FLATNESS = 0.25;
    /** The time the snow takes to start and to stop, in seconds. */
    private static final double START = 2.6;
    /** How fast it goes, in meters per second: faster than a real one, which takes a minute. */
    private static final double PACE = 290;
    /** The distance between two pictures of the track, in meters. */
    private static final double PART = 50;
    /** How many times longer than this distance a picture is. */
    private static final double OVERLAP = 2.2;
    /** How wide the track is at its top, in widths of the avalanche. */
    private static final double NARROW = 0.75;
    /** How opaque the track is. */
    private static final double TRACK = 0.8;
    /** The width of the crown, in widths of the avalanche. */
    private static final double CROWN = 1.5;
    /** The height of the crown against its width. */
    private static final double CROWN_HEIGHT = 0.25;
    /** The time the crown takes to open, in seconds. */
    private static final double BREAK = 0.2;
    /** The heaps of snow at the bottom. */
    private static final int HEAPS = 14;
    /** Where they start, in shares of the way. */
    private static final double BOTTOM = 0.74;
    /** The size of a heap, in widths of the avalanche. */
    private static final double HEAP = 0.42;
    /** How much lower or higher the heaps are on the sides, in widths of the avalanche. */
    private static final double TILT = 0.3;
    /** Spreads the heaps, as no regular step does. */
    private static final double GOLDEN = 0.618034;
    /** The distance after which something appears behind the front, in meters. */
    private static final double APPEAR = 60;

    /** The pictures. */
    private final SlidePictures pictures;
    /** The random numbers. */
    private final RandomSource random = new RandomSource(0);
    /** The cloud, in pixels of the picture of the map, up from its top. */
    private final ParticleEmitter cloud;
    /** The way, <code>null</code> without an avalanche. */
    private SlidePath path;
    /** How far it goes, in meters. */
    private double length;
    /** How wide it is, in meters. */
    private double width;
    /** The time since the snow broke, in seconds. */
    private double time;
    /** The day it came down, with what was passed of it. */
    private double day;
    /** The part of a puff not born yet. */
    private double owed;
    /** The size of a pixel of the picture on the display. */
    private double zoom;
    /** How much of it is seen in this frame, from 0 to 1. */
    private double strength;

    /**
     * Create no avalanche.
     * 
     * @param pictures The pictures.
     * @param textures The textures of the renderer.
     */
    Slide(SlidePictures pictures, TextureStore textures)
    {
        super();
        this.pictures = pictures;
        cloud = new ParticleEmitter(createPuffs(1), PUFFS, random, textures);
    }

    /**
     * Define the puffs of the cloud.
     * 
     * @param side The width of the avalanche, in pixels of the picture.
     * @return The definition.
     */
    private static ParticleDefinition createPuffs(double side)
    {
        final ParticleRange size = new ParticleRange(SIZE.min() * side, SIZE.max() * side);
        return new ParticleDefinitionBuilder().speed(new ParticleRange(SPEED.min() * side, SPEED.max() * side))
                                              .direction(0, WHOLE)
                                              .drag(DRAG)
                                              .gravity(0, RISE * side)
                                              .life(LIFE)
                                              .size(size, size)
                                              .build();
    }

    /**
     * Let the snow break.
     * 
     * @param way The way.
     * @param distance How far it goes, in meters.
     * @param wide How wide it is, in meters.
     * @param now The day, with what is passed of it.
     */
    void start(SlidePath way, double distance, double wide, double now)
    {
        path = way;
        length = distance;
        width = wide;
        day = now;
        time = 0;
        owed = 0;
        random.reseed(Double.doubleToLongBits(now));
        cloud.clear();
        cloud.setDefinition(createPuffs(width * path.getScale()));
    }

    /**
     * Forget it.
     */
    void clear()
    {
        path = null;
        cloud.clear();
    }

    /**
     * Get the way.
     * 
     * @return The way, <code>null</code> without an avalanche.
     */
    SlidePath getPath()
    {
        return path;
    }

    /**
     * Get when it came down.
     * 
     * @return The day, with what was passed of it.
     */
    double getDay()
    {
        return day;
    }

    /**
     * Get the number of puffs of the cloud.
     * 
     * @return The count.
     */
    int getPuffs()
    {
        return cloud.getCount();
    }

    /**
     * Tell whether the snow still comes down, or its cloud is still in the air.
     * 
     * @return <code>false</code> if only the track is left.
     */
    boolean isMoving()
    {
        return path != null && (time < getDuration() || cloud.getCount() > 0);
    }

    /**
     * Get how long the snow comes down.
     * 
     * @return The time, in seconds.
     */
    double getDuration()
    {
        return START + length / PACE;
    }

    /**
     * Get how far the front of the snow is.
     * 
     * @return The distance, in meters.
     */
    double getFront()
    {
        return getFront(time);
    }

    /**
     * Get how far the front of the snow is at a time.
     * 
     * @param seconds The time since the snow broke, in seconds.
     * @return The distance, in meters.
     */
    private double getFront(double seconds)
    {
        return length * Maths.smooth(0, getDuration(), seconds);
    }

    /**
     * Let it come down.
     * 
     * @param seconds The duration of the step, in seconds.
     */
    void update(double seconds)
    {
        if (!isMoving())
        {
            return;
        }
        final double before = getFront(time);
        time += seconds;
        final double front = getFront(time);
        if (time < getDuration())
        {
            final double x = path.getX(front) - path.getX(before);
            final double y = path.getY(front) - path.getY(before);
            cloud.setVelocity(CARRIED * x / seconds, -CARRIED * y / seconds);
            final double side = width * path.getScale();
            owed += RATE * seconds;
            while (owed >= 1)
            {
                owed -= 1;
                final double back = random.nextDouble();
                final double place = Math.max(0, front - back * back * TAIL * length);
                cloud.setPosition(path.getX(place), -path.getY(place));
                cloud.burst(1, side / 2, side * FLATNESS);
            }
        }
        cloud.update(seconds);
    }

    /**
     * Draw the track it left.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param seen How much of it is seen, from 0 to 1.
     */
    void drawTrack(CommandBuffer commands, MapCamera camera, double seen)
    {
        final double front = getFront();
        final double side = width * path.getScale() * camera.getScale();
        final int parts = (int) (length / PART);
        for (int i = 0; i < parts; i++)
        {
            final double shown = Maths.smooth(0, APPEAR, front - i * PART);
            if (shown > 0)
            {
                drawPart(commands, camera, i, side, TRACK * shown * seen);
            }
        }
        for (int i = 0; i < HEAPS; i++)
        {
            final double across = (i * GOLDEN) % 1 - 1 / 2.0;
            // The snow goes further in the middle.
            final double place = length * Maths.mix(BOTTOM, 1, (i + 1.0) / HEAPS) - Math.abs(across) * width;
            final double size = side * HEAP * (1 + across * across);
            pictures.draw(commands,
                          SlidePictures.Kind.DEBRIS,
                          i % SlidePictures.LOOKS,
                          getX(camera, place) + across * side,
                          getY(camera, place) + (i * TILT % 1 - 1 / 2.0) * TILT * side,
                          size,
                          size,
                          0,
                          seen * Maths.smooth(0, APPEAR, front - place + APPEAR / 2));
        }
        pictures.draw(commands,
                      SlidePictures.Kind.CROWN,
                      0,
                      getX(camera, 0),
                      getY(camera, 0),
                      side * CROWN,
                      side * CROWN * CROWN_HEIGHT,
                      getAngle(0, PART) / 2,
                      seen * Maths.clamp(time / BREAK, 0, 1));
    }

    /**
     * Draw a part of the track.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param index The index of the part, 0 for the highest one.
     * @param side How wide the avalanche is, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    private void drawPart(CommandBuffer commands, MapCamera camera, int index, double side, double alpha)
    {
        final double from = index * PART;
        final double to = from + PART;
        final double high = Maths.length(path.getX(to) - path.getX(from), path.getY(to) - path.getY(from));
        pictures.draw(commands,
                      SlidePictures.Kind.TRACK,
                      index % SlidePictures.LOOKS,
                      getX(camera, from + PART / 2),
                      getY(camera, from + PART / 2),
                      side * Maths.mix(NARROW, 1, from / length),
                      Math.max(side / 2, high * camera.getScale() * OVERLAP),
                      getAngle(from, to),
                      alpha);
    }

    /**
     * Get how the way down is turned on the display.
     * 
     * @param from A place of the way, in meters.
     * @param to A lower one, in meters.
     * @return The angle from straight down, in degrees counter-clockwise.
     */
    private double getAngle(double from, double to)
    {
        final double right = path.getX(to) - path.getX(from);
        final double down = path.getY(to) - path.getY(from);
        return Math.toDegrees(Maths.angle(right, down));
    }

    /**
     * Draw its cloud.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param seen How much of it is seen, from 0 to 1.
     */
    void drawCloud(CommandBuffer commands, MapCamera camera, double alpha, double seen)
    {
        zoom = camera.getScale();
        strength = seen;
        cloud.render(commands, zoom, camera.getLeft(), camera.getTop(), alpha, this::paint);
    }

    /**
     * Draw a puff.
     * 
     * @param commands The frame.
     * @param source The puffs.
     * @param index The index of the puff.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     */
    private void paint(CommandBuffer commands, ParticleEmitter source, int index, double x, double y)
    {
        final double size = source.getParticles().getSize(index);
        final double age = source.getParticles().getShare(index);
        final double side = size * zoom * Maths.mix(1, GROWTH, age);
        pictures.draw(commands,
                      SlidePictures.Kind.POWDER,
                      (int) (size * SPREAD) % SlidePictures.LOOKS,
                      x,
                      y,
                      side,
                      side,
                      (size * SPREAD * SPREAD % 2 - 1) * TURN,
                      strength * Maths.smooth(0, BIRTH, age) * (1 - age * age));
    }

    /**
     * Get the column of a place of the way.
     * 
     * @param camera How the map is seen.
     * @param distance How far down the way it is, in meters.
     * @return The column, in pixels of the display.
     */
    private double getX(MapCamera camera, double distance)
    {
        return camera.getLeft() + path.getX(distance) * camera.getScale();
    }

    /**
     * Get the line of a place of the way.
     * 
     * @param camera How the map is seen.
     * @param distance How far down the way it is, in meters.
     * @return The line, in pixels of the display.
     */
    private double getY(MapCamera camera, double distance)
    {
        return camera.getTop() + path.getY(distance) * camera.getScale();
    }

    /**
     * Release the cloud.
     */
    void close()
    {
        cloud.close();
    }
}
