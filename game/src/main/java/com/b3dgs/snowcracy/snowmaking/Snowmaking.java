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
package com.b3dgs.snowcracy.snowmaking;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * The snow cannons at work, day after day. They work by themselves: only in the cold, more when it is colder, not in a
 * strong wind, and until there is enough snow. The groomers push this snow where it lacks.
 */
public final class Snowmaking
{
    /** The name of the water used in a saved game. */
    private static final String WATER_KEY = "water";
    /** The name of the electricity used in a saved game. */
    private static final String ENERGY_KEY = "energy";
    /** The name of the snow made on the runs in a saved game. */
    private static final String BEDS_KEY = "beds";
    /** The name of a run in a saved game. */
    private static final String RUN_KEY = "run";
    /** The hours of a day. */
    private static final double DAY = 24;
    /** The moments of a day the temperature is read at. */
    private static final int MOMENTS = 8;
    /** How much warmer the afternoon is, and colder the night, in °C. */
    private static final double AFTERNOON = 3;
    /** The centimeters of a meter. */
    private static final double CENTIMETERS = 100;
    /** The least depth that lacks for the cannons to start, in meters. */
    private static final double LEAST = 0.01;
    /** The liters of a cubic meter. */
    private static final double LITERS = 1000;

    /** The ground. */
    private final Terrain terrain;
    /** The rules. */
    private final SnowmakingRules rules;
    /** The runs with snow made on them. */
    private final Map<Path, Bed> beds = new IdentityHashMap<>();
    /** The lines of cannons, in the order of the resort. */
    private final List<CannonLine> lines = new ArrayList<>();
    /** What each line of cannons does today. */
    private final List<CannonWork> works = new ArrayList<>();
    /** The water used since the last report, in cubic meters. */
    private double water;
    /** The electricity used since the last report, in kilowatt hours. */
    private double energy;
    /** Tells whether cannons can be removed. */
    private IntPredicate removable = index -> true;

    /**
     * Create the snow making of an area, without any snow.
     * 
     * @param terrain The ground.
     * @param rules The rules.
     */
    Snowmaking(Terrain terrain, SnowmakingRules rules)
    {
        super();
        this.terrain = terrain;
        this.rules = rules;
    }

    /**
     * Let a day pass, once the snow of this day has fallen and thawed.
     * 
     * @param cannons The cannons.
     * @param built Tells whether cannons are built.
     * @param day The day.
     */
    public void pass(Iterable<CannonLine> cannons, Predicate<CannonLine> built, Day day)
    {
        for (final Bed bed : beds.values())
        {
            bed.thaw(day.snowpack());
        }
        for (final CannonLine line : cannons)
        {
            final CannonWork work = plan(line, built.test(line), day);
            if (work.status() == CannonStatus.WORKING)
            {
                spread(line, work, day.snowpack());
                water += work.water();
                energy += work.energy();
            }
        }
    }

    /**
     * Find what the cannons do today, after a day or a change of the plan.
     * 
     * @param cannons The cannons.
     * @param built Tells whether cannons are built.
     * @param day The day.
     */
    public void plan(Iterable<CannonLine> cannons, Predicate<CannonLine> built, Day day)
    {
        lines.clear();
        works.clear();
        for (final CannonLine line : cannons)
        {
            lines.add(line);
            works.add(plan(line, built.test(line), day));
        }
    }

    /**
     * Set what tells whether cannons can be removed.
     * 
     * @param rule Tells it, from their index in the resort.
     */
    public void setRemovable(IntPredicate rule)
    {
        removable = rule;
    }

    /**
     * Tell whether cannons can be removed or replaced: in the works season, or as long as they are only planned.
     * 
     * @param index The index of the cannons in the resort.
     * @return <code>true</code> if they can.
     */
    public boolean isRemovable(int index)
    {
        return removable.test(index);
    }

    /**
     * Get what cannons do today.
     * 
     * @param index The index of the cannons in the resort.
     * @return Their work.
     */
    public CannonWork getWork(int index)
    {
        return works.get(index);
    }

