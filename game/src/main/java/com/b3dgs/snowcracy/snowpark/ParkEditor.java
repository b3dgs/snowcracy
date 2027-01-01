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
package com.b3dgs.snowcracy.snowpark;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.function.LongPredicate;
import java.util.function.Supplier;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The snowpark of a resort, which the player places on a run and fills. The shapers do the changes in the following
 * night, in any season, and each change can be undone until then.
 */
public final class ParkEditor
{
    /** The name of the place in a saved game. */
    private static final String PLACE_KEY = "place";
    /** The name of the place where the shapers worked last in a saved game. */
    private static final String SHAPED_KEY = "shaped";
    /** The name of what stands in the park in a saved game. */
    private static final String FEATURES_KEY = "features";
    /** The name of the type of a feature in a saved game. */
    private static final String TYPE_KEY = "type";
    /** The name of its column in a saved game. */
    private static final String X_KEY = "x";
    /** The name of its row in a saved game. */
    private static final String Y_KEY = "y";
    /** The name of what tells that it is shaped in a saved game. */
    private static final String BUILT_KEY = "built";

    /** The ground. */
    private final Terrain terrain;
    /** What things cost, need and give. */
    private final ParkRules rules;
    /** Gives the resort as the player plans it. */
    private final Supplier<Resort> resort;
    /** The parks before each change, the last one first. */
    private final Deque<State> past = new ArrayDeque<>();
    /** Tells whether something more can be paid. */
    private LongPredicate purse = cost -> true;
    /** The park as it will be. */
    private State state = new State(null, ParkPlan.EMPTY);
    /** The park as it was shaped in the last night. */
    private State built = state;
    /** Counts the changes. */
    private int changes;

    /**
     * Create the editor of a resort without a park.
     * 
     * @param terrain The ground.
     * @param rules What things cost, need and give.
     * @param resort Gives the resort as the player plans it.
     */
    public ParkEditor(Terrain terrain, ParkRules rules, Supplier<Resort> resort)
    {
        super();
        this.terrain = terrain;
        this.rules = rules;
        this.resort = resort;
    }

    /**
     * Set what pays for the changes. Without it, everything can be planned.
     * 
     * @param payer Tells whether more can be paid than what is already planned, in Flakes.
     */
    public void setPurse(LongPredicate payer)
    {
        purse = payer;
    }

