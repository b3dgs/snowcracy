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
package com.b3dgs.snowcracy.resort;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * The resort the player plans: lifts and runs are drawn, checked against the ground, added, changed, removed, and each
 * change can be undone until the works are over.
 */
public final class ResortEditor
{
    /** The name in a saved game of: changed. */
    private static final String CHANGED_KEY = "changed";

    /** Find the lifts, the runs, the trails and the blasting lines. */
    private final Surveyors surveyors;
    /** Gives the names. */
    private final Names names;
    /** The resorts before each change, the last one first. */
    private final Deque<Resort> past = new ArrayDeque<>();
    /** Tells what can be paid. */
    private BiPredicate<Resort, Resort> purse = (plan, next) -> true;
    /** Finds the station near the car park on the heights, negative if there is none. */
    private ToIntFunction<Resort> entrance = plan -> -1;
    /** The resort. */
    private Resort resort;
    /** Whether the player changed something since the start. */
    private boolean changed;
    /** Its links with the town. */
    private Access access;

    /**
     * Create the editor.
     * 
     * @param survey The ground.
     * @param names Gives the names.
     * @param resort The resort at the start.
     */
    ResortEditor(Survey survey, Names names, Resort resort)
    {
        super();
        surveyors = new Surveyors(survey);
        this.names = names;
        show(resort);
    }

    /**
     * Set what pays for the changes. Without it, everything can be planned.
     * 
     * @param payer Tells whether a change of the plan can be paid, from the plan before and after it.
     */
    public void setPurse(BiPredicate<Resort, Resort> payer)
    {
        purse = payer;
    }

    /**
     * Set where skiers can start other than from the town.
     * 
     * @param finder Finds the station near the car park on the heights, negative if there is none.
     */
    public void setEntrance(ToIntFunction<Resort> finder)
    {
        entrance = finder;
        show(resort);
    }

    /**
     * Get the resort.
     * 
     * @return The resort, as it is after the last change.
     */
    public Resort getResort()
    {
        return resort;
    }

    /**
     * Get the links of the resort with its town.
     * 
     * @return The links.
     */
    public Access getAccess()
    {
        return access;
    }

