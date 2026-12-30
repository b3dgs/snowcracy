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
package com.b3dgs.snowcracy.maintenance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.resort.Cable;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The state of the lifts: how much of their life they have used, and those under repair. A lift that nothing is known
 * of is new. The same area always has the same breakdowns on the same lifts.
 */
public final class Maintenance
{
    /** The name of the days of life used. */
    private static final String USED_KEY = "used";
    /** The name of the days of repair left. */
    private static final String REPAIRS_KEY = "repairs";
    /** What makes the numbers of the breakdowns other than those of the weather and of the visitors. */
    private static final long SALT = 0x4C49_4654_5745_4152L;

    /** The rules. */
    private final MaintenanceRules rules;
    /** What makes this area different from another. */
    private final long seed;
    /** The days a lift must be able to run before the next occasion to overhaul it. */
    private final int winter;
    /** The numbers of a day. */
    private final RandomSource random = new RandomSource(SALT);
    /** The days of life each lift has used. */
    private final Map<Cable, Double> used = new HashMap<>();
    /** The days of repair each broken lift still needs. */
    private final Map<Cable, Integer> repairs = new HashMap<>();

    /**
     * Create the state of new lifts.
     * 
     * @param rules The rules.
     * @param seed What makes this area different from another.
     * @param winter The days of a winter.
     */
    public Maintenance(MaintenanceRules rules, long seed, int winter)
    {
        super();
        this.rules = rules;
        this.seed = seed ^ SALT;
        this.winter = winter;
    }

    /**
     * Get the rules.
     * 
     * @return The rules.
     */
    public MaintenanceRules getRules()
    {
        return rules;
    }

    /**
     * Give a past to the lifts of a resort that is there at the start.
     * 
     * @param resort The resort.
     */
    public void age(Resort resort)
    {
        random.reseed(RandomSource.mix64(seed));
        for (final Lift lift : resort.lifts())
        {
            final double share = random.nextDouble() * rules.oldest();
            used.put(Cable.of(resort, lift), Double.valueOf(share * rules.getLife(lift.type())));
        }
    }

    /**
     * Do the works of the summer: what is built or overhauled is like new.
     * 
     * @param resort The resort.
     * @param kept The lifts that were already there, and that are not overhauled.
     */
    public void build(Resort resort, Predicate<Lift> kept)
    {
        // What is kept may depend on the wear: it is asked before anything changes.
        final Set<Cable> old = new HashSet<>();
        for (final Lift lift : resort.lifts())
        {
            if (kept.test(lift))
            {
                old.add(Cable.of(resort, lift));
            }
        }
        used.keySet().retainAll(old);
        repairs.keySet().retainAll(old);
    }

    /**
     * End a day: the lifts that were open wear, and the repairs go on.
     * 
     * @param resort The resort.
     * @param open The lifts that were open, from their index.
     * @param use How full each of them was, from 0 to 1.
     */
    public void pass(Resort resort, IntPredicate open, IntToDoubleFunction use)
    {
        repairs.replaceAll((cable, days) -> Integer.valueOf(days.intValue() - 1));
        repairs.values().removeIf(days -> days.intValue() <= 0);
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            if (open.test(i))
            {
                used.merge(Cable.of(resort, resort.lifts().get(i)),
                           Double.valueOf(rules.getWear(use.applyAsDouble(i))),
                           Double::sum);
            }
        }
    }

    /**
     * Draw the breakdowns of a day.
     * 
     * @param resort The resort.
     * @param day The number of the day.
     * @param open The lifts that would be open, from their index: the others do not run.
     * @return The lifts that break down.
     */
    public List<Breakdown> breakDown(Resort resort, int day, IntPredicate open)
    {
        // Each day has its own numbers: a saved game goes on as if it had not stopped.
        random.reseed(RandomSource.mix64(seed + day));
        final List<Breakdown> breakdowns = new ArrayList<>();
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            // All the numbers are drawn, so that a lift does not depend on the state of the others.
            final double chance = random.nextDouble();
            final double severity = random.nextDouble();
            final double length = random.nextDouble();
            final Lift lift = resort.lifts().get(i);
            final double worn = getUsed(resort, lift);
            if (open.test(i) && chance < rules.getChance(worn))
            {
                final boolean serious = severity < rules.getSerious(worn);
                final int least = serious ? rules.shortest() : 1;
                final int most = serious ? rules.longest() : rules.brief();
                final int days = least + (int) (length * (most - least + 1));
                repairs.put(Cable.of(resort, lift), Integer.valueOf(days));
                breakdowns.add(new Breakdown(lift, days, serious));
            }
        }
        return breakdowns;
    }

    /**
     * Get the part of its life a lift has used.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return The part, 0 when it is new, over 1 when its overhaul is late.
     */
    public double getUsed(Resort resort, Lift lift)
    {
        return getUsedDays(resort, lift) / rules.getLife(lift.type());
    }

    /**
     * Get the days a lift can still run before its overhaul is due.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return The open days of a usual use, negative when the overhaul is late.
     */
    public double getDaysLeft(Resort resort, Lift lift)
    {
        return rules.getLife(lift.type()) - getUsedDays(resort, lift);
    }

    /**
     * Check if a lift needs its overhaul before the next winter, because it could not last until the end of it.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return <code>true</code> if it does.
     */
    public boolean isDue(Resort resort, Lift lift)
    {
        return getDaysLeft(resort, lift) < winter;
    }

    /**
     * Get the days of repair a lift still needs, the current one included.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return The days, 0 when it is not broken.
     */
    public int getRepair(Resort resort, Lift lift)
    {
        return repairs.getOrDefault(Cable.of(resort, lift), Integer.valueOf(0)).intValue();
    }

    /**
     * Write the state.
     * 
     * @param resort The resort.
     * @param file What is written.
     */
    public void write(Resort resort, StateWriter file)
    {
        file.put(USED_KEY, resort.lifts().stream().mapToDouble(lift -> getUsedDays(resort, lift)).toArray());
        file.put(REPAIRS_KEY, resort.lifts().stream().mapToInt(lift -> getRepair(resort, lift)).toArray());
    }

    /**
     * Read the state. The lifts of a game saved before they could wear are new.
     * 
     * @param resort The resort.
     * @param file What was written.
     * @throws IllegalArgumentException If there is another number of lifts.
     */
    public void read(Resort resort, StateReader file)
    {
        final double[] days = new double[resort.lifts().size()];
        final int[] repair = new int[days.length];
        file.fill(USED_KEY, days);
        file.fill(REPAIRS_KEY, repair);
        used.clear();
        repairs.clear();
        for (int i = 0; i < days.length; i++)
        {
            final Cable cable = Cable.of(resort, resort.lifts().get(i));
            if (days[i] > 0)
            {
                used.put(cable, Double.valueOf(days[i]));
            }
            if (repair[i] > 0)
            {
                repairs.put(cable, Integer.valueOf(repair[i]));
            }
        }
    }

    /**
     * Get the days of life a lift has used.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return The days.
     */
    private double getUsedDays(Resort resort, Lift lift)
    {
        return used.getOrDefault(Cable.of(resort, lift), Double.valueOf(0)).doubleValue();
    }
}
