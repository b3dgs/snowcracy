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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.Test;

/**
 * Test {@link Pause}.
 */
final class PauseTest
{
    /** The time given, in nanoseconds. */
    private long time;
    /** How many times the clock was read: once in a slice, once more after a stop. */
    private int reads;

    /**
     * Create the test.
     */
    PauseTest()
    {
        super();
    }

    /**
     * Read the clock.
     * 
     * @return The time, in nanoseconds.
     */
    private long read()
    {
        reads++;
        return time;
    }

    /**
     * Test that a slice goes on until its end, and that the next one starts after the stop.
     */
    @Test
    void testSlice()
    {
        final Pause pause = new Pause(this::read);
        assertEquals(1, reads);
        time = Pause.SLICE - 1;
        pause.take();
        assertEquals(2, reads);
        time = Pause.SLICE;
        pause.take();
        assertEquals(4, reads);
        time = 2 * Pause.SLICE - 1;
        pause.take();
        assertEquals(5, reads);
        time = 2 * Pause.SLICE;
        pause.take();
        assertEquals(7, reads);
    }

    /**
     * Test that the pauses of an update step never stop: they wait for no permit, so the one given is still there.
     */
    @Test
    void testNone()
    {
        LockSupport.unpark(Thread.currentThread());
        for (final long end = System.nanoTime() + 2 * Pause.SLICE; System.nanoTime() < end;)
        {
            Pause.NONE.take();
        }
        final long start = System.nanoTime();
        LockSupport.parkNanos(TimeUnit.SECONDS.toNanos(5));
        assertTrue(System.nanoTime() - start < TimeUnit.SECONDS.toNanos(4));
    }

    /**
     * Test that the clock is read at the start of each row only.
     */
    @Test
    void testRows()
    {
        final Pause pause = new Pause(this::read);
        for (int i = 0; i < 12; i++)
        {
            pause.take(i, 4);
        }
        assertEquals(4, reads);
    }
}