    /**
     * Get what things cost, need and give.
     * 
     * @return The rules.
     */
    public ParkRules getRules()
    {
        return rules;
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    public Terrain getTerrain()
    {
        return terrain;
    }

    /**
     * Get the park as it will be.
     * 
     * @return What stands in it, after the last change.
     */
    public ParkPlan getPlan()
    {
        return state.plan;
    }

    /**
     * Tell whether the player placed a park.
     * 
     * @return <code>true</code> once there is one.
     */
    public boolean isPlaced()
    {
        return state.place != null;
    }

    /**
     * Get where the sign of the park is on the map.
     * 
     * @return The middle of the park, <code>null</code> if it is not placed or if its run is gone.
     */
    public GroundPoint getSign()
    {
        final ParkSite site = getSite();
        return site == null ? null : site.getPlace();
    }

    /**
     * Get the run the park is on.
     * 
     * @return The part of the run, <code>null</code> without a park or once its run is removed.
     */
    public ParkSite getSite()
    {
        return ParkSite.find(resort.get(), state.place);
    }

    /**
     * Tell whether the shapers have worked where the park is now.
     * 
     * @return <code>false</code> until the night after the park is placed somewhere else.
     */
    public boolean isShaped()
    {
        return isPlaced() && Objects.equals(state.place, built.place);
    }

    /**
     * Get the count of the changes, to show the park again only then.
     * 
     * @return The count.
     */
    public int getChanges()
    {
        return changes;
    }

    /**
     * Tell why the park cannot be somewhere.
     * 
     * @param site The part of a run, <code>null</code> for none.
     * @return The problem.
     */
    public ParkProblem check(ParkSite site)
    {
        return site == null ? ParkProblem.NO_RUN : site.check(terrain, rules);
    }

    /**
     * Place the park, with all that stands in it.
     * 
     * @param site The part of a run.
     * @return <code>false</code> if no park can be there: nothing changes.
     */
    public boolean place(ParkSite site)
    {
        final boolean possible = check(site) == ParkProblem.NONE;
        if (possible && !site.getPlace().equals(state.place))
        {
            change(new State(site.getPlace(), state.plan));
        }
        return possible;
    }

    /**
     * Tell why a feature cannot be planned.
     * 
     * @param fixture The feature at its place.
     * @return The problem.
     */
    public ParkProblem check(Fixture fixture)
    {
        final ParkProblem problem = state.plan.check(fixture);
        final long cost = isBuilt(fixture) ? 0 : rules.get(fixture.feature()).price();
        return problem == ParkProblem.NONE && cost > 0 && !purse.test(cost) ? ParkProblem.MONEY : problem;
    }

    /**
     * Plan a feature.
     * 
     * @param fixture The feature at its place.
     * @return <code>false</code> if the park cannot take it: nothing changes.
     */
    public boolean add(Fixture fixture)
    {
        final boolean possible = check(fixture) == ParkProblem.NONE;
        if (possible)
        {
            change(new State(state.place, state.plan.with(fixture)));
        }
        return possible;
    }

    /**
     * Remove a feature. Nothing is given back.
     * 
     * @param fixture The feature at its place.
     */
    public void remove(Fixture fixture)
    {
        change(new State(state.place, state.plan.without(fixture)));
    }

    /**
     * Tell whether a feature is shaped.
     * 
     * @param fixture A feature of the plan.
     * @return <code>false</code> if it is only planned.
     */
    public boolean isBuilt(Fixture fixture)
    {
        return built.plan.fixtures().contains(fixture);
    }

    /**
     * Get what the next night will cost.
     * 
     * @return The cost of what is not shaped yet, in Flakes.
     */
    public long getPlanned()
    {
        return getCost(false);
    }

    /**
     * Get what the features that are shaped cost.
     * 
     * @return The cost, in Flakes.
     */
    public long getValue()
    {
        return getCost(true);
    }

    /**
     * Get what a part of the park costs.
     * 
     * @param done Whether to count what is shaped, or what is not.
     * @return The cost, in Flakes.
     */
    private long getCost(boolean done)
    {
        long cost = 0;
        for (final Fixture fixture : state.plan.fixtures())
        {
            cost += isBuilt(fixture) == done ? rules.get(fixture.feature()).price() : 0;
        }
        return cost;
    }

    /**
     * Tell whether there is a change to undo.
     * 
     * @return <code>true</code> if there is one.
     */
    public boolean isUndoable()
    {
        return !past.isEmpty();
    }

    /**
     * Undo the last change, if any.
     */
    public void undo()
    {
        if (!past.isEmpty())
        {
            state = past.pop();
            changes++;
        }
    }

    /**
     * Shape what is planned, for good.
     */
    public void build()
    {
        if (!state.equals(built) || !past.isEmpty())
        {
            past.clear();
            built = state;
            changes++;
        }
    }

    /**
     * Take a change.
     * 
     * @param next The park after it.
     */
    private void change(State next)
    {
        past.push(state);
        state = next;
        changes++;
    }

    /**
     * Write the park for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        if (isPlaced())
        {
            file.put(PLACE_KEY, state.place.x(), state.place.y());
            file.put(SHAPED_KEY, isShaped());
            file.putList(FEATURES_KEY, state.plan.fixtures(), (fixture, part) ->
            {
                part.put(TYPE_KEY, fixture.feature());
                part.put(X_KEY, fixture.tx());
                part.put(Y_KEY, fixture.ty());
                part.put(BUILT_KEY, isBuilt(fixture));
            });
        }
    }

    /**
     * Read the park again from a saved game.
     * 
     * @param file What was written, nothing for a game without a park.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        past.clear();
        state = new State(null, ParkPlan.EMPTY);
        built = state;
        changes++;
        if (file.has(PLACE_KEY))
        {
            final double[] place = file.getDoubles(PLACE_KEY);
            if (place.length != 2)
            {
                throw new IllegalArgumentException("The saved park has no place");
            }
            ParkPlan plan = ParkPlan.EMPTY;
            final List<Fixture> done = new ArrayList<>();
            for (final StateReader part : file.getList(FEATURES_KEY))
            {
                final Fixture fixture = new Fixture(part.getEnum(TYPE_KEY, Feature.BOX),
                                                    part.getInt(X_KEY, 0),
                                                    part.getInt(Y_KEY, 0));
                if (plan.check(fixture) != ParkProblem.NONE)
                {
                    throw new IllegalArgumentException("The saved park has no room for " + fixture);
                }
                plan = plan.with(fixture);
                if (part.getBoolean(BUILT_KEY, true))
                {
                    done.add(fixture);
                }
            }
            final GroundPoint point = new GroundPoint(place[0], place[1]);
            state = new State(point, plan);
            built = new State(file.getBoolean(SHAPED_KEY, true) ? point : null, new ParkPlan(done));
        }
    }

    /**
     * A park.
     * 
     * @param place The place it is around, <code>null</code> without a park.
     * @param plan What stands in it.
     */
    private record State(GroundPoint place, ParkPlan plan)
    {
        // Values only.
    }
}
