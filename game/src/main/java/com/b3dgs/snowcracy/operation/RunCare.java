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
package com.b3dgs.snowcracy.operation;

import java.util.IdentityHashMap;
import java.util.Map;

import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * How much each run needs the groomers. The skiers, new snow, rain, sun and heat raise the need during the day. A
 * groomed run starts the next day smooth, and the others keep their need.
 */
public final class RunCare
{
    /** The name of the needs in a saved game. */
    private static final String NEEDS_KEY = "needs";

    /** What makes the runs need the groomers. */
    private final GroomingRules rules;
    /** The need of the runs before the groomers of the night, by their line. */
    private final Map<Path, Double> needs = new IdentityHashMap<>();

    /**
     * Create without any run skied yet.
     * 
     * @param rules What makes the runs need the groomers.
     */
    RunCare(GroomingRules rules)
    {
        super();
        this.rules = rules;
    }

    /**
     * Get the need of a run before the groomers of the last night.
     * 
     * @param run The run.
     * @return The need, from 0 to 1.
     */
    double getNeed(Run run)
    {
        return needs.getOrDefault(run.path(), Double.valueOf(rules.start())).doubleValue();
    }

    /**
     * Set the need of a run before the groomers of the next night.
     * 
     * @param run The run.
     * @param need The need, from 0 to 1.
     */
    void setNeed(Run run, double need)
    {
        needs.put(run.path(), Double.valueOf(need));
    }

    /**
     * Forget the need of a run nobody can ski on: it is prepared when it opens.
     * 
     * @param run The run.
     */
    void forget(Run run)
    {
        needs.remove(run.path());
    }

    /**
     * Get what a whole day adds to the need of a run.
     * 
     * @param slope The ground under the run.
     * @param day The day.
     * @param open Whether skiers are on it.
     * @return The need added, not limited.
     */
    double getWear(Slope slope, SnowDay day, boolean open)
    {
        final Weather weather = day.getWeather();
        final double altitude = slope.getAltitude();
        final double rain = weather.getWater(altitude) * (1 - weather.getSnowShare(altitude));
        return (open ? rules.skiers() : 0)
               + rules.snow() * Snowpack.getFall(weather, altitude)
               + rules.rain() * rain
               + rules.sun() * day.getSunlight(slope.getExposure())
               + rules.heat() * day.getHeat(altitude);
    }

    /**
     * Get the need of a run at an hour. What a day adds comes little by little while the lifts run.
     * 
     * @param morning Its need in the morning.
     * @param wear What the whole day adds.
     * @param day The day.
     * @param hour The hour, from {@link SnowDay#FIRST}.
     * @return The need, from 0 to 1.
     */
    static double getNeed(double morning, double wear, SnowDay day, int hour)
    {
        final double opening = Math.max(1, day.getClosing() - SnowDay.FIRST);
        return Math.min(1, morning + wear * Maths.clamp((hour - SnowDay.FIRST) / opening, 0, 1));
    }

    /**
     * Write the needs for a saved game.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    public void write(Resort resort, StateWriter file)
    {
        file.put(NEEDS_KEY, resort.runs().stream().mapToDouble(this::getNeed).toArray());
    }

    /**
     * Read the needs of a saved game. A game saved before they were counted has none.
     * 
     * @param resort The resort.
     * @param file Where to read.
     */
    public void read(Resort resort, StateReader file)
    {
        needs.clear();
        final double[] read = file.getDoubles(NEEDS_KEY);
        for (int i = 0; i < Math.min(read.length, resort.runs().size()); i++)
        {
            setNeed(resort.runs().get(i), Maths.clamp(read[i], 0, 1));
        }
    }
}
