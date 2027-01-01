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

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.ToIntFunction;
import java.util.stream.IntStream;

import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.construction.Schedule;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.Cable;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Knows what is built among what the player planned, and how far the works of the rest are. A lift is known by its two
 * stations, a run by its line, snow cannons by their model and their place: another name, level or mode does not make
 * another one. But a run made a ski route, or the opposite, is one more work.
 */
public final class Works
{
    /** The name of the lifts in a saved game. */
    private static final String LIFTS_KEY = "lifts";
    /** The name of the runs in a saved game. */
    private static final String RUNS_KEY = "runs";
    /** The name of the snow cannons in a saved game. */
    private static final String CANNONS_KEY = "cannons";
    /** The name of the cross-country ski trails in a saved game. */
    private static final String TRAILS_KEY = "trails";
    /** The name of the blasting lines in a saved game. */
    private static final String BLASTS_KEY = "blasts";
    /** What follows the name of what is built for the works in progress. */
    private static final String DAYS = "_days";

    /** The lifts built. */
    private final Set<Cable> lifts = new HashSet<>();
    /** The lines of the runs built, and whether each one is a ski route. */
    private final Map<Path, Boolean> runs = new IdentityHashMap<>();
    /** The snow cannons built, all in the same mode. */
    private final Set<CannonLine> cannons = new HashSet<>();
    /** The lines of the cross-country ski trails built. */
    private final Set<Path> trails = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The blasting lines built. */
    private final Set<BlastLine> blasts = new HashSet<>();
    /** How long the works last. */
    private final WorkRules rules;
    /** The works of the lifts. */
    private final Schedule<Cable> liftWorks = new Schedule<>();
    /** The works of the runs. */
    private final Schedule<Track> runWorks = new Schedule<>();
    /** The works of the snow cannons, all in the same mode. */
    private final Schedule<CannonLine> cannonWorks = new Schedule<>();
    /** The works of the cross-country ski trails. */
    private final Schedule<Path> trailWorks = new Schedule<>();
    /** The works of the blasting lines. */
    private final Schedule<BlastLine> blastWorks = new Schedule<>();

    /**
     * Create the works, with nothing built.
     * 
     * @param rules How long they last.
     */
    public Works(WorkRules rules)
    {
        super();
        this.rules = rules;
    }

    /**
     * Get how long the works last.
     * 
     * @return The rules.
     */
    public WorkRules getRules()
    {
        return rules;
    }

    /**
     * Work for a day on what is planned.
     * 
     * @param resort The plan.
     * @param open Whether new works can start.
     * @return <code>true</code> if something is finished.
     */
    public boolean pass(Resort resort, boolean open)
    {
        final Map<Cable, Integer> newLifts = new HashMap<>();
        resort.lifts()
              .stream()
              .filter(lift -> !isBuilt(resort, lift))
              .forEach(lift -> newLifts.put(Cable.of(resort, lift), Integer.valueOf(rules.getDays(lift))));
        final Map<Track, Integer> newRuns = new HashMap<>();
        resort.runs()
              .stream()
              .filter(run -> !isBuilt(run))
              .forEach(run -> newRuns.put(Track.of(run), Integer.valueOf(rules.getDays(run))));
        final Map<CannonLine, Integer> newCannons = new HashMap<>();
        resort.cannons()
              .stream()
              .filter(line -> !isBuilt(line))
              .forEach(line -> newCannons.put(line.with(CannonMode.AUTOMATIC), Integer.valueOf(rules.getDays(line))));
        final Map<Path, Integer> newTrails = new HashMap<>();
        resort.trails()
              .stream()
              .filter(trail -> !isBuilt(trail))
              .forEach(trail -> newTrails.put(trail.path(), Integer.valueOf(rules.getDays(trail))));
        final Map<BlastLine, Integer> newBlasts = new HashMap<>();
        resort.blasts()
              .stream()
              .filter(line -> !isBuilt(line))
              .forEach(line -> newBlasts.put(line, Integer.valueOf(rules.getDays(line))));

        boolean finished = lifts.addAll(liftWorks.pass(newLifts, open));
        for (final Track slope : runWorks.pass(newRuns, open))
        {
            runs.put(slope.path(), Boolean.valueOf(slope.route()));
            finished = true;
        }
        finished |= cannons.addAll(cannonWorks.pass(newCannons, open));
        finished |= trails.addAll(trailWorks.pass(newTrails, open));
        finished |= blasts.addAll(blastWorks.pass(newBlasts, open));
        return finished;
    }

