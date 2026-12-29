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
import java.util.Objects;

/**
 * The resort the player plans: lifts and runs are drawn, checked against the ground, added, changed, removed, and each
 * change can be undone until the works are over.
 */
public final class ResortEditor
{
    /** Measures the lifts. */
    private final LiftSurveyor lifts;
    /** Finds the runs. */
    private final RunSurveyor runs;
    /** Gives the names. */
    private final Names names;
    /** The resorts before each change, the last one first. */
    private final Deque<Resort> past = new ArrayDeque<>();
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
        lifts = new LiftSurveyor(survey);
        runs = new RunSurveyor(survey);
        this.names = names;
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
        return lifts.measure(points, wished, resort.lifts(), resort);
    }

    /**
     * Measure a lift of the resort with another type or another middle, without changing it.
     * 
     * @param index The index of the lift.
     * @param wished The type asked, <code>null</code> for the one that suits the lift.
     * @param middle The turn or the mid station, <code>null</code> for a straight line.
     * @return The lift, with why it cannot be planned if so.
     */
    public LiftDraft redraftLift(int index, LiftType wished, GroundPoint middle)
    {
        final List<Lift> others = new ArrayList<>(resort.lifts());
        final Lift lift = others.remove(index);
        final GroundPoint before = lift.middle() == null ? null : lift.middle().getPoint();
        if (Objects.equals(before, middle))
        {
            // It stays where it is: what it crosses is there already.
            others.clear();
        }
        final GroundPoint from = resort.stations().get(lift.from()).getPoint();
        final GroundPoint to = resort.stations().get(lift.to()).getPoint();
        return lifts.measure(middle == null ? List.of(from, to) : List.of(from, middle, to), wished, others, resort);
    }

    /**
     * Give a lift another type or another line. It keeps its name.
     * 
     * @param index The index of the lift.
     * @param draft The lift, from {@link #redraftLift(int, LiftType, GroundPoint)}.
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
        return runs.find(points, wished, resort);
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
     * Give a run a level, which may not be the one its steepness suggests.
     * 
     * @param index The index of the run.
     * @param grade The level.
     */
    public void setGrade(int index, Grade grade)
    {
        final Run run = resort.runs().get(index);
        if (run.grade() != grade)
        {
            final List<Run> changed = new ArrayList<>(resort.runs());
            changed.set(index, new Run(run.name(), grade, run.start(), run.end(), run.path(), run.profile()));
            change(new Resort(resort.name(),
                              resort.stations(),
                              resort.lifts(),
                              changed,
                              resort.services(),
                              resort.town(),
                              resort.peaks()));
        }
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
        access = new Access(next);
    }
}
