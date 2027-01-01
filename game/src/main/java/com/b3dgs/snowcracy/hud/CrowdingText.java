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
import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.visitors.DayCrowding;
import com.b3dgs.snowcracy.visitors.Traffic;

/**
 * Tells about the skiers of a lift or of a run that is open.
 */
final class CrowdingText
{
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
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
     * Tell how long the skiers wait for a lift, and how full it is.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param index The index of the lift.
     */
    void addLift(List<String> lines, Season season, int index)
    {
        final Traffic traffic = season.getVisitors().getTraffic();
        final DayCrowding crowding = traffic.getCrowding();
        lines.add(format("status.queue",
                         Long.toString(Math.round(traffic.getWait(index) / MINUTE)),
                         CardText.group(Math.round(traffic.getLoad(index)))));
        lines.add(format("crowding.lift",
                         Long.toString(Math.round(crowding.getUse(index) * PERCENT)),
                         strings.get(crowding.getLift(index).getKey())));
    }

    /**
     * Tell how many skiers go down a run, and the side it faces.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param index The index of the run.
     */
    void addFlow(List<String> lines, Season season, int index)
    {
        final String side = season.getOperation().getExposure(index).name().toLowerCase(Locale.ENGLISH);
        lines.add(format("status.skiers",
                         CardText.group(Math.round(season.getVisitors().getTraffic().getFlow(index))),
                         strings.get("exposure." + side)));
    }

    /**
     * Tell how crowded an open run is during the day, then how much it needs the groomers.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param index The index of the run.
     */
    void addRun(List<String> lines, Season season, int index)
    {
        if (!season.isNight())
        {
            addDensity(lines, season.getVisitors().getTraffic().getCrowding(), index);
        }
        new GroomingText(strings).add(lines, season, index);
    }

    /**
     * Tell how close the skiers of a run are, how close they can be, and what too many of them change.
     * 
     * @param lines The lines, completed.
     * @param crowding Where the skiers are.
     * @param index The index of the run.
     */
    private void addDensity(List<String> lines, DayCrowding crowding, int index)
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
