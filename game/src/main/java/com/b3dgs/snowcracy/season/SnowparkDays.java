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
package com.b3dgs.snowcracy.season;

import java.util.function.LongPredicate;
import java.util.function.Supplier;

import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.snowmaking.Snowmaking;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkRules;
import com.b3dgs.snowcracy.snowpark.ParkSite;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * What the days change in the snowpark of a resort: what is built in it, and what is open.
 */
public final class SnowparkDays
{
    /** The ground. */
    private final Terrain terrain;
    /** What the player plans in it. */
    private final ParkEditor editor;
    /** What is open today. */
    private ParkDay today = ParkDay.NONE;

    /**
     * Create the days of a snowpark.
     * 
     * @param terrain The ground.
     * @param rules What the snowpark follows.
     * @param resort Gives the resort.
     * @param purse Tells whether a cost can be paid.
     */
    SnowparkDays(Terrain terrain, ParkRules rules, Supplier<Resort> resort, LongPredicate purse)
    {
        super();
        this.terrain = terrain;
        editor = new ParkEditor(terrain, rules, resort);
        editor.setPurse(purse);
    }

    /**
     * Pay the day that ends, and build in the night what is planned.
     * 
     * @param budget The money.
     * @param winter Whether the lifts may run.
     */
    void settle(Budget budget, boolean winter)
    {
        budget.shape(editor.getPlanned(), winter ? today.getCare() : 0);
        editor.build();
    }

    /**
     * Open the snowpark, if its run is.
     * 
     * @param country The weather and the snow.
     * @param operation What is open.
     * @param snowmaking The snow made by the cannons.
     */
    void open(Country country, Operation operation, Snowmaking snowmaking)
    {
        final ParkSite site = editor.getSite();
        if (site == null)
        {
            today = editor.isPlaced() ? new ParkDay(editor, false, 0, 0) : ParkDay.NONE;
        }
        else
        {
            final double altitude = site.getAltitude(terrain);
            final GroundPoint place = site.getPlace();
            final double fallen = country.getSnowpack().getDepth(altitude, terrain.getExposure(place.x(), place.y()));
            today = new ParkDay(editor,
                                operation.getRun(site.run()) == Status.OPEN,
                                fallen + snowmaking.getDepth(site.path(), site.middle()),
                                country.getWeather(0).getGusts(altitude));
        }
    }

    /**
     * Get the altitude of the middle of the snowpark.
     * 
     * @return The altitude, in meters, not a number while it is not on a run.
     */
    public double getAltitude()
    {
        final ParkSite site = editor.getSite();
        return site == null ? Double.NaN : site.getAltitude(terrain);
    }

    /**
     * Get what the player plans in it.
     * 
     * @return The snowpark, placed or not: the days have to be {@link Season#refresh refreshed} after a change.
     */
    public ParkEditor getEditor()
    {
        return editor;
    }

    /**
     * Get the snowpark of the day.
     * 
     * @return What is open in it, and who rides there.
     */
    public ParkDay getToday()
    {
        return today;
    }
}
