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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.nordic.NordicDay;
import com.b3dgs.snowcracy.nordic.NordicRules;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Snowpack;

/**
 * The cross-country ski trails of a resort, day after day: the snow opens them, no wind and no lift closes them.
 */
public final class NordicDays
{
    /** The name of the skiers in a saved game. */
    private static final String SKIERS_KEY = "skiers";
    /** The places where the snow of a trail is measured. */
    private static final int PLACES = 40;

    /** What the trails follow. */
    private final NordicRules rules;
    /** The ground. */
    private final Terrain terrain;
    /** What is built. */
    private final Works works;
    /** The trails today. */
    private NordicDay today;
    /** Those who came for the trails. */
    private int skiers;
    /** The guests of the town who try them, as no lift is open. */
    private int guests;

    /**
     * Create the days.
     * 
     * @param rules What the trails follow.
     * @param terrain The ground.
     * @param works What is built.
     */
    NordicDays(NordicRules rules, Terrain terrain, Works works)
    {
        super();
        this.rules = rules;
        this.terrain = terrain;
        this.works = works;
        today = new NordicDay(rules, List.of());
    }

    /**
     * Open the trails that have enough snow.
     * 
     * @param resort The resort.
     * @param winter Whether it is the winter season.
     * @param snowpack The snow.
     */
    void open(Resort resort, boolean winter, Snowpack snowpack)
    {
        final List<NordicDay.State> trails = new ArrayList<>();
        for (final NordicTrail trail : resort.trails())
        {
            final double depth = getDepth(trail.path(), snowpack);
            final Status status;
            if (!works.isBuilt(trail))
            {
                status = Status.PLANNED;
            }
            else if (winter)
            {
                status = depth < rules.depth() ? Status.SNOW : Status.OPEN;
            }
            else
            {
                status = Status.SEASON;
            }
            trails.add(new NordicDay.State(status, depth, trail.length()));
        }
        today = new NordicDay(rules, trails);
    }

    /**
     * Get the snow found on most of a trail.
     * 
     * @param path Its line.
     * @param snowpack The snow.
     * @return The depth, in centimeters.
     */
    private double getDepth(Path path, Snowpack snowpack)
    {
        final double[] depths = new double[PLACES];
        for (int i = 0; i < PLACES; i++)
        {
            final int point = i * path.size() / PLACES;
            final double x = path.getX(point);
            final double y = path.getY(point);
            depths[i] = snowpack.getDepth(terrain.getAltitude(x / Terrain.SIZE, y / Terrain.SIZE),
                                          terrain.getExposure(x, y));
        }
        Arrays.sort(depths);
        return depths[(int) ((PLACES - 1) * (1 - rules.covered()))];
    }

    /**
     * Welcome those who come for the trails.
     * 
     * @param people The people.
     */
    void welcome(int people)
    {
        skiers = people;
    }

    /**
     * Offer the trails to the guests of the town on a day without any lift.
     * 
     * @param people The guests who have nothing else to do, 0 when lifts are open.
     * @return What the trails add to the opinion of all of them, from 0 when none can go.
     */
    double receive(int people)
    {
        guests = Maths.clamp(today.getRoom() - getSkiers(), 0, people);
        return people == 0 ? 0 : rules.pleasure() * guests / people;
    }

    /**
     * Pay the day that ends.
     * 
     * @param budget The money.
     */
    void settle(Budget budget)
    {
        final double all = countSkiers();
        budget.glide(Math.round(all * rules.pass()),
                     Math.round(all * rules.shops()),
                     Math.round(today.getKilometers() * rules.care()));
        skiers = 0;
        guests = 0;
    }

    /**
     * Get the trails today.
     * 
     * @return The trails.
     */
    public NordicDay getToday()
    {
        return today;
    }

    /**
     * Get what the trails follow.
     * 
     * @return The rules.
     */
    public NordicRules getRules()
    {
        return rules;
    }

    /**
     * Tell whether a trail can be removed: in the works season, or as long as it is only planned.
     * 
     * @param index The index of the trail.
     * @return <code>true</code> if it can.
     */
    public boolean isRemovable(int index)
    {
        final Status status = today.getTrail(index).status();
        return status == Status.PLANNED || status == Status.SEASON;
    }

    /**
     * Get those who came for the trails only.
     * 
     * @return The people, nobody once the trails are closed.
     */
    public int getSkiers()
    {
        return Math.min(skiers, today.getRoom());
    }

    /**
     * Count all those on the trails, the guests of the town included.
     * 
     * @return The people.
     */
    public int countSkiers()
    {
        return getSkiers() + guests;
    }

    /**
     * Write the day for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(SKIERS_KEY, skiers);
    }

    /**
     * Read the day again.
     * 
     * @param file What was written.
     */
    void read(StateReader file)
    {
        skiers = Math.max(0, file.getInt(SKIERS_KEY, 0));
    }
}