    /**
     * Measure a lift, without planning it. It goes up, whichever end is given first.
     * 
     * @param points One end, the turn or the mid station if there is one, and the other end.
     * @param wished The type asked, <code>null</code> for the one that suits the lift.
     * @return The lift, with why it cannot be planned if so.
     */
    public LiftDraft draftLift(List<GroundPoint> points, LiftType wished)
    {
        final LiftDraft draft = surveyors.lifts().measure(points, wished, resort.lifts(), resort);
        final boolean paid = draft.problem() != Problem.NONE
                             || isAffordable(builder -> builder.addLift(resort.name(), draft));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Measure a lift of the resort with another type, without changing it. What it crosses is there already.
     * 
     * @param index The index of the lift.
     * @param wished The type asked, <code>null</code> for the one that suits the lift.
     * @return The lift, with why it cannot be planned if so.
     */
    public LiftDraft redraftLift(int index, LiftType wished)
    {
        final LiftDraft draft = surveyors.lifts()
                                         .measure(resort.getLine(resort.lifts().get(index)), wished, List.of(), resort);
        final boolean paid = draft.problem() != Problem.NONE
                             || isAffordable(builder -> builder.setLift(index, draft));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Give a lift another type. It keeps its name.
     * 
     * @param index The index of the lift.
     * @param draft The lift, from {@link #redraftLift(int, LiftType)}.
     * @throws IllegalArgumentException If it has a problem.
     */
    public void setLift(int index, LiftDraft draft)
    {
        check(draft.problem());
        final ResortBuilder builder = new ResortBuilder(resort);
        builder.setLift(index, draft);
        change(builder.build());
    }

    /**
     * Find a run, without planning it.
     * 
     * @param points Its top, the points it goes through and its bottom, two points at least.
     * @param wished The level asked, <code>null</code> for the one the ground suggests.
     * @return The run.
     */
    public RunDraft draftRun(List<GroundPoint> points, Grade wished)
    {
        final RunDraft draft = surveyors.runs().find(points, wished, resort);
        final boolean paid = draft.problem() != Problem.NONE
                             || isAffordable(builder -> builder.addRun(resort.name(), draft));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Plan a lift.
     * 
     * @param draft The lift.
     * @throws IllegalArgumentException If it has a problem.
     */
    public void add(LiftDraft draft)
    {
        check(draft.problem());
        final ResortBuilder builder = new ResortBuilder(resort);
        builder.addLift(names.drawLift(), draft);
        change(builder.build());
    }

    /**
     * Plan a run.
     * 
     * @param draft The run.
     * @throws IllegalArgumentException If it has a problem.
     */
    public void add(RunDraft draft)
    {
        check(draft.problem());
        final ResortBuilder builder = new ResortBuilder(resort);
        builder.addRun(names.drawRun(), draft);
        change(builder.build());
    }

    /**
     * Remove a lift. The runs that go to its stations stay where they are.
     * 
     * @param index The index of the lift.
     */
    public void removeLift(int index)
    {
        final ResortBuilder builder = new ResortBuilder(resort);
        builder.removeLift(index);
        change(builder.build());
    }

    /**
     * Remove a run. The runs that leave it or meet it stay where they are.
     * 
     * @param index The index of the run.
     */
    public void removeRun(int index)
    {
        final ResortBuilder builder = new ResortBuilder(resort);
        builder.removeRun(index);
        change(builder.build());
    }

    /**
     * Give a run a level, which may not be the one its steepness suggests. A run made a ski route loses its snow
     * cannons.
     * 
     * @param index The index of the run.
     * @param grade The level.
     */
    public void setGrade(int index, Grade grade)
    {
        if (resort.runs().get(index).grade() != grade)
        {
            change(resort.with(index, grade));
        }
    }

    /**
     * Draw snow cannons between two points of a run.
     * 
     * @param path The line of the run.
     * @param first The index of a point.
     * @param second The index of the other point, the same one for a single cannon.
     * @param type Their model.
     * @param mode How much snow they make.
     * @return The cannons, and why they cannot be planned.
     */
    public CannonDraft draftCannons(Path path, int first, int second, CannonType type, CannonMode mode)
    {
        final CannonLine line = CannonLine.create(type, mode, path, first, second);
        final CannonDraft draft = CannonDraft.of(line, resort.cannons());
        return resort.getRun(line).grade().isRoute() ? draft.refuseRoute() : pay(draft, resort.cannons());
    }

    /**
     * Draw planned cannons again in another model.
     * 
     * @param index The index of the cannons.
     * @param type The model.
     * @return The cannons, and why they cannot be planned.
     */
    public CannonDraft redraftCannons(int index, CannonType type)
    {
        final List<CannonLine> others = new ArrayList<>(resort.cannons());
        final CannonLine line = others.remove(index);
        return pay(CannonDraft.of(CannonLine.create(type, line.mode(), line.path(), line.from(), line.to()), others),
                   others);
    }

    /**
     * Plan snow cannons.
     * 
     * @param draft The cannons.
     * @throws IllegalArgumentException If they have a problem.
     */
    public void add(CannonDraft draft)
    {
        check(draft.problem());
        final List<CannonLine> cannons = new ArrayList<>(resort.cannons());
        cannons.add(draft.line());
        change(resort.with(cannons));
    }

    /**
     * Replace snow cannons.
     * 
     * @param index The index of the cannons.
     * @param draft The new ones.
     * @throws IllegalArgumentException If they have a problem.
     */
    public void setCannons(int index, CannonDraft draft)
    {
        check(draft.problem());
        setCannons(index, draft.line());
    }

    /**
     * Change how much snow cannons make.
     * 
     * @param index The index of the cannons.
     * @param mode The mode.
     */
    public void setCannons(int index, CannonMode mode)
    {
        setCannons(index, resort.cannons().get(index).with(mode));
    }

    /**
     * Replace snow cannons, unless nothing changes.
     * 
     * @param index The index of the cannons.
     * @param line The new ones.
     */
    private void setCannons(int index, CannonLine line)
    {
        if (!line.equals(resort.cannons().get(index)))
        {
            final List<CannonLine> cannons = new ArrayList<>(resort.cannons());
            cannons.set(index, line);
            change(resort.with(cannons));
        }
    }

    /**
     * Remove snow cannons.
     * 
     * @param index The index of the cannons.
     */
    public void removeCannons(int index)
    {
        final List<CannonLine> cannons = new ArrayList<>(resort.cannons());
        cannons.remove(index);
        change(resort.with(cannons));
    }

    /**
     * Find a cross-country ski trail, without planning it.
     * 
     * @param points Where it starts, then the points it goes through, one at least.
     * @param closed Whether it then comes back where it starts, as it must to be planned.
     * @return The trail.
     */
    public NordicDraft draftTrail(List<GroundPoint> points, boolean closed)
    {
        final NordicDraft draft = surveyors.trails().find(points, closed, resort);
        final boolean paid = draft.problem() != Problem.NONE || draft.path() == null
                             || purse.test(resort, resort.with(draft.create(resort.name())));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Plan a cross-country ski trail.
     * 
     * @param draft The trail.
     * @throws IllegalArgumentException If it has a problem or is not a loop.
     */
    public void add(NordicDraft draft)
    {
        if (!draft.closed() || draft.problem() != Problem.NONE)
        {
            throw new IllegalArgumentException("The trail is not a loop that can be built: " + draft.problem());
        }
        change(resort.with(draft.create(names.drawRun())));
    }

    /**
     * Remove a cross-country ski trail.
     * 
     * @param index The index of the trail.
     */
    public void removeTrail(int index)
    {
        change(resort.withoutTrail(index));
    }

    /**
     * Draw a blasting line, without planning it.
     * 
     * @param points The places where the cable turns or ends, two at least.
     * @return The line, and why it cannot be planned.
     */
    public BlastDraft draftBlast(List<GroundPoint> points)
    {
        final BlastDraft draft = surveyors.blasts().measure(points, resort);
        final boolean paid = draft.problem() != Problem.NONE || purse.test(resort, resort.with(draft.line()));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Plan a blasting line.
     * 
     * @param draft The line.
     * @throws IllegalArgumentException If it cannot be planned.
     */
    public void add(BlastDraft draft)
    {
        check(draft.problem());
        change(resort.with(draft.line()));
    }

    /**
     * Remove a blasting line.
     * 
     * @param index The index of the line.
     */
    public void removeBlast(int index)
    {
        change(resort.withoutBlast(index));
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
     * Tell whether the resort is not the one of the start any more.
     * 
     * @return <code>true</code> if the player would lose something.
     */
    public boolean isChanged()
    {
        return changed || !past.isEmpty();
    }

    /**
     * Write the resort for a saved game.
     * 
     * @param file Where to write.
     */
    public void write(StateWriter file)
    {
        file.put(CHANGED_KEY, isChanged());
        ResortFile.write(resort, file);
    }

    /**
     * Read the resort again from a saved game.
     * 
     * @param file What was written.
     * @throws IllegalArgumentException If it does not fit.
     */
    public void read(StateReader file)
    {
        final Resort read = ResortFile.read(resort, file);
        if (!surveyors.lifts().isGround(read.stations()) || !isTown(read.stations().get(0)))
        {
            throw new IllegalArgumentException("The saved resort is on another ground");
        }
        changed = file.getBoolean(CHANGED_KEY, true);
        past.clear();
        names.take(read);
        show(read);
    }

    /**
     * Check if a station is the one of the town.
     * 
     * @param station The station.
     * @return <code>true</code> if it is.
     */
    private boolean isTown(Station station)
    {
        return station.getPoint().isSame(resort.stations().get(0).getPoint());
    }

    /**
     * Keep the changes for good: the works are over, and nothing before them can be undone.
     */
    public void settle()
    {
        changed = isChanged();
        past.clear();
    }

    /**
     * Undo the last change, if any.
     */
    public void undo()
    {
        if (!past.isEmpty())
        {
            show(past.pop());
        }
    }

    /**
     * Refuse snow cannons that cannot be paid.
     * 
     * @param draft The cannons.
     * @param others The other ones of the plan.
     * @return The cannons, and why they cannot be planned.
     */
    private CannonDraft pay(CannonDraft draft, List<CannonLine> others)
    {
        final List<CannonLine> cannons = new ArrayList<>(others);
        cannons.add(draft.line());
        final boolean paid = draft.problem() != Problem.NONE || purse.test(resort, resort.with(cannons));
        return paid ? draft : draft.refuseMoney();
    }

    /**
     * Tell whether a change of the lifts or of the runs can be paid.
     * 
     * @param change Makes the change.
     * @return <code>true</code> if it can.
     */
    private boolean isAffordable(Consumer<ResortBuilder> change)
    {
        final ResortBuilder builder = new ResortBuilder(resort);
        change.accept(builder);
        return purse.test(resort, builder.build());
    }

    /**
     * Refuse what has a problem.
     * 
     * @param problem The problem.
     * @throws IllegalArgumentException If there is one.
     */
    private static void check(Problem problem)
    {
        if (problem != Problem.NONE)
        {
            throw new IllegalArgumentException(problem.name());
        }
    }

    /**
     * Take a change.
     * 
     * @param next The resort after it.
     */
    private void change(Resort next)
    {
        past.push(resort);
        show(next);
    }

    /**
     * Take a resort.
     * 
     * @param next The resort.
     */
    private void show(Resort next)
    {
        resort = next;
        access = new Access(next, lift -> true, run -> true, false, entrance.applyAsInt(next));
    }
}