    /**
     * Take away what is not in the plan any more.
     * 
     * @param resort The plan.
     */
    public void clean(Resort resort)
    {
        final Set<Cable> planned = new HashSet<>();
        resort.lifts().forEach(lift -> planned.add(Cable.of(resort, lift)));
        lifts.retainAll(planned);
        final Set<Path> lines = new HashSet<>();
        resort.runs().forEach(run -> lines.add(run.path()));
        runs.keySet().removeIf(path -> !lines.contains(path));
        final Set<CannonLine> guns = new HashSet<>();
        resort.cannons().forEach(line -> guns.add(line.with(CannonMode.AUTOMATIC)));
        cannons.retainAll(guns);
        final Set<Path> loops = new HashSet<>();
        resort.trails().forEach(trail -> loops.add(trail.path()));
        trails.removeIf(path -> !loops.contains(path));
        blasts.retainAll(new HashSet<>(resort.blasts()));
    }

    /**
     * Tell whether works are in progress.
     * 
     * @return <code>true</code> if some are.
     */
    public boolean isWorking()
    {
        final boolean mountain = !liftWorks.isEmpty() || !runWorks.isEmpty() || !blastWorks.isEmpty();
        return mountain || !cannonWorks.isEmpty() || !trailWorks.isEmpty();
    }

    /**
     * Get how far the works of a lift are.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return The progress, <code>null</code> once it is built.
     */
    public Progress getProgress(Resort resort, Lift lift)
    {
        return isBuilt(resort, lift) ? null
                                     : new Progress(liftWorks.getDone(Cable.of(resort, lift)), rules.getDays(lift));
    }

    /**
     * Get how far the works of a run are.
     * 
     * @param run The run.
     * @return The progress, <code>null</code> once it is built.
     */
    public Progress getProgress(Run run)
    {
        return isBuilt(run) ? null : new Progress(runWorks.getDone(Track.of(run)), rules.getDays(run));
    }

    /**
     * Get how far the works of snow cannons are.
     * 
     * @param line The cannons.
     * @return The progress, <code>null</code> once they are built.
     */
    public Progress getProgress(CannonLine line)
    {
        return isBuilt(line) ? null
                             : new Progress(cannonWorks.getDone(line.with(CannonMode.AUTOMATIC)), rules.getDays(line));
    }

    /**
     * Get how far the works of a cross-country ski trail are.
     * 
     * @param trail The trail.
     * @return The progress, <code>null</code> once it is built.
     */
    public Progress getProgress(NordicTrail trail)
    {
        return isBuilt(trail) ? null : new Progress(trailWorks.getDone(trail.path()), rules.getDays(trail));
    }

    /**
     * Get how far the works of a blasting line are.
     * 
     * @param line The line.
     * @return The progress, <code>null</code> once it is built.
     */
    public Progress getProgress(BlastLine line)
    {
        return isBuilt(line) ? null : new Progress(blastWorks.getDone(line), rules.getDays(line));
    }

    /**
     * Have all that is planned built at once, as at the start of a resort that is already developed.
     * 
     * @param resort The plan.
     */
    public void build(Resort resort)
    {
        clear();
        resort.lifts().forEach(lift -> lifts.add(Cable.of(resort, lift)));
        resort.runs().forEach(this::build);
        resort.cannons().forEach(line -> cannons.add(line.with(CannonMode.AUTOMATIC)));
        resort.trails().forEach(trail -> trails.add(trail.path()));
        blasts.addAll(resort.blasts());
    }

    /**
     * Write what is built for a saved game, by its place in the resort.
     * 
     * @param resort The resort.
     * @param file Where to write.
     */
    public void write(Resort resort, StateWriter file)
    {
        file.put(LIFTS_KEY, find(resort.lifts().size(), i -> isBuilt(resort, resort.lifts().get(i))));
        file.put(RUNS_KEY, find(resort.runs().size(), i -> isBuilt(resort.runs().get(i))));
        file.put(CANNONS_KEY, find(resort.cannons().size(), i -> isBuilt(resort.cannons().get(i))));
        file.put(TRAILS_KEY, find(resort.trails().size(), i -> isBuilt(resort.trails().get(i))));
        file.put(BLASTS_KEY, find(resort.blasts().size(), i -> isBuilt(resort.blasts().get(i))));
        file.put(LIFTS_KEY + DAYS, count(resort.lifts(), lift -> liftWorks.getDone(Cable.of(resort, lift))));
        file.put(RUNS_KEY + DAYS, count(resort.runs(), run -> runWorks.getDone(Track.of(run))));
        file.put(CANNONS_KEY + DAYS,
                 count(resort.cannons(), line -> cannonWorks.getDone(line.with(CannonMode.AUTOMATIC))));
        file.put(TRAILS_KEY + DAYS, count(resort.trails(), trail -> trailWorks.getDone(trail.path())));
        file.put(BLASTS_KEY + DAYS, count(resort.blasts(), blastWorks::getDone));
    }

