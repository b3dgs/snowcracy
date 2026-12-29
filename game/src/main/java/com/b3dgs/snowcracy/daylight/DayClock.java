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
package com.b3dgs.snowcracy.daylight;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * The hour the sky shows. A day of the game goes from nine in the morning to the next one, and its night passes faster.
 * When the days pass faster than the eye can follow, the sky turns at its own pace and joins the days again later.
 */
final class DayClock
{
    /** The most turns of the sky in a second. */
    static final double FASTEST = 1.2;
    /** The most days in a second with whole nights. */
    static final double CALM = 0.13;
    /** The hour of the middle of the day, in days: half past twelve. */
    private static final double NOON = 12.5 / 24;
    /** How much faster the night passes than the day. */
    private static final double HURRY = 0.6;
    /** What is passed of a day of the clock at nine in the morning, against the middle of the day. */
    private static final double MORNING = -0.2415;
    /** How fast the pace is followed, in shares of what is left per second. */
    private static final double SPEED = 4;

    /** The day of the game and what is passed of it. */
    private double target;
    /** The same shown by the sky. */
    private double shown;
    /** How many days pass in a second. */
    private double pace;

    /**
     * Create the clock.
     */
    DayClock()
    {
        super();
    }

    /**
     * Show a time at once.
     * 
     * @param days The days since the first one, with what is passed of this one.
     */
    void set(double days)
    {
        target = days;
        shown = days;
        pace = 0;
    }

    /**
     * Follow the days.
     * 
     * @param seconds The duration of the step, in seconds.
     * @param days The days since the first one, with what is passed of this one, never less than before.
     */
    void update(double seconds, double days)
    {
        pace += ((days - target) / seconds - pace) * Math.min(1, SPEED * seconds);
        target = days;
        // Whole days are skipped, one is kept while the days run ahead, so that the sky never waits for them.
        final double kept = pace > FASTEST ? 1 : 0;
        shown += Math.max(0, Math.floor(target - shown) - kept);
        shown += Math.min(target - shown, FASTEST * seconds);
    }

    /**
     * Get the time shown.
     * 
     * @return The days of the sun since the first midnight.
     */
    double getTime()
    {
        final double day = Math.floor(shown);
        final double turn = MORNING + shown - day;
        return day + NOON + turn - HURRY * Maths.sin(2 * Math.PI * turn) / (2 * Math.PI);
    }

    /**
     * Get how much of the night is shown: less when the days pass fast, since the map must not blink.
     * 
     * @return The share, from 0 to 1.
     */
    double getDepth()
    {
        return Math.min(1, CALM / Math.max(CALM, pace));
    }
}
