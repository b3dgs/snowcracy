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
package com.b3dgs.snowcracy.road;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.LongPredicate;

import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.construction.Schedule;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * How the visitors reach the resort: the car parks away from the town, the shuttles, and what the road is today.
 */
public final class RoadAccess
{
    /** The name of the car parks built in a saved game. */
    private static final String BUILT_KEY = "built";
    /** The name of the car parks planned. */
    private static final String PLANNED_KEY = "planned";
    /** The name of the works in progress. */
    private static final String WORKS_KEY = "works";
    /** The name of the shuttles. */
    private static final String SHUTTLES_KEY = "shuttles";
    /** The name of the day. */
    private static final String DAY_KEY = "day";
    /** The car parks. */
    private static final CarPark[] PARKS = CarPark.values();

    /** What the road follows. */
    private final RoadRules rules;
    /** Where the roads are. */
    private final RoadMap map;
    /** Whether the game sends the shuttles that are needed. */
    private final BooleanSupplier automatic;
    /** The visitors whose cars each car park takes. */
    private final int[] built = new int[PARKS.length];
    /** Those it will take once the works are done. */
    private final int[] planned = new int[PARKS.length];
    /** The works in progress. */
    private final Schedule<CarPark> schedule = new Schedule<>();
    /** Tells whether something more can be paid. */
    private LongPredicate purse = cost -> true;
    /** Whether what is built can be removed now. */
    private BooleanSupplier works = () -> true;
    /** Told once a car park is larger or smaller. */
    private Runnable listener = () ->
    {
        // Nobody to tell.
    };
    /** The shuttles the player asks for. */
    private int shuttles;
    /** What the road is today. */
    private RoadDay day = RoadDay.rest(RoadState.CLEAR, 0);

    /** Whether a lift starts near the car park on the heights. */
    private boolean served;

    /**
     * Create the access.
     * 
     * @param rules What the road follows.
     * @param map Where the roads are.
     * @param automatic Whether the game sends the shuttles that are needed.
     */
    public RoadAccess(RoadRules rules, RoadMap map, BooleanSupplier automatic)
    {
        super();
        this.rules = rules;
        this.map = map;
        this.automatic = automatic;
    }

    /**
     * Set what pays for the car parks. Without it, everything can be planned.
     * 
     * @param payer Tells whether a cost, in Flakes, can be paid too.
     */
    public void setPurse(LongPredicate payer)
    {
        purse = payer;
    }

    /**
     * Set when what is built can be removed. Without it, it always can.
     * 
     * @param season Tells whether it can now.
     */
    public void setWorks(BooleanSupplier season)
    {
        works = season;
    }

    /**
     * Set what follows the changes of the car parks.
     * 
     * @param told Run after each change.
     */
    public void setListener(Runnable told)
    {
        listener = told;
    }

    /**
     * Get what the road follows.
     * 
     * @return The rules.
     */
    public RoadRules getRules()
    {
        return rules;
    }

    /**
     * Get where the roads are.
     * 
     * @return The map of the roads.
     */
    public RoadMap getMap()
    {
        return map;
    }

    /**
     * Get what the road is today.
     * 
     * @return The day.
     */
    public RoadDay getDay()
    {
        return day;
    }

    /**
     * Get the visitors whose cars a car park takes.
     * 
     * @param park The car park.
     * @return The visitors.
     */
    public int getBuilt(CarPark park)
    {
        return built[park.ordinal()];
    }

    /**
     * Get those it will take once the works are done.
     * 
     * @param park The car park.
     * @return The visitors.
     */
    public int getPlanned(CarPark park)
    {
        return planned[park.ordinal()];
    }

    /**
     * Tell why a car park cannot be made larger or smaller.
     * 
     * @param park The car park.
     * @param steps How many steps larger, negative for smaller.
     * @return The reason, {@link ParkProblem#NONE} if it can.
     */
    public ParkProblem check(CarPark park, int steps)
    {
        final int next = getPlanned(park) + steps * rules.step();
        final ParkProblem problem;
        if (!map.has(park))
        {
            problem = ParkProblem.NO_ROAD;
        }
        else if (next < 0)
        {
            problem = ParkProblem.EMPTY;
        }
        else if (next > rules.parks().get(park).most())
        {
            problem = ParkProblem.FULL;
        }
        else if (steps < 0 && next < getBuilt(park) && !works.getAsBoolean())
        {
            problem = ParkProblem.BUILT;
        }
        else
        {
            final long more = getPrice(park, next) - getPrice(park, getPlanned(park));
            problem = more > 0 && !purse.test(more) ? ParkProblem.MONEY : ParkProblem.NONE;
        }
        return problem;
    }

    /**
     * Make a car park larger or smaller. Nothing is given back for what was built.
     * 
     * @param park The car park.
     * @param steps How many steps larger, negative for smaller.
     * @return <code>true</code> if it could.
     */
    public boolean change(CarPark park, int steps)
    {
        final boolean possible = check(park, steps) == ParkProblem.NONE;
        if (possible)
        {
            final int index = park.ordinal();
            planned[index] += steps * rules.step();
            built[index] = Math.min(built[index], planned[index]);
            listener.run();
        }
        return possible;
    }

