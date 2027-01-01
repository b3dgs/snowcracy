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
import java.util.Arrays;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.snowmaking.Snowmaking;
import com.b3dgs.snowcracy.staff.Team;
import com.b3dgs.snowcracy.terrain.Exposure;
import com.b3dgs.snowcracy.terrain.Terrain;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;
import com.b3dgs.snowcracy.weather.Snowpack;
import com.b3dgs.snowcracy.weather.Weather;

/**
 * Opens and closes the lifts and runs of each day, without the player: they need the winter, snow, not too much wind,
 * and a way from the town and back. A gondola brings skiers down too.
 */
public final class Operation
{
    /** The meters in a kilometer. */
    private static final double KILOMETER = 1000;
    /** The points read under a lift. */
    private static final int LIFT_POINTS = 16;
    /** More skiers an hour than any lift carries. */
    private static final double CAPACITY = 100_000;
    /** The status of nothing. */
    private static final Status[] NOTHING = {};

    /** The ground. */
    private final Terrain terrain;
    /** When lifts and runs open. */
    private final OperationRules rules;
    /** What is built. */
    private final Works works;
    /** The snow made on the runs. */
    private final Snowmaking snowmaking;
    /** The state of the lifts. */
    private final Maintenance maintenance;
    /** What the player asks. */
    private final Orders orders = new Orders();
    /** How much the runs need the groomers. */
    private final RunCare care;
    /** The ground under the runs, by their line. */
    private final Map<Path, Slope> slopes = new IdentityHashMap<>();
    /** The resort. */
    private Resort resort;
    /** The status of the lifts. */
    private Status[] lifts = NOTHING;
    /** The status of the runs. */
    private Status[] runs = NOTHING;
    /** The station near the car park on the heights, negative if there is none. */
    private int entrance = -1;
    /** Whether there is no electricity for the lifts. */
    private boolean dark;
    /** Whether avalanches threaten the steep runs. */
    private boolean unstable;
    /** The danger of avalanches. */
    private DangerLevel danger = DangerLevel.LOW;
    /** The slope of the steep runs, in percent. */
    private double steepest = Double.MAX_VALUE;
    /** The people at work. */
    private Team team = Team.WHOLE;
    /** Whether each run is not groomed because nobody has the time. */
    private boolean[] forgotten = {};
    /** The steep runs that could open. */
    private int steep;
    /** The snow of the runs, in centimeters. */
    private double[] depths = {};

    /**
     * Create the operation.
     * 
     * @param terrain The ground.
     * @param rules When lifts and runs open.
     * @param works What is built.
     * @param snowmaking The snow made on the runs.
     * @param maintenance The state of the lifts.
     */
    public Operation(Terrain terrain,
                     OperationRules rules,
                     Works works,
                     Snowmaking snowmaking,
                     Maintenance maintenance)
    {
        super();
        this.terrain = terrain;
        this.rules = rules;
        this.works = works;
        this.snowmaking = snowmaking;
        this.maintenance = maintenance;
        care = new RunCare(rules.grooming());
    }

    /**
     * Tell what happens to the resort.
     * 
     * @param powerCut Whether there is no electricity for the lifts.
     * @param avalanches Whether avalanches threaten the steep runs.
     * @param slope The slope of the steep runs, in percent.
     */
    public void setTroubles(boolean powerCut, boolean avalanches, double slope)
    {
        dark = powerCut;
        unstable = avalanches;
        steepest = slope;
    }

    /**
     * Set the danger of avalanches on the mountain.
     * 
     * @param level The level of the day.
     */
    public void setDanger(DangerLevel level)
    {
        danger = level;
    }

    /**
     * Get the danger of avalanches on the mountain.
     * 
     * @return The level of the day.
     */
    public DangerLevel getDanger()
    {
        return danger;
    }

    /**
     * Set where skiers can start other than from the town.
     * 
     * @param station The station near the car park on the heights, negative if there is none.
     */
    public void setEntrance(int station)
    {
        entrance = station;
    }

    /**
     * Get where skiers can start other than from the town.
     * 
     * @return The station near the car park on the heights, negative if there is none.
     */
    public int getEntrance()
    {
        return entrance;
    }

