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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.visitors.DayCrowding;

/**
 * Tells how crowded a lift or a run is.
 */
final class CrowdingText
{
    /** The percents in a whole. */
    private static final double PERCENT = 100;
    /** The tenths in one. */
    private static final int TENTHS = 10;

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    CrowdingText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell how full an open lift is.
     * 
     * @param lines The lines, completed.
     * @param crowding Where the skiers are.
     * @param index The index of the lift.
     */
    void addLift(List<String> lines, DayCrowding crowding, int index)
    {
        lines.add(format("crowding.lift",
                         Long.toString(Math.round(crowding.getUse(index) * PERCENT)),
                         strings.get(crowding.getLift(index).getKey())));
    }

    /**
     * Tell how close the skiers of an open run are, how close they can be, and what too many of them change.
     * 
     * @param lines The lines, completed.
     * @param crowding Where the skiers are.
     * @param index The index of the run.
     */
    void addRun(List<String> lines, DayCrowding crowding, int index)
    {
        lines.add(format("crowding.run",
                         Long.toString(Math.round(crowding.getDensity(index))),
                         Long.toString(Math.round(crowding.getComfort(index))),
                         strings.get(crowding.getRun(index).getKey())));
        final long tenths = Math.round(crowding.getRunDanger(index) * TENTHS);
        if (tenths > TENTHS)
        {
            lines.add(format("crowding.danger", tenths / TENTHS + "." + tenths % TENTHS));
        }
    }

    /**
     * Get a text with its values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
