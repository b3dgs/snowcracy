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
package com.b3dgs.snowcracy.numeric;

import java.util.concurrent.locks.LockSupport;
import java.util.function.LongSupplier;

/**
 * Cuts a long computation into short slices. A page of a browser has one thread for everything: it draws its frames and
 * hears the player only when the computation stops for a moment. Elsewhere the loading worker has a thread of its own,
 * and the stops are too short to be noticed. They change nothing of what is computed.
 */
public final class Pause
{
    /** Never stops: for a short computation in an update step, where a stop would hold the game itself. */
    public static final Pause NONE = new Pause(() -> 0L);
    /** The time computed without a stop, in nanoseconds: a frame at 60 frames per second. */
    static final long SLICE = 16_000_000L;
    /** The shortest stop, in nanoseconds: a page waits a millisecond, and draws the frame it owes. */
    private static final long STOP = 1L;

    /** Gives the time, in nanoseconds. */
    private final LongSupplier clock;
    /** When the slice started, in nanoseconds. */
    private long start;

    /**
     * Create the pauses of a computation, which starts now.
     */
    public Pause()
    {
        this(System::nanoTime);
    }

    /**
     * Create the pauses of a computation, which starts now, with another clock.
     * 
     * @param clock Gives the time, in nanoseconds.
     */
    public Pause(LongSupplier clock)
    {
        super();
        this.clock = clock;
        start = clock.getAsLong();
    }

    /**
     * Stop for a moment if the slice is over. It reads the clock: call it for a row, not for a pixel.
     */
    public void take()
    {
        if (clock.getAsLong() - start >= SLICE)
        {
            LockSupport.parkNanos(STOP);
            start = clock.getAsLong();
        }
    }

    /**
     * Stop for a moment if the slice is over, at the start of a row only.
     * 
     * @param index The index of an item, row by row.
     * @param width The number of items of a row.
     */
    public void take(int index, int width)
    {
        if (index % width == 0)
        {
            take();
        }
    }
}