    /**
     * Read what is built again from a saved game.
     * 
     * @param resort The resort, read before.
     * @param file What was written.
     * @throws IndexOutOfBoundsException If it does not fit.
     */
    public void read(Resort resort, StateReader file)
    {
        clear();
        for (final int index : file.getInts(LIFTS_KEY))
        {
            lifts.add(Cable.of(resort, resort.lifts().get(index)));
        }
        for (final int index : file.getInts(RUNS_KEY))
        {
            build(resort.runs().get(index));
        }
        for (final int index : file.getInts(CANNONS_KEY))
        {
            cannons.add(resort.cannons().get(index).with(CannonMode.AUTOMATIC));
        }
        for (final int index : file.getInts(TRAILS_KEY))
        {
            trails.add(resort.trails().get(index).path());
        }
        for (final int index : file.getInts(BLASTS_KEY))
        {
            blasts.add(resort.blasts().get(index));
        }
        // A game saved before the works took time has none of these.
        start(liftWorks, file.getInts(LIFTS_KEY + DAYS), i -> Cable.of(resort, resort.lifts().get(i)));
        start(runWorks, file.getInts(RUNS_KEY + DAYS), i -> Track.of(resort.runs().get(i)));
        start(cannonWorks,
              file.getInts(CANNONS_KEY + DAYS),
              i -> resort.cannons().get(i).with(CannonMode.AUTOMATIC));
        start(trailWorks, file.getInts(TRAILS_KEY + DAYS), i -> resort.trails().get(i).path());
        start(blastWorks, file.getInts(BLASTS_KEY + DAYS), i -> resort.blasts().get(i));
    }

    /**
     * Go on with works from a saved game.
     * 
     * @param <K> The kind of thing.
     * @param schedule The works.
     * @param days The days done on each thing of the plan.
     * @param planned Gives the things of the plan, from their index.
     */
    private static <K> void start(Schedule<K> schedule, int[] days, IntFunction<K> planned)
    {
        for (int i = 0; i < days.length; i++)
        {
            schedule.set(planned.apply(i), days[i]);
        }
    }

    /**
     * Get the days of work done on each thing of the plan.
     * 
     * @param <T> The kind of thing.
     * @param planned What is planned.
     * @param days Gives the days done.
     * @return The days, 0 for what is built or not started.
     */
    private static <T> int[] count(List<T> planned, ToIntFunction<T> days)
    {
        return planned.stream().mapToInt(days).toArray();
    }

    /**
     * Find what is built.
     * 
     * @param count The count of what is planned.
     * @param built Tells what is built.
     * @return The places of what is built.
     */
    private static int[] find(int count, IntPredicate built)
    {
        return IntStream.range(0, count).filter(built).toArray();
    }

    /**
     * Build a run.
     * 
     * @param run The run.
     */
    private void build(Run run)
    {
        runs.put(run.path(), Boolean.valueOf(run.grade().isRoute()));
    }

    /**
     * Forget what is built.
     */
    private void clear()
    {
        lifts.clear();
        runs.clear();
        cannons.clear();
        trails.clear();
        blasts.clear();
        liftWorks.clear();
        runWorks.clear();
        cannonWorks.clear();
        trailWorks.clear();
        blastWorks.clear();
    }

    /**
     * Tell whether a lift is built.
     * 
     * @param resort Its resort.
     * @param lift The lift.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(Resort resort, Lift lift)
    {
        return lifts.contains(Cable.of(resort, lift));
    }

    /**
     * Tell whether a run is built.
     * 
     * @param run The run.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(Run run)
    {
        return Boolean.valueOf(run.grade().isRoute()).equals(runs.get(run.path()));
    }

    /**
     * Tell whether snow cannons are built.
     * 
     * @param line The cannons.
     * @return <code>true</code> if they are.
     */
    public boolean isBuilt(CannonLine line)
    {
        return cannons.contains(line.with(CannonMode.AUTOMATIC));
    }

    /**
     * Tell whether a cross-country ski trail is built.
     * 
     * @param trail The trail.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(NordicTrail trail)
    {
        return trails.contains(trail.path());
    }

    /**
     * Tell whether a blasting line is built.
     * 
     * @param line The line.
     * @return <code>true</code> if it is.
     */
    public boolean isBuilt(BlastLine line)
    {
        return blasts.contains(line);
    }

    /**
     * Tell whether nothing is built.
     * 
     * @return <code>true</code> if there is no lift and no run.
     */
    public boolean isEmpty()
    {
        return lifts.isEmpty() && runs.isEmpty();
    }

    /**
     * What a run is known by: its line, which is the same object as long as the run is not drawn again, and whether it
     * is a ski route.
     * 
     * @param path Its line.
     * @param route Whether it is a ski route.
     */
    private record Track(Path path, boolean route)
    {
        /**
         * Get what a run is known by.
         * 
         * @param run The run.
         * @return Its line and its kind.
         */
        private static Track of(Run run)
        {
            return new Track(run.path(), run.grade().isRoute());
        }
    }
}
