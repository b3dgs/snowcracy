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
package com.b3dgs.snowcracy.map;

import com.b3dgs.lionengine.Checks;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * What is on the mountain when the player starts.
 * 
 * @param development How much of the resort generated with the area is there, in percent: with 0, the town alone.
 */
public record Start(int development)
{
    /** The most, in percent. */
    public static final int WHOLE = 100;
    /** The town alone: every lift and run is to plan. */
    public static final Start EMPTY = new Start(0);
    /** The whole resort. */
    public static final Start DEVELOPED = new Start(WHOLE);
    /** The name in a saved game. */
    private static final String KEY = "development";
    /** The name in the saved games of the first version, which had only the two starts. */
    private static final String OLD_KEY = "start";

    /**
     * Read a start from a saved game.
     * 
     * @param file What was written.
     * @return The start, the town alone if it is missing.
     * @throws IllegalArgumentException If it is not valid.
     */
    public static Start read(StateReader file)
    {
        final int old = "DEVELOPED".equals(file.getText(OLD_KEY, "")) ? WHOLE : 0;
        return new Start(file.getInt(KEY, old));
    }

    /**
     * Create the start.
     * 
     * @throws IllegalArgumentException If it is not from 0 to 100.
     */
    public Start
    {
        Checks.unit(development / (double) WHOLE, "Development");
    }

    /**
     * Write the start for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(KEY, development);
    }

    /**
     * Get how much of the resort is there.
     * 
     * @return The share, from 0 to 1.
     */
    public double getShare()
    {
        return development / (double) WHOLE;
    }
}
