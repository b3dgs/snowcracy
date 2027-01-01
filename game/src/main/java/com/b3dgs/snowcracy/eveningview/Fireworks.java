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

import java.util.function.Consumer;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The fireworks: rockets that leave one after the other, then a lot of them together at the end.
 */
final class Fireworks
{
    /** The most rockets at a time. */
    static final int MOST = 14;
    /** The time between two rockets, in seconds. */
    private static final double PAUSE = 0.6;
    /** The same at the end. */
    private static final double HURRY = 0.24;
    /** The part of the fireworks after which the end starts. */
    private static final double FINALE = 0.68;
    /** The part after which no rocket leaves. */
    private static final double LAST = 0.93;
    /** How much the time between two rockets changes. */
    private static final double CHANGE = 0.6;
    /** The least time between two sounds of the same kind, in seconds. */
    private static final double QUIET = 0.3;
    /** The kinds. */
    private static final ShellKind[] KINDS = ShellKind.values();

    /** Plays the sounds. */
    private final Consumer<Effect> sounds;
    /** The random numbers of what is seen only. */
    private final RandomSource random = new RandomSource(1);
    /** The rockets. */
    private final Shell[] shells = new Shell[MOST];
    /** The time before the next rocket, in seconds. */
    private double wait;
    /** The time since the last rocket heard, in seconds. */
    private double silence;
    /** The time since the last one heard to open, in seconds. */
    private double calm;
    /** The kind of the last rocket. */
    private int latest;

    /**
     * Create the fireworks.
     * 
     * @param sounds Plays the sounds.
     */
    Fireworks(Consumer<Effect> sounds)
    {
        super();
        this.sounds = sounds;
        for (int i = 0; i < shells.length; i++)
        {
            shells[i] = new Shell();
        }
    }

    /**
     * Let the rockets fly.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param share How far the fireworks are, from 0 to 1, out of them when no rocket leaves.
     * @param place Where the rockets may go.
     */
    void update(double seconds, double share, Range place)
    {
        silence += seconds;
        calm += seconds;
        for (final Shell shell : shells)
        {
            if (shell.update(seconds) && calm > QUIET)
            {
                calm = 0;
                sounds.accept(Effect.BURST);
                if (shell.getKind() == ShellKind.WILLOW)
                {
                    sounds.accept(Effect.CRACKLE);
                }
            }
        }
        wait -= seconds;
        if (share >= 0 && share < LAST && wait <= 0)
        {
            launch(place);
            wait = (share < FINALE ? PAUSE : HURRY) * Maths.mix(1 - CHANGE, 1 + CHANGE, random.nextDouble());
        }
    }

    /**
     * Launch a rocket, unless too many are seen.
     * 
     * @param place Where it may go.
     */
    private void launch(Range place)
    {
        for (final Shell shell : shells)
        {
            if (!shell.isSeen())
            {
                // Never twice the same one.
                latest = (latest + random.nextInt(1, KINDS.length - 1)) % KINDS.length;
                shell.launch(KINDS[latest], random, place);
                if (silence > QUIET)
                {
                    silence = 0;
                    sounds.accept(Effect.ROCKET);
                }
                return;
            }
        }
    }

    /**
     * Get the number of rockets seen.
     * 
     * @return The count.
     */
    int getCount()
    {
        int count = 0;
        for (final Shell shell : shells)
        {
            count += shell.isSeen() ? 1 : 0;
        }
        return count;
    }

    /**
     * Forget the rockets.
     */
    void clear()
    {
        for (final Shell shell : shells)
        {
            shell.clear();
        }
        wait = 0;
    }

    /**
     * Draw the light of the rockets on the mountain.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param x The column of the middle, in pixels.
     * @param y The line they leave, in pixels.
     * @param unit The unit, in pixels.
     */
    void drawLight(CommandBuffer commands, EveningPictures pictures, double x, double y, double unit)
    {
        for (final Shell shell : shells)
        {
            shell.drawLight(commands, pictures, x, y, unit);
        }
    }

    /**
     * Draw the rockets.
     * 
     * @param commands The frame.
     * @param pictures The pictures.
     * @param x The column of the middle, in pixels.
     * @param y The line they leave, in pixels.
     * @param unit The unit, in pixels.
     */
    void draw(CommandBuffer commands, EveningPictures pictures, double x, double y, double unit)
    {
        for (final Shell shell : shells)
        {
            shell.draw(commands, pictures, x, y, unit);
        }
    }

    /**
     * Where the rockets may open.
     * 
     * @param spread How far from the middle, in units.
     * @param low How high at least, in units.
     * @param high How high at most, in units.
     * @param size How wide they open, in units.
     */
    record Range(double spread, double low, double high, double size)
    {
        // Values only.
    }
}