    /**
     * Count the lines of cannons that make snow today.
     * 
     * @return The number of lines.
     */
    public int countWorking()
    {
        int count = 0;
        for (int i = 0; i < works.size(); i++)
        {
            count += works.get(i).hours() > 0 ? 1 : 0;
        }
        return count;
    }

    /**
     * Get the depth of the snow made on a point of a run.
     * 
     * @param path The line of the run.
     * @param index The index of the point.
     * @return The depth, in centimeters.
     */
    public double getDepth(Path path, int index)
    {
        final Bed bed = beds.get(path);
        return bed == null ? 0 : getDepth(bed.getWater(index));
    }

    /**
     * Get the least snow under cannons, fallen and made.
     * 
     * @param index The index of the cannons in the resort.
     * @param snowpack The snow that fell.
     * @return The depth, in centimeters.
     */
    public double getLeastDepth(int index, Snowpack snowpack)
    {
        return getDepth(lines.get(index), snowpack);
    }

    /**
     * Get the least snow under cannons, fallen and made.
     * 
     * @param line The cannons.
     * @param snowpack The snow that fell.
     * @return The depth, in centimeters.
     */
    public double getDepth(CannonLine line, Snowpack snowpack)
    {
        final Bed bed = getBed(line.path());
        double least = Double.MAX_VALUE;
        for (int i = line.getFirst(); i <= line.getLast(); i++)
        {
            least = Math.min(least, bed.getFallen(snowpack, i) + getDepth(bed.getWater(i)));
        }
        return least;
    }

    /**
     * Get the water used since the last report.
     * 
     * @return The water, in cubic meters.
     */
    public double getWater()
    {
        return water;
    }

    /**
     * Get the electricity used since the last report.
     * 
     * @return The electricity, in kilowatt hours.
     */
    public double getEnergy()
    {
        return energy;
    }

    /**
     * Write the snow made and what it took for a saved game.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    public void write(Resort resort, StateWriter file)
    {
        file.put(WATER_KEY, water);
        file.put(ENERGY_KEY, energy);
        final List<Run> made = new ArrayList<>(resort.runs());
        made.removeIf(run -> !beds.containsKey(run.path()));
        file.putList(BEDS_KEY, made, (run, part) ->
        {
            part.put(RUN_KEY, resort.runs().indexOf(run));
            beds.get(run.path()).write(part);
        });
    }

    /**
     * Read the snow made and what it took again from a saved game.
     * 
     * @param resort The resort, read before.
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     * @throws IndexOutOfBoundsException If a run is missing.
     */
    public void read(Resort resort, StateReader file)
    {
        water = file.getDouble(WATER_KEY, 0);
        energy = file.getDouble(ENERGY_KEY, 0);
        beds.clear();
        file.getList(BEDS_KEY).forEach(part -> getBed(resort.runs().get(part.getInt(RUN_KEY, 0)).path()).read(part));
    }

    /**
     * Count the water and the electricity from zero again.
     */
    public void report()
    {
        water = 0;
        energy = 0;
    }

    /**
     * Get the rules.
     * 
     * @return The rules.
     */
    public SnowmakingRules getRules()
    {
        return rules;
    }

    /**
     * Find what cannons can do in a day.
     * 
     * @param line The cannons.
     * @param built Whether they are built.
     * @param day The day.
     * @return Their work.
     */
    private CannonWork plan(CannonLine line, boolean built, Day day)
    {
        final Bed bed = getBed(line.path());
        final CannonWork work;
        if (!built)
        {
            work = CannonWork.none(CannonStatus.PLANNED);
        }
        else if (line.mode() == CannonMode.STOPPED)
        {
            work = CannonWork.none(CannonStatus.STOPPED);
        }
        else if (line.mode() == CannonMode.AUTOMATIC && !rules.season().contains(day.date()))
        {
            work = CannonWork.none(CannonStatus.RESTING);
        }
        else if (day.weather().getGusts(bed.getAltitude(line.from())) > line.type().getFigures().gusts())
        {
            work = CannonWork.none(CannonStatus.WIND);
        }
        else
        {
            work = work(line, bed, day);
        }
        return work;
    }