    /**
     * Get the price of what a car park has over what is built.
     * 
     * @param park The car park.
     * @param places The visitors it takes.
     * @return The price, in Flakes.
     */
    private long getPrice(CarPark park, int places)
    {
        return rules.getPrice(park, Math.max(0, places - getBuilt(park)));
    }

    /**
     * Get what the works will cost.
     * 
     * @return The cost, in Flakes.
     */
    public long getPlanned()
    {
        long cost = 0;
        for (final CarPark park : PARKS)
        {
            cost += getPrice(park, getPlanned(park));
        }
        return cost;
    }

    /**
     * Get what the car parks built cost.
     * 
     * @return The cost, in Flakes.
     */
    public long getValue()
    {
        long cost = 0;
        for (final CarPark park : PARKS)
        {
            cost += rules.getPrice(park, getBuilt(park));
        }
        return cost;
    }

    /**
     * Work for a day on what is planned.
     * 
     * @param open Whether new works can start.
     * @return <code>true</code> if a car park is finished.
     */
    public boolean pass(boolean open)
    {
        final Map<CarPark, Integer> needed = new EnumMap<>(CarPark.class);
        for (final CarPark park : PARKS)
        {
            if (getPlanned(park) > getBuilt(park))
            {
                needed.put(park, Integer.valueOf(getDays(park)));
            }
        }
        final Set<CarPark> finished = schedule.pass(needed, open);
        finished.forEach(park -> built[park.ordinal()] = getPlanned(park));
        return !finished.isEmpty();
    }

    /**
     * Get how long the works of a car park last.
     * 
     * @param park The car park.
     * @return The days.
     */
    private int getDays(CarPark park)
    {
        return rules.getDays(park, getPlanned(park) - getBuilt(park));
    }

    /**
     * Get how far the works of a car park are.
     * 
     * @param park The car park.
     * @return The progress, <code>null</code> if there is nothing to build.
     */
    public Progress getProgress(CarPark park)
    {
        return getPlanned(park) > getBuilt(park) ? new Progress(schedule.getDone(park), getDays(park)) : null;
    }

    /**
     * Tell whether works are in progress.
     * 
     * @return <code>true</code> if some are.
     */
    public boolean isWorking()
    {
        return !schedule.isEmpty();
    }

    /**
     * Get the shuttles the player asks for. Only used when the game does not send them.
     * 
     * @return The shuttles.
     */
    public int getShuttles()
    {
        return shuttles;
    }

    /**
     * Change the shuttles for the next morning.
     * 
     * @param change How many more, negative for fewer.
     */
    public void changeShuttles(int change)
    {
        shuttles = Maths.clamp(shuttles + change, 0, rules.shuttle().most());
    }

    /**
     * Let the player choose the shuttles, from those of the game.
     */
    public void startShuttles()
    {
        shuttles = day.shuttles();
    }

    /**
     * Let nobody come.
     * 
     * @param state The state of the road.
     */
    public void rest(RoadState state)
    {
        day = RoadDay.rest(state, automatic.getAsBoolean() ? 0 : shuttles);
    }

    /**
     * Let the visitors of a morning come.
     * 
     * @param morning What the road has to bring up.
     * @return Those who came for the day.
     */
    public int open(Morning morning)
    {
        day = new Marshal(rules,
                          morning,
                          getBuilt(CarPark.VALLEY),
                          getBuilt(CarPark.HEIGHTS),
                          automatic.getAsBoolean() ? -1 : shuttles).open();
        return day.getPeople();
    }

    /**
     * Get what those who come today think of their way.
     * 
     * @return From nearly 0 to 1.
     */
    public double getMark()
    {
        return rules.traffic().getMark(day.lost());
    }

    /**
     * Get what those who need a shuttle today think of it.
     * 
     * @return The mark, from 0 to 1.
     */
    public double getShuttleMark()
    {
        return rules.traffic().getMark(day.waiting());
    }

    /**
     * Get what the shuttles cost today.
     * 
     * @return The cost, in Flakes.
     */
    public long getCost()
    {
        return Math.round(day.shuttles() * rules.shuttle().price());
    }

    /**
     * Write the access for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(BUILT_KEY, built);
        file.put(PLANNED_KEY, planned);
        file.put(WORKS_KEY, Arrays.stream(PARKS).mapToInt(schedule::getDone).toArray());
        file.put(SHUTTLES_KEY, shuttles);
        file.putPart(DAY_KEY, day::write);
    }

    /**
     * Read the access again from a saved game. One saved before the car parks has none.
     * 
     * @param file What was written.
     */
    public void read(StateReader file)
    {
        file.fill(BUILT_KEY, built);
        file.fill(PLANNED_KEY, planned);
        final int[] days = new int[PARKS.length];
        file.fill(WORKS_KEY, days);
        schedule.clear();
        for (final CarPark park : PARKS)
        {
            schedule.set(park, days[park.ordinal()]);
        }
        shuttles = file.getInt(SHUTTLES_KEY, 0);
        day = RoadDay.read(file.getPart(DAY_KEY));
    }

    /**
     * Take the lifts of the day.
     * 
     * @param near Whether one starts near the car park on the heights.
     */
    public void setServed(boolean near)
    {
        served = near;
    }

    /**
     * Tell whether a lift starts near the car park on the heights.
     * 
     * @return <code>true</code> if one does, <code>false</code> if a shuttle brings the skiers down to the town.
     */
    public boolean isServed()
    {
        return served;
    }
}
