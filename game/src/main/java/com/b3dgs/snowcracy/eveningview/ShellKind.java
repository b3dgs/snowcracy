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

/**
 * How a rocket of the fireworks opens.
 */
enum ShellKind
{
    // CHECKSTYLE OFF: MagicNumber (the look of each kind)
    /** A ball of one color, with a heart of another one. */
    BALL(64, 1.7, 4, 1),
    /** Gold sparks that fall slowly and leave long trails. */
    WILLOW(44, 3.0, 9, 1.15),
    /** A ring around a small heart. */
    RING(40, 1.6, 3, 0.95),
    /** White sparks that twinkle. */
    GLITTER(56, 2.1, 2, 0.9);
    // CHECKSTYLE ON: MagicNumber

    /** The sparks. */
    private final int sparks;
    /** How long they last, in seconds. */
    private final double life;
    /** How many times each one is drawn, along its trail. */
    private final int trail;
    /** How wide it opens, against a ball. */
    private final double size;

    /**
     * Create a kind.
     * 
     * @param sparks The sparks.
     * @param life How long they last, in seconds.
     * @param trail How many times each one is drawn.
     * @param size How wide it opens.
     */
    ShellKind(int sparks, double life, int trail, double size)
    {
        this.sparks = sparks;
        this.life = life;
        this.trail = trail;
        this.size = size;
    }

    /**
     * Get the sparks.
     * 
     * @return The count.
     */
    int getSparks()
    {
        return sparks;
    }

    /**
     * Get how long the sparks last.
     * 
     * @return The time, in seconds.
     */
    double getLife()
    {
        return life;
    }

    /**
     * Get how many times each spark is drawn, along its trail.
     * 
     * @return The count.
     */
    int getTrail()
    {
        return trail;
    }

    /**
     * Get how wide it opens.
     * 
     * @return The size, 1 for a ball.
     */
    double getSize()
    {
        return size;
    }
}
