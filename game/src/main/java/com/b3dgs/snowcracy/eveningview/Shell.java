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
package com.b3dgs.snowcracy.eveningview;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * A rocket of the fireworks: it rises, opens, and its sparks fall. Each spark is found again from its index and the
 * time, so nothing is kept for it.
 */
final class Shell
{
    /** The time to rise, in seconds. */
    static final double RISE = 1;
    /** The most sparks of a kind. */
    private static final int MOST = 64;
    /** The turn from a spark to the next one, which spreads them evenly over a ball. */
    private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));
    /** The directions of the sparks: column, then line. */
    private static final double[] TURNS = createTurns();
    /** The colors. */
    private static final int[] COLORS =
    {
        0xFFFF4A4A, 0xFF4AA8FF, 0xFF58E07A, 0xFFFFC23D, 0xFFC77BFF, 0xFFFF7AC0, 0xFF4BE3E0
    };
    /** The color of the gold sparks. */
    private static final int GOLD = 0xFFFFB347;
    /** The color of the white ones. */
    private static final int WHITE = 0xFFFFF4DC;
    /** How near the middle a rocket leaves at least, against where it opens. */
    private static final double NEAR = 1.0 / 3;
    /** How much the air slows the sparks, for each second. */
    private static final double DRAG = 2.7;
    /** How much they fall, in units for each square second. */
    private static final double WEIGHT = 17;
    /** The time between two places of a trail, in seconds. */
    private static final double STEP = 0.045;
    /** The side of a spark, in units. */
    private static final double SPARK = 13;
    /** The least side of a spark, in pixels. */
    private static final double LEAST = 3;
    /** How flat a ring is. */
    private static final double FLAT = 0.38;
    /** One spark out of this number is in the heart. */
    private static final int HEART = 4;
    /** How wide the heart is. */
    private static final double HEART_SIZE = 0.42;
    /** The time of the flash, in seconds. */
    private static final double FLASH = 0.7;
    /** How wide the flash is, against the sparks. */
    private static final double FLASH_SIZE = 2.6;
    /** How strong the flash is. */
    private static final double FLASH_LIGHT = 0.7;
    /** How wide the light of a spark is, against it. */
    private static final double HALO_SIZE = 3.2;
    /** How strong it is. */
    private static final double HALO = 0.4;
    /** How wide its light on the mountain is, against the sparks. */
    private static final double LIGHT_SIZE = 9;
    /** How strong this light is. */
    private static final double LIGHT = 0.36;
    /** The marks of the trail of a rocket that rises. */
    private static final int TAIL = 9;
    /** How fast the sparks twinkle. */
    private static final double TWINKLE = 21;
    /** Keeps the sparks from twinkling together. */
    private static final double APART = 2.1;

    /** How it opens. */
    private ShellKind kind = ShellKind.BALL;
    /** The time since it left, in seconds. */
    private double age = Double.MAX_VALUE;
    /** The color of most of its sparks. */
    private int color;
    /** The color of its heart. */
    private int inside;
    /** Where it leaves, in units to the right of the middle. */
    private double start;
    /** Where it opens, in units to the right of the middle. */
    private double side;
    /** How high it opens, in units. */
    private double height;
    /** How wide it opens, in units. */
    private double radius;
    /** How its sparks are turned, as a cosine. */
    private double cos;
    /** How its sparks are turned, as a sine. */
    private double sin;

    /**
     * Create a rocket, not seen yet.
     */
    Shell()
    {
        super();
    }

    /**
     * Spread the directions of the sparks.
     * 
     * @return The cosine and the sine of each one.
     */
    private static double[] createTurns()
    {
        final double[] turns = new double[2 * MOST];
        for (int i = 0; i < MOST; i++)
        {
            turns[2 * i] = Maths.cos(GOLDEN * i);
            turns[2 * i + 1] = Maths.sin(GOLDEN * i);
        }
        return turns;
    }

    /**
     * Launch the rocket.
     * 
     * @param next How it opens.
     * @param random The random numbers of what is seen only.
     * @param place Where it may open.
     */
    void launch(ShellKind next, RandomSource random, Fireworks.Range place)
    {
        kind = next;
        age = 0;
        side = Maths.mix(-place.spread(), place.spread(), random.nextDouble());
        start = side * Maths.mix(NEAR, 2 * NEAR, random.nextDouble());
        height = Maths.mix(place.low(), place.high(), random.nextDouble());
        radius = place.size();
        final double turn = 2 * Math.PI * random.nextDouble();
        cos = Maths.cos(turn);
        sin = Maths.sin(turn);
        color = switch (kind)
        {
            case WILLOW -> GOLD;
            case GLITTER -> WHITE;
            default -> COLORS[random.nextInt(0, COLORS.length - 1)];
        };
        inside = kind == ShellKind.WILLOW ? GOLD : COLORS[random.nextInt(0, COLORS.length - 1)];
    }

    /**
     * Let it fly.
     * 
     * @param seconds The duration of the step, in seconds.
     * @return <code>true</code> if it opens in this step.
     */
    boolean update(double seconds)
    {
        final boolean rising = age < RISE;
        if (isSeen())
        {
            age += seconds;
        }
        return rising && age >= RISE;
    }

    /**
     * Tell whether something of it is seen.
     * 
     * @return <code>true</code> until its last spark is gone.
     */
    boolean isSeen()
    {
        return age < RISE + kind.getLife();
    }

    /**
     * Get how it opens.
     * 
     * @return The kind.
     */
    ShellKind getKind()
    {
        return kind;
    }

    /**
     * Forget it.
     */
    void clear()
    {
        age = Double.MAX_VALUE;
    }

    /**
     * Draw its light on the mountain.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param x The column of the middle, in pixels.
     * @param y The line the rockets leave, in pixels.
     * @param unit The unit, in pixels.
     */
    void drawLight(CommandBuffer commands, EveningPictures pictures, double x, double y, double unit)
    {
        final double open = age - RISE;
        if (open >= 0 && isSeen())
        {
            final double left = 1 - open / kind.getLife();
            pictures.drawGlow(commands,
                              x + side * unit,
                              y - height * unit,
                              LIGHT_SIZE * radius * unit,
                              color,
                              LIGHT * left * left);
        }
    }

    /**
     * Draw it.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param x The column of the middle, in pixels.
     * @param y The line the rockets leave, in pixels.
     * @param unit The unit, in pixels.
     */
    void draw(CommandBuffer commands, EveningPictures pictures, double x, double y, double unit)
    {
        if (age < RISE)
        {
            rise(commands, pictures, x, y, unit);
        }
        else if (isSeen())
        {
            final double open = age - RISE;
            final double middle = x + side * unit;
            final double line = y - height * unit;
            if (open < FLASH)
            {
                final double left = 1 - open / FLASH;
                pictures.drawGlow(commands, middle, line, FLASH_SIZE * radius * unit, color, FLASH_LIGHT * left * left);
            }
            for (int i = 0; i < kind.getSparks(); i++)
            {
                drawSpark(commands, pictures, i, middle, line, unit);
            }
        }
    }

    /**
     * Draw the rocket that rises.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param x The column of the middle, in pixels.
     * @param y The line it leaves, in pixels.
     * @param unit The unit, in pixels.
     */
    private void rise(CommandBuffer commands, EveningPictures pictures, double x, double y, double unit)
    {
        for (int i = 0; i < TAIL; i++)
        {
            final double time = (age - i * STEP / 2) / RISE;
            if (time > 0)
            {
                // It is fast first, then slower up to its top.
                final double way = time * (2 - time);
                final double left = 1 - (double) i / TAIL;
                pictures.drawStar(commands,
                                  x + Maths.mix(start, side, way) * unit,
                                  y - height * way * unit,
                                  Math.max(LEAST, SPARK * left * unit),
                                  GOLD,
                                  left * left);
            }
        }
    }

    /**
     * Draw a spark with its trail.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param index The index of the spark.
     * @param x The column where the rocket opened, in pixels.
     * @param y The line where it did, in pixels.
     * @param unit The unit, in pixels.
     */
    private void drawSpark(CommandBuffer commands,
                           EveningPictures pictures,
                           int index,
                           double x,
                           double y,
                           double unit)
    {
        final boolean inner = isInner(index);
        final boolean ring = kind == ShellKind.RING && !inner;
        // The sparks are spread over a ball, seen from the side.
        final double depth = 1 - (2 * index + 1.0) / kind.getSparks();
        final double wide = ring ? 1 : Math.sqrt(1 - depth * depth);
        final double first = TURNS[2 * index] * wide;
        final double second = TURNS[2 * index + 1] * wide * (ring ? FLAT : 1);
        final double size = radius * kind.getSize() * (inner ? HEART_SIZE : 1) * unit;
        final double right = (first * cos - second * sin) * size;
        final double down = (first * sin + second * cos) * size;
        final int tint = inner ? inside : color;
        final int trail = Math.min(kind.getTrail(), 1 + (int) ((age - RISE) / STEP));
        final double brightness = kind == ShellKind.GLITTER ? twinkle(index) : 1;
        for (int i = 0; i < trail; i++)
        {
            final double time = age - RISE - i * STEP;
            final double way = 1 - Maths.exp(-DRAG * time);
            final double left = 1 - time / kind.getLife();
            final double shown = 1 - (double) i / kind.getTrail();
            final double column = x + right * way;
            final double line = y + down * way + WEIGHT * time * time * unit;
            final double across = Math.max(LEAST, SPARK * (1 + shown) / 2 * unit);
            final double alpha = brightness * shown * Math.sqrt(Math.max(0, left));
            if (i == 0)
            {
                pictures.drawGlow(commands, column, line, HALO_SIZE * across, tint, HALO * way * alpha);
            }
            pictures.drawStar(commands, column, line, across, tint, alpha);
        }
    }

    /**
     * Tell whether a spark is in the heart.
     * 
     * @param index The index of the spark.
     * @return <code>true</code> if it is.
     */
    private boolean isInner(int index)
    {
        return (kind == ShellKind.BALL || kind == ShellKind.RING) && index % HEART == 0;
    }

    /**
     * Get the light of a spark that twinkles.
     * 
     * @param index The index of the spark.
     * @return The light, from 0 to 1.
     */
    private double twinkle(int index)
    {
        return (1 + Maths.sin(TWINKLE * age + APART * index)) / 2;
    }
}