    /**
     * Tell whether an open lift leaves from a station.
     * 
     * @param station The station.
     * @return <code>true</code> if one does.
     */
    public boolean isStart(int station)
    {
        return IntStream.range(0, lifts.length)
                        .anyMatch(i -> lifts[i] == Status.OPEN && resort.lifts().get(i).from() == station);
    }

    /**
     * Set the people at work.
     * 
     * @param people The people.
     */
    public void setTeam(Team people)
    {
        team = people;
    }

    /**
     * Get the steep runs that could open.
     * 
     * @return The count of runs with enough snow and no order against it, avalanches aside.
     */
    public int countSteep()
    {
        return steep;
    }

    /**
     * Open and close the lifts and runs for a day.
     * 
     * @param current The resort.
     * @param winter Whether the lifts may run.
     * @param weather The weather.
     * @param snowpack The snow.
     */
    public void update(Resort current, boolean winter, Weather weather, Snowpack snowpack)
    {
        resort = current;
        lifts = new Status[resort.lifts().size()];
        runs = new Status[resort.runs().size()];
        depths = new double[runs.length];
        steep = 0;
        for (int i = 0; i < lifts.length; i++)
        {
            final Lift lift = resort.lifts().get(i);
            lifts[i] = getStatus(works.isBuilt(resort, lift), winter);
            if (lifts[i] == Status.OPEN)
            {
                lifts[i] = getStatus(lift, weather, snowpack);
            }
        }
        for (int i = 0; i < runs.length; i++)
        {
            final Run run = resort.runs().get(i);
            depths[i] = getSlope(run.path()).getDepth(snowpack,
                                                          rules.cover(),
                                                          point -> snowmaking.getDepth(run.path(), point));
            runs[i] = getStatus(works.isBuilt(run), winter);
            if (runs[i] == Status.OPEN)
            {
                runs[i] = getStatus(run, depths[i]);
            }
            if (runs[i] == Status.OPEN)
            {
                runs[i] = secure(run);
            }
        }
        link();
        rest();
        groom();
    }

    /**
     * Close a run that avalanches threaten. Nobody secures the ski routes, so the player cannot open them either.
     * 
     * @param run The run, which could open.
     * @return Its status.
     */
    private Status secure(Run run)
    {
        final boolean sheer = run.profile().steepestSlope() >= steepest;
        steep += sheer ? 1 : 0;
        final boolean closed = run.grade().isRoute() && danger.isAtLeast(rules.getLimit(run.profile()));
        return sheer && unstable || closed ? Status.AVALANCHE : Status.OPEN;
    }

    /**
     * Check if the status is the one of a resort.
     * 
     * @param current The resort.
     * @return <code>false</code> if the plan changed since the last update.
     */
    public boolean isOf(Resort current)
    {
        return current.equals(resort);
    }

    /**
     * Get the status of a lift.
     * 
     * @param index The index of the lift.
     * @return The status.
     */
    public Status getLift(int index)
    {
        return lifts[index];
    }

    /**
     * Get the days of repair a lift still needs.
     * 
     * @param index The index of the lift.
     * @return The days, the current one included, 0 when it is not broken.
     */
    public int getRepair(int index)
    {
        return maintenance.getRepair(resort, resort.lifts().get(index));
    }

    /**
     * Get the status of a run.
     * 
     * @param index The index of the run.
     * @return The status.
     */
    public Status getRun(int index)
    {
        return runs[index];
    }

    /**
     * Get the snow of a run: nearly all of it has as much.
     * 
     * @param index The index of the run.
     * @return The depth, in centimeters.
     */
    public double getDepth(int index)
    {
        return depths[index];
    }

    /**
     * Get the direction most of a run looks at.
     * 
     * @param index The index of the run.
     * @return The exposure.
     */
    public Exposure getExposure(int index)
    {
        return getSlope(resort.runs().get(index).path()).getExposure();
    }

    /**
     * Get how the snow of a run is at an hour, in the middle of the side it mostly looks at.
     * 
     * @param index The index of the run.
     * @param snow The snow, hour by hour.
     * @param hour The hour.
     * @return The quality.
     */
    public SnowQuality getQuality(int index, SnowDay snow, int hour)
    {
        return getSlope(resort.runs().get(index).path()).getQuality(snow, hour);
    }

