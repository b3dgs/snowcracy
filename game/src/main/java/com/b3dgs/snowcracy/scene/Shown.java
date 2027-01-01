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
package com.b3dgs.snowcracy.scene;

import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.PlanningMarks;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * The states the scene shows, to show again only what changed.
 */
final class Shown
{
    /** The revision of something to show again. */
    private static final int STALE = -1;

    /** The state of the planning the marks and the buttons show. */
    private int planned = STALE;
    /** The state of the days the marks and the panels show. */
    private int lived = STALE;
    /** The changes of the resort the map shows. */
    private int changes;

    /**
     * Create with nothing shown.
     */
    Shown()
    {
        super();
    }

    /**
     * Ask to show the planning again.
     */
    void forget()
    {
        planned = STALE;
    }

    /**
     * Ask to show the planning and the days again.
     */
    void forgetAll()
    {
        planned = STALE;
        lived = STALE;
    }

    /**
     * Take what is shown now, and make its marks.
     * 
     * @param planning The planning.
     * @param season The days.
     * @param marks The marks over the map.
     */
    void set(Planning planning, Season season, PlanningMarks marks)
    {
        planned = planning.getRevision();
        lived = season.getRevision();
        final SnowDay snow = season.getSnowDay();
        marks.getGauges().setSnow(snow, season.isFlying() ? snow.getClosing() : DayHours.getHour(season.getTime()));
        marks.getGauges().setTraffic(season.isNight() ? null : season.getVisitors().getTraffic());
        marks.show(planning, season.getOperation(), season.getNordic().getToday());
    }

    /**
     * Take the resort the map shows.
     * 
     * @param planning The planning of the resort.
     * @return <code>true</code> if it was another state of the resort.
     */
    boolean follow(Planning planning)
    {
        final boolean other = changes != planning.getChanges();
        changes = planning.getChanges();
        return other;
    }

    /**
     * Tell whether the planning is the one shown.
     * 
     * @param planning The planning.
     * @return <code>true</code> if nothing changed.
     */
    boolean isSame(Planning planning)
    {
        return planned == planning.getRevision();
    }

    /**
     * Tell whether the days are the ones shown.
     * 
     * @param season The days.
     * @return <code>true</code> if nothing changed.
     */
    boolean isSame(Season season)
    {
        return lived == season.getRevision();
    }
}
