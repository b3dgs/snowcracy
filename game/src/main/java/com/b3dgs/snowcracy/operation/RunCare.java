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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;
import java.util.stream.IntStream;

import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunProfile;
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
    /** The meters in a kilometer. */
    private static final double KILOMETER = 1000;
    /** The name of the needs in a saved game. */
    private static final String NEEDS_KEY = "needs";

    /** What makes the runs need the groomers. */
    private final GroomingRules rules;
    /** The need of the runs before the groomers of the night, by their line. */
    private final Map<Path, Double> needs = new IdentityHashMap<>();

    /** Gives the ground under a run, from its line. */
    private final Function<Path, Slope> slopes;
    /** The resort. */
    private Resort resort;
    /** The status of the runs. */
    private Status[] runs = {};
    /** What the player asks. */
    private Orders orders;
    /** Whether each run is not groomed because nobody has the time. */
    private boolean[] forgotten = {};
    /** The work the drivers can do in a night, in kilometers of a usual one. */
    private double crew;
    /** The groomers, <code>null</code> when they are never missing. */
    private Fleet fleet;

    /**
     * Create without any run skied yet.
     * 
     * @param rules What makes the runs need the groomers.
     * @param slopes Gives the ground under a run, from its line.
     */
    RunCare(GroomingRules rules, Function<Path, Slope> slopes)
    {
        super();
        this.rules = rules;
        this.slopes = slopes;
    }

    /**
     * Get the need of a run before the groomers of the last night.
     * 
     * @param run The run.
     * @return The need, from 0 to 1.
     */
    private double getNeed(Run run)
    {
        return needs.getOrDefault(run.path(), Double.valueOf(rules.start())).doubleValue();
    }

    /**
     * Set the need of a run before the groomers of the next night.
     * 
     * @param run The run.
     * @param need The need, from 0 to 1.
     */
    private void setNeed(Run run, double need)
    {
        needs.put(run.path(), Double.valueOf(need));
    }

    /**
     * Forget the need of a run nobody can ski on: it is prepared when it opens.
     * 
     * @param run The run.
     */
    private void forget(Run run)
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
    private double getWear(Slope slope, SnowDay day, boolean open)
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
    private static double getNeed(double morning, double wear, SnowDay day, int hour)
    {
        final double opening = Math.max(1, day.getClosing() - SnowDay.FIRST);
        return Math.min(1, morning + wear * Maths.clamp((hour - SnowDay.FIRST) / opening, 0, 1));
    }

    /**
     * Get how much a run needs the groomers before the last night of work.
     * 
     * @param index The index of the run.
     * @return The need, from 0 to 1.
     */
    public double getNightNeed(int index)
    {
        return getNeed(resort.runs().get(index));
    }

    /**
     * Tell whether a run is left with deep ruts, which freeze in the night.
     * 
     * @param run The run.
     * @param asked What the player asks.
     * @return <code>true</code> if it needs the groomers and the player does not want them there.
     */
    boolean isRutted(Run run, Orders asked)
    {
        return !run.grade().isRoute() && !asked.isGroomed(run) && getNeed(run) >= rules.rough();
    }

    /**
     * Get how much a run needs the groomers when the lifts open.
     * 
     * @param index The index of the run.
     * @return The need, from 0 to 1: none once groomed.
     */
    double getMorningNeed(int index)
    {
        return isGroomed(index) ? 0 : getNightNeed(index);
    }

    /**
     * Get how much an open run needs the groomers at an hour.
     * 
     * @param index The index of the run.
     * @param snow The snow, hour by hour.
     * @param hour The hour.
     * @return The need, from 0 to 1.
     */
    public double getNeed(int index, SnowDay snow, int hour)
    {
        final Slope slope = slopes.apply(resort.runs().get(index).path());
        final double wear = getWear(slope, snow, runs[index] == Status.OPEN);
        return getNeed(getMorningNeed(index), wear, snow, hour);
    }

    /**
     * Tell whether a run is a ski route.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if it is: nobody grooms it.
     */
    public boolean isRoute(int index)
    {
        return resort.runs().get(index).grade().isRoute();
    }

    /**
     * Get the work of the groomers on a run.
     * 
     * @param index The index of the run.
     * @param need Its need, from 0 to 1.
     * @return The work, in kilometers of a usual night.
     */
    public double getWork(int index, double need)
    {
        final RunProfile profile = resort.runs().get(index).profile();
        return profile.length() / KILOMETER * rules.getWork(need, profile.steepestSlope());
    }

    /**
     * End a day: what it did to the runs is for the groomers of the night.
     * 
     * @param snow The snow of the day.
     */
    public void endDay(SnowDay snow)
    {
        for (int i = 0; i < runs.length; i++)
        {
            final Run run = resort.runs().get(i);
            switch (runs[i])
            {
                case PLANNED, SEASON, SNOW -> forget(run);
                default -> setNeed(run, getNeed(i, snow, snow.getClosing()));
            }
        }
    }

    /**
     * Tell whether a run was groomed in the last night.
     * 
     * @param index The index of the run.
     * @return <code>false</code> for a closed run or a ski route, if the player does not want it or if nobody has
     *         the time.
     */
    public boolean isGroomed(int index)
    {
        return runs[index] == Status.OPEN && !forgotten[index] && orders.isGroomed(resort.runs().get(index));
    }

    /**
     * Get the work of the groomers in the last night.
     * 
     * @return The work, in kilometers of a usual night: more when the runs need it more.
     */
    public double getGroomed()
    {
        return IntStream.range(0, runs.length)
                        .filter(this::isGroomed)
                        .mapToDouble(i -> getWork(i, getNightNeed(i)))
                        .sum();
    }

    /**
     * Tell whether a run is not groomed because there are too few groomers or drivers.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if so.
     */
    public boolean isForgotten(int index)
    {
        return forgotten[index];
    }

    /**
     * Groom the open runs: those that need it most first, then the easiest, as good skiers mind rough snow the least.
     * 
     * @param current The resort.
     * @param statuses The status of each run.
     * @param asked What the player asks.
     * @param drivers The work the drivers can do in a night, in kilometers of a usual one.
     */
    void groom(Resort current, Status[] statuses, Orders asked, double drivers)
    {
        resort = current;
        runs = statuses;
        orders = asked;
        forgotten = new boolean[runs.length];
        crew = drivers;
        double left = fleet == null ? crew : Math.min(crew, fleet.getLastReach());
        for (final Integer index : sort(this::getNightNeed))
        {
            final double work = getWork(index.intValue(), getNightNeed(index.intValue()));
            forgotten[index.intValue()] = work > left;
            left -= work > left ? 0 : work;
        }
    }

    /**
     * Get the runs to groom in their order.
     * 
     * @param need Gives the need of each run.
     * @return The index of each open run the player wants groomed.
     */
    private List<Integer> sort(IntToDoubleFunction need)
    {
        final List<Integer> open = new ArrayList<>();
        for (int i = 0; i < runs.length; i++)
        {
            if (runs[i] == Status.OPEN && orders.isGroomed(resort.runs().get(i)))
            {
                open.add(Integer.valueOf(i));
            }
        }
        open.sort(Comparator.comparing((Integer i) -> Need.of(need.applyAsDouble(i.intValue())))
                            .reversed()
                            .thenComparing(i -> resort.runs().get(i.intValue()).grade()));
        return open;
    }

    /**
     * Set the groomers. Without it, they are never missing.
     * 
     * @param groomers The groomers.
     */
    public void setFleet(Fleet groomers)
    {
        fleet = groomers;
    }

    /**
     * Get the groomers.
     * 
     * @return The groomers.
     */
    public Fleet getFleet()
    {
        return fleet;
    }

    /**
     * Get what the groomers do in the night after the current day.
     * 
     * @param snow The snow of the day.
     * @return What each groomer that goes out does, none out of the winter.
     */
    public List<Shift> getShifts(SnowDay snow)
    {
        return share(snow, Math.min(crew, fleet.getReach()), fleet.getCount());
    }

    /**
     * Share the runs of the coming night between the groomers, as {@link #groom} will do in the morning: each run goes
     * to the one that has the least to do.
     * 
     * @param snow The snow of the day.
     * @param reach The work the groomers and their drivers can do in a night, in kilometers of a usual one.
     * @param groomers The count of groomers.
     * @return What each groomer that goes out does.
     */
    List<Shift> share(SnowDay snow, double reach, int groomers)
    {
        final IntToDoubleFunction need = i -> getNeed(i, snow, snow.getClosing());
        final List<Shift> shifts = new ArrayList<>();
        for (int i = 0; i < groomers; i++)
        {
            shifts.add(new Shift());
        }
        double left = groomers > 0 ? reach : 0;
        for (final Integer index : sort(need))
        {
            final double work = getWork(index.intValue(), need.applyAsDouble(index.intValue()));
            if (work <= left)
            {
                left -= work;
                Collections.min(shifts, Comparator.comparingDouble(Shift::getWork)).add(index.intValue(), work);
            }
        }
        shifts.removeIf(shift -> shift.getRuns().isEmpty());
        return shifts;
    }

    /**
     * Write the needs for a saved game.
     * 
     * @param current The resort.
     * @param file Where to write.
     */
    public void write(Resort current, StateWriter file)
    {
        file.put(NEEDS_KEY, current.runs().stream().mapToDouble(this::getNeed).toArray());
    }

    /**
     * Read the needs of a saved game. A game saved before they were counted has none.
     * 
     * @param current The resort.
     * @param file Where to read.
     */
    public void read(Resort current, StateReader file)
    {
        needs.clear();
        final double[] read = file.getDoubles(NEEDS_KEY);
        for (int i = 0; i < Math.min(read.length, current.runs().size()); i++)
        {
            setNeed(current.runs().get(i), Maths.clamp(read[i], 0, 1));
        }
    }
}