    /**
     * Get the snow a run needs to open.
     * 
     * @param index The index of the run.
     * @return The depth, in centimeters: less when the player opens it.
     */
    public double getNeeded(int index)
    {
        return getNeeded(resort.runs().get(index));
    }

    /**
     * Get the snow a run needs with what the player asks.
     * 
     * @param run The run.
     * @return The depth, in centimeters.
     */
    private double getNeeded(Run run)
    {
        final double depth = rules.getDepth(run);
        return orders.getRun(run) == Order.OPEN ? Math.min(rules.orderDepth(), depth) : depth;
    }

    /**
     * Tell whether a run is bad to ski on: it needed the groomers and they did not come, or it has less snow than the
     * game opens it with. On a ski route, skiers look for a snow nobody groomed.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if it is.
     */
    public boolean isRough(int index)
    {
        final Run run = resort.runs().get(index);
        return depths[index] < rules.getDepth(run)
               || !run.grade().isRoute() && getMorningNeed(index) >= rules.grooming().rough();
    }

    /**
     * Get how much a run needs the groomers before the last night of work.
     * 
     * @param index The index of the run.
     * @return The need, from 0 to 1.
     */
    public double getNightNeed(int index)
    {
        return care.getNeed(resort.runs().get(index));
    }

    /**
     * Get how much a run needs the groomers when the lifts open.
     * 
     * @param index The index of the run.
     * @return The need, from 0 to 1: none once groomed.
     */
    private double getMorningNeed(int index)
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
        final Slope slope = getSlope(resort.runs().get(index).path());
        final double wear = care.getWear(slope, snow, runs[index] == Status.OPEN);
        return RunCare.getNeed(getMorningNeed(index), wear, snow, hour);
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
        return resort.runs().get(index).profile().length() / KILOMETER * rules.grooming().getWork(need);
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
                case PLANNED, SEASON, SNOW -> care.forget(run);
                default -> care.setNeed(run, getNeed(i, snow, snow.getClosing()));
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
     * Tell whether a run is not groomed because there are too few drivers.
     * 
     * @param index The index of the run.
     * @return <code>true</code> if so.
     */
    public boolean isForgotten(int index)
    {
        return forgotten[index];
    }

    /**
     * Count the lifts closed because nobody is there to run them.
     * 
     * @return The count.
     */
    public int countUnstaffed()
    {
        return (int) Arrays.stream(lifts).filter(status -> status == Status.STAFF).count();
    }

    /**
     * Get the state of the lifts.
     * 
     * @return How they wear and break down.
     */
    public Maintenance getMaintenance()
    {
        return maintenance;
    }

    /**
     * Check if a lift is overhauled with the next works.
     * 
     * @param plan The resort.
     * @param lift The lift.
     * @return <code>true</code> if it needs it, or if the player who decides wants it.
     */
    public boolean isOverhauled(Resort plan, Lift lift)
    {
        final boolean asked = orders.isAutomatic(Automation.OVERHAUL) ? maintenance.isDue(plan, lift)
                                                                      : orders.isOverhauled(plan, lift);
        return asked && works.isBuilt(plan, lift);
    }

    /**
     * Get the state of the runs.
     * 
     * @return How much they need the groomers.
     */
    public RunCare getCare()
    {
        return care;
    }

    /**
     * Get what the player asks.
     * 
     * @return The orders.
     */
    public Orders getOrders()
    {
        return orders;
    }

    /**
     * Get when lifts and runs open.
     * 
     * @return The rules.
     */
    public OperationRules getRules()
    {
        return rules;
    }