    /**
     * Find what cannons that nothing stops do in a day.
     * 
     * @param line The cannons.
     * @param bed The run.
     * @param day The day.
     * @return Their work.
     */
    private CannonWork work(CannonLine line, Bed bed, Day day)
    {
        final double needed = getLack(line, bed, day.snowpack()) / rules.share();
        final double count = line.getCount() / (double) (line.getLast() - line.getFirst() + 1);
        double most = 0;
        double hours = 0;
        for (int i = line.getFirst(); i <= line.getLast(); i++)
        {
            final double temperature = day.weather().getTemperature(bed.getAltitude(i));
            for (int moment = 0; moment < MOMENTS; moment++)
            {
                final double now = temperature + AFTERNOON * Maths.cos(2 * Math.PI * moment / MOMENTS);
                final double flow = line.type().getWater(rules.getWetBulb(now, day.weather().sky()));
                most += count * flow * DAY / MOMENTS;
                hours += flow > 0 ? count * DAY / MOMENTS : 0;
            }
        }
        final CannonWork work;
        if (rules.getSnow(needed) < LEAST * line.getReach() * rules.width())
        {
            work = CannonWork.none(CannonStatus.ENOUGH);
        }
        else if (most <= 0)
        {
            work = CannonWork.none(CannonStatus.MILD);
        }
        else
        {
            final double share = Math.min(1, needed / most);
            work = new CannonWork(CannonStatus.WORKING,
                                  share * hours / line.getCount(),
                                  share * most,
                                  share * hours * line.type().getFigures().power());
        }
        return work;
    }

    /**
     * Put the snow of a day where it lacks.
     * 
     * @param line The cannons.
     * @param work What they do.
     * @param snowpack The snow that fell.
     */
    private void spread(CannonLine line, CannonWork work, Snowpack snowpack)
    {
        final Bed bed = getBed(line.path());
        final double share = Math.min(1, work.water() * rules.share() / getLack(line, bed, snowpack));
        for (int i = line.getFirst(); i <= line.getLast(); i++)
        {
            bed.add(i, share * getLack(line, bed, snowpack, i));
        }
    }

    /**
     * Get the water that lacks under cannons.
     * 
     * @param line The cannons.
     * @param bed The run.
     * @param snowpack The snow that fell.
     * @return The water, in cubic meters.
     */
    private double getLack(CannonLine line, Bed bed, Snowpack snowpack)
    {
        double lack = 0;
        for (int i = line.getFirst(); i <= line.getLast(); i++)
        {
            lack += getLack(line, bed, snowpack, i) * bed.getLength(i) * rules.width() / LITERS;
        }
        return lack;
    }

    /**
     * Get the snow that lacks on a point.
     * 
     * @param line The cannons.
     * @param bed The run.
     * @param snowpack The snow that fell.
     * @param index The index of the point.
     * @return The snow, in millimeters of water.
     */
    private double getLack(CannonLine line, Bed bed, Snowpack snowpack, int index)
    {
        final double depth = bed.getFallen(snowpack, index) + getDepth(bed.getWater(index));
        return Math.max(0, rules.getDepth(line.mode()) - depth) * rules.density() / CENTIMETERS;
    }

    /**
     * Get the depth of snow made.
     * 
     * @param amount The snow, in millimeters of water.
     * @return The depth, in centimeters.
     */
    private double getDepth(double amount)
    {
        return amount * CENTIMETERS / rules.density();
    }

    /**
     * Get the ground of a run, read once.
     * 
     * @param path The line of the run.
     * @return Its ground.
     */
    private Bed getBed(Path path)
    {
        return beds.computeIfAbsent(path, line -> new Bed(terrain, line));
    }

    /**
     * A day for the cannons.
     * 
     * @param date Its date.
     * @param weather Its weather.
     * @param snowpack The snow that fell.
     */
    public record Day(GameDate date, Weather weather, Snowpack snowpack)
    {
        /**
         * Create a day.
         * 
         * @param date Its date.
         * @param weather Its weather.
         * @param snowpack The snow that fell.
         * @return The day.
         */
        public static Day of(GameDate date, Weather weather, Snowpack snowpack)
        {
            return new Day(date, weather, snowpack);
        }
    }
}
