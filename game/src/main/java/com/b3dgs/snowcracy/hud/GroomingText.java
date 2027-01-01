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
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.operation.Need;
import com.b3dgs.snowcracy.operation.RunCare;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * Tells how much a run needs the groomers.
 */
final class GroomingText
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
    GroomingText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell how much an open run needs the groomers, how much of the night of a groomer it takes, and why nobody had
     * time for it. Nobody grooms the ski routes.
     * 
     * @param lines The lines, completed.
     * @param season The days.
     * @param index The index of the run.
     */
    void add(List<String> lines, Season season, int index)
    {
        final RunCare care = season.getOperation().getCare();
        if (!care.isRoute(index))
        {
            final SnowDay snow = season.getSnowDay();
            final int hour = season.isFlying() ? snow.getClosing() : DayHours.getHour(season.getTime());
            final double need = care.getNeed(index, snow, hour);
            final double groomers = care.getWork(index, need) / season.getOperation().getFleet().getRules().reach();
            final long tenths = Math.max(1, Math.round(groomers * TENTHS));
            lines.add(strings.append(new StringBuilder(),
                                     "status.grooming",
                                     Long.toString(Math.round(need * PERCENT)),
                                     strings.get(Need.of(need).getKey()),
                                     tenths / TENTHS + "." + tenths % TENTHS)
                             .toString());
        }
        if (care.isForgotten(index))
        {
            final double reach = season.getOperation().getFleet().getLastReach();
            final boolean machines = reach < season.getStaff().getTeam().reach();
            lines.add(strings.get(machines ? "status.no_groomer" : "status.forgotten"));
        }
    }
}