    /**
     * Tell whether a run is built, open or not.
     * 
     * @return <code>true</code> if one is.
     */
    public boolean hasBuiltRun()
    {
        for (final Status run : runs)
        {
            if (run != Status.PLANNED)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Count the lifts under repair.
     * 
     * @return The count.
     */
    public int countBroken()
    {
        int count = 0;
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            count += getRepair(i) > 0 ? 1 : 0;
        }
        return count;
    }

    /**
     * Count the open lifts.
     * 
     * @return The count.
     */
    public int countLifts()
    {
        return count(lifts);
    }

    /**
     * Count the open runs.
     * 
     * @return The count.
     */
    public int countRuns()
    {
        return count(runs);
    }

    /**
     * Get the status of a lift or of a run before the weather.
     * 
     * @param built Whether it is built.
     * @param winter Whether the lifts may run.
     * @return The status.
     */
    private static Status getStatus(boolean built, boolean winter)
    {
        final Status open = winter ? Status.OPEN : Status.SEASON;
        return built ? open : Status.PLANNED;
    }

    /**
     * Get the status of a run with its snow.
     * 
     * @param run The run.
     * @param depth The snow, in centimeters.
     * @return The status.
     */
    private Status getStatus(Run run, double depth)
    {
        final Status open = depth < getNeeded(run) ? Status.SNOW : Status.OPEN;
        return orders.getRun(run) == Order.CLOSED ? Status.ORDER : open;
    }

    /**
     * Get the status of a lift with the weather.
     * 
     * @param lift The lift.
     * @param weather The weather.
     * @param snowpack The snow.
     * @return The status.
     */
    private Status getStatus(Lift lift, Weather weather, Snowpack snowpack)
    {
        final Station to = resort.stations().get(lift.to());
        final Status status;
        if (maintenance.getRepair(resort, lift) > 0)
        {
            status = Status.BROKEN;
        }
        else if (dark)
        {
            status = Status.POWER;
        }
        else if (orders.getLift(resort, lift) == Order.CLOSED)
        {
            status = Status.ORDER;
        }
        else if (weather.getGusts(to.altitude()) > rules.getGusts(lift.type()))
        {
            status = Status.WIND;
        }
        else if (rules.getDepth(lift.type()) > 0
                 && readLift(lift).getDepth(snowpack, 1, point -> 0) < rules.getDepth(lift.type()))
        {
            status = Status.SNOW;
        }
        else
        {
            status = Status.OPEN;
        }
        return status;
    }

    /**
     * Close what skiers cannot reach from the town, or cannot come back from, and the lifts that lead to no open run.
     */
    private void link()
    {
        final Access access = new Access(resort, i -> lifts[i] == Status.OPEN, i -> runs[i] == Status.OPEN, entrance);
        for (int i = 0; i < runs.length; i++)
        {
            if (runs[i] == Status.OPEN && !access.isSkied(i))
            {
                runs[i] = Status.LINK;
            }
        }
        final boolean[] useful = findUseful();
        for (int i = 0; i < lifts.length; i++)
        {
            if (lifts[i] == Status.OPEN
                && (access.getLift(i) != Access.Link.LINKED || !isUseful(resort.lifts().get(i), useful)))
            {
                lifts[i] = Status.LINK;
            }
        }
    }

    /**
     * Close the lifts nobody is there to run, the least useful first: each day has its own, as those stopped by the
     * wind or by a repair leave their people to the others.
     */
    private void rest()
    {
        while (countCrew() > team.crew())
        {
            lifts[findSpare()] = Status.STAFF;
            link();
        }
    }

    /**
     * Count the people the open lifts need.
     * 
     * @return The count.
     */
    public int countCrew()
    {
        int crew = 0;
        for (int i = 0; i < lifts.length; i++)
        {
            crew += lifts[i] == Status.OPEN ? team.getCrew(resort.lifts().get(i).type()) : 0;
        }
        return crew;
    }

    /**
     * Find the open lift that closes the least runs with it, then the one that carries the fewest skiers.
     * 
     * @return Its index.
     */
    private int findSpare()
    {
        int spare = 0;
        double least = Double.MAX_VALUE;
        for (int i = 0; i < lifts.length; i++)
        {
            if (lifts[i] == Status.OPEN)
            {
                // A share of a meter, only to choose between lifts that close the same runs.
                final double lost = getLost(i) + resort.lifts().get(i).type().getFigures().capacity() / CAPACITY;
                if (lost < least)
                {
                    least = lost;
                    spare = i;
                }
            }
        }
        return spare;
    }

    /**
     * Get the open runs that close with a lift.
     * 
     * @param closed The index of the lift.
     * @return Their length, in meters.
     */
    private double getLost(int closed)
    {
        final Access access = new Access(resort,
                                         i -> i != closed && lifts[i] == Status.OPEN,
                                         i -> runs[i] == Status.OPEN,
                                         entrance);
        double lost = 0;
        for (int i = 0; i < runs.length; i++)
        {
            lost += runs[i] == Status.OPEN && !access.isSkied(i) ? resort.runs().get(i).profile().length() : 0;
        }
        return lost;
    }

    /**
     * Share the open runs between the drivers: those that need it most first, then the easiest, as good skiers
     * mind rough snow the least.
     */
    private void groom()
    {
        forgotten = new boolean[runs.length];
        final List<Integer> open = new ArrayList<>();
        for (int i = 0; i < runs.length; i++)
        {
            if (runs[i] == Status.OPEN && orders.isGroomed(resort.runs().get(i)))
            {
                open.add(Integer.valueOf(i));
            }
        }
        open.sort(Comparator.comparing((Integer i) -> Need.of(getNightNeed(i.intValue())))
                            .reversed()
                            .thenComparing(i -> resort.runs().get(i.intValue()).grade()));
        double left = team.reach();
        for (final Integer index : open)
        {
            final double work = getWork(index.intValue(), getNightNeed(index.intValue()));
            forgotten[index.intValue()] = work > left;
            left -= work > left ? 0 : work;
        }
    }

    /**
     * Find the stations from where open lifts lead to an open run.
     * 
     * @return Whether each station does.
     */
    private boolean[] findUseful()
    {
        final boolean[] useful = new boolean[resort.stations().size()];
        for (int i = 0; i < runs.length; i++)
        {
            if (runs[i] == Status.OPEN && resort.runs().get(i).start().isStation())
            {
                useful[resort.runs().get(i).start().station()] = true;
            }
        }
        boolean found = true;
        while (found)
        {
            found = spread(useful);
        }
        return useful;
    }

    /**
     * Go down the open lifts from the stations that lead to an open run.
     * 
     * @param useful Whether each station leads to one, changed.
     * @return <code>true</code> if a station was found.
     */
    private boolean spread(boolean[] useful)
    {
        boolean found = false;
        for (int i = 0; i < lifts.length; i++)
        {
            final Lift lift = resort.lifts().get(i);
            if (lifts[i] == Status.OPEN && isUseful(lift, useful))
            {
                found |= !useful[lift.from()] || lift.hasMidStation() && !useful[lift.mid()] && useful[lift.to()];
                useful[lift.from()] = true;
                if (lift.hasMidStation())
                {
                    useful[lift.mid()] |= useful[lift.to()];
                }
            }
        }
        return found;
    }

    /**
     * Get the ground under a run.
     * 
     * @param path Its line.
     * @return The ground.
     */
    private Slope getSlope(Path path)
    {
        Slope slope = slopes.get(path);
        if (slope == null)
        {
            final double[] xs = new double[path.size()];
            final double[] ys = new double[xs.length];
            for (int i = 0; i < xs.length; i++)
            {
                xs[i] = path.getX(i);
                ys[i] = path.getY(i);
            }
            slope = new Slope(terrain, xs, ys);
            slopes.put(path, slope);
        }
        return slope;
    }

    /**
     * Read the ground under a lift.
     * 
     * @param lift The lift.
     * @return The ground.
     */
    private Slope readLift(Lift lift)
    {
        final List<GroundPoint> line = resort.getLine(lift);
        final double[] xs = new double[(line.size() - 1) * LIFT_POINTS];
        final double[] ys = new double[xs.length];
        for (int i = 0; i < xs.length; i++)
        {
            final GroundPoint from = line.get(i / LIFT_POINTS);
            final GroundPoint to = line.get(i / LIFT_POINTS + 1);
            final double share = i % LIFT_POINTS / (LIFT_POINTS - 1.0);
            xs[i] = Maths.mix(from.x(), to.x(), share);
            ys[i] = Maths.mix(from.y(), to.y(), share);
        }
        return new Slope(terrain, xs, ys);
    }

    /**
     * Tell whether a lift leads to an open run, from its top or from its mid station.
     * 
     * @param lift The lift.
     * @param useful Whether each station leads to one.
     * @return <code>true</code> if it does.
     */
    private static boolean isUseful(Lift lift, boolean[] useful)
    {
        return useful[lift.to()] || lift.hasMidStation() && useful[lift.mid()];
    }

    /**
     * Count what is open.
     * 
     * @param statuses The statuses.
     * @return The count.
     */
    private static int count(Status[] statuses)
    {
        return (int) Arrays.stream(statuses).filter(status -> status == Status.OPEN).count();
    }
}
