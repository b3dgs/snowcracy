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
package com.b3dgs.snowcracy.planning;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunDraft;

/**
 * What the player is doing on the map: the tool, the points already placed, the lift or the run they would give at the
 * pointer, and the selection. The pointer catches the stations and the runs near it.
 */
public final class Planning
{
    /** The points to place for a lift with a turn or a mid station. */
    private static final int BENT_POINTS = 3;

    /** The resort. */
    private final ResortEditor editor;
    /** The points placed with the tool. */
    private final List<GroundPoint> points = new ArrayList<>();
    /** The view of the area. */
    private MapView view;
    /** Finds what is under the pointer. */
    private Picker picker;
    /** How much closer than the whole map the player looks. */
    private double closeness = 1;
    /** The tool. */
    private Tool tool = Tool.SELECT;
    /** The level asked for the runs, <code>null</code> for the suggested one. */
    private Grade wished;
    /** The type asked for the lifts, <code>null</code> for the one that suits them. */
    private LiftType wishedType;
    /** Whether the lift drawn has a turn or a mid station. */
    private boolean bent;
    /** Why the last change asked for the lift selected was refused. */
    private Problem refusal = Problem.NONE;
    /** The column of the pointer, in pixels of the picture. */
    private double pointerX = Double.NaN;
    /** The line of the pointer, in pixels of the picture. */
    private double pointerY = Double.NaN;
    /** The place under the pointer, <code>null</code> if there is none. */
    private GroundPoint target;
    /** Whether the target is a station or a point of a run. */
    private boolean caught;
    /** The lift drawn, <code>null</code> if there is none. */
    private LiftDraft lift;
    /** The run drawn, <code>null</code> if there is none. */
    private RunDraft run;
    /** The snow cannons drawn. */
    private final CannonTool cannons = new CannonTool();
    /** What is selected, <code>null</code> for nothing. */
    private Selection selection;
    /** Counts what the player sees change. */
    private int revision;
    /** Counts the changes of the resort. */
    private int changes;

    /**
     * Create the planning.
     * 
     * @param editor The resort.
     * @param view The view of the area.
     */
    public Planning(ResortEditor editor, MapView view)
    {
        super();
        this.editor = editor;
        setView(view);
    }

    /**
     * Take the view of the area at another size. What is being drawn stays.
     * 
     * @param view The view.
     */
    public void setView(MapView view)
    {
        this.view = view;
        picker = new Picker(view, editor.getResort(), closeness);
        leave();
    }

    /**
     * Take how close the player looks: the pointer catches what is as near on the display.
     * 
     * @param closer How much closer than the whole map, 1 for the whole map.
     */
    public void setCloseness(double closer)
    {
        if (Double.compare(closeness, closer) != 0)
        {
            closeness = closer;
            picker.setCloseness(closer);
        }
    }

    /**
     * Take a tool. The one in use is put back.
     * 
     * @param tool The tool.
     */
    public void choose(Tool tool)
    {
        this.tool = this.tool == tool ? Tool.SELECT : tool;
        bent = false;
        refusal = Problem.NONE;
        points.clear();
        cannons.cancel();
        selection = null;
        aim();
    }

    /**
     * Move the pointer over the map.
     * 
     * @param x The column, in pixels of the picture.
     * @param y The line, in pixels of the picture.
     */
    public void move(double x, double y)
    {
        if (Double.compare(x, pointerX) != 0 || Double.compare(y, pointerY) != 0)
        {
            pointerX = x;
            pointerY = y;
            if (tool != Tool.SELECT)
            {
                aim();
            }
        }
    }

    /**
     * Take the pointer away from the map.
     */
    public void leave()
    {
        pointerX = Double.NaN;
        pointerY = Double.NaN;
        if (target != null)
        {
            target = null;
            cannons.leave();
            draft();
        }
    }

    /**
     * Use the tool at the pointer.
     */
    public void click()
    {
        if (tool == Tool.SELECT)
        {
            selection = picker.find(pointerX, pointerY);
            refusal = Problem.NONE;
            revision++;
        }
        else if (target != null)
        {
            switch (tool)
            {
                case LIFT -> clickLift();
                case MIDDLE -> clickMiddle();
                case CANNONS -> clickCannons();
                default -> clickRun();
            }
        }
    }

    /**
     * Go one step back: the last point placed, else the tool, else the selection.
     */
    public void cancel()
    {
        if (!points.isEmpty())
        {
            points.remove(points.size() - 1);
        }
        else if (cannons.cancel())
        {
            refusal = Problem.NONE;
        }
        else if (tool == Tool.SELECT)
        {
            selection = null;
        }
        else
        {
            tool = Tool.SELECT;
        }
        aim();
    }

    /**
     * Remove what is selected, if it may be.
     * 
     * @param lifts Tells whether a lift may be removed, from its index.
     * @param runs Tells whether a run may be removed, from its index.
     * @param lines Tells whether snow cannons may be removed, from their index.
     */
    public void remove(IntPredicate lifts, IntPredicate runs, IntPredicate lines)
    {
        if (selection != null)
        {
            switch (selection.kind())
            {
                case LIFT -> remove(lifts, editor::removeLift);
                case RUN -> remove(runs, editor::removeRun);
                default -> remove(lines, editor::removeCannons);
            }
        }
    }

    /**
     * Remove what is selected, if it may be.
     * 
     * @param allowed Tells whether it may be, from its index.
     * @param remover Removes it, from its index.
     */
    private void remove(IntPredicate allowed, IntConsumer remover)
    {
        if (allowed.test(selection.index()))
        {
            remover.accept(selection.index());
            unselect();
            change();
        }
    }

    /**
     * Undo the last change of the resort.
     */
    public void undo()
    {
        if (editor.isUndoable())
        {
            editor.undo();
            unselect();
            points.clear();
            cannons.cancel();
            change();
        }
    }

    /**
     * Give a level to the run selected, or to the ones drawn from now on.
     * 
     * @param grade The level, <code>null</code> for the one the ground suggests.
     */
    public void setGrade(Grade grade)
    {
        if (tool == Tool.RUN)
        {
            wished = grade;
            draft();
        }
        else if (getSelectedRun() != null)
        {
            editor.setGrade(selection.index(), grade == null ? getSelectedRun().profile().getSuggestedGrade() : grade);
            change();
        }
    }

    /**
     * Give a type to the lift selected, or to the ones drawn from now on.
     * 
     * @param type The type, <code>null</code> for the one that suits the lift.
     * @param allowed Tells whether a lift may be changed, from its index.
     */
    public void setLiftType(LiftType type, IntPredicate allowed)
    {
        final Lift selected = getSelectedLift();
        if (tool == Tool.LIFT)
        {
            wishedType = type;
            if (type != null && !type.getFamily().hasMiddle())
            {
                straighten();
            }
            draft();
        }
        else if (selected != null && allowed.test(selection.index()))
        {
            tool = Tool.SELECT;
            replace(type, selected.middle() == null ? null : selected.middle().getPoint());
        }
    }

    /**
     * Give a turn or a mid station to the lift selected, or to the one drawn, or take it away.
     * 
     * @param allowed Tells whether a lift may be changed, from its index.
     */
    public void toggleMiddle(IntPredicate allowed)
    {
        if (tool == Tool.LIFT)
        {
            if (bent)
            {
                straighten();
            }
            else
            {
                bent = wishedType == null || wishedType.getFamily().hasMiddle();
            }
            draft();
        }
        else if (getSelectedLift() != null && allowed.test(selection.index()))
        {
            toggleMiddle(getSelectedLift());
        }
    }

    /**
     * Give a model to the snow cannons selected, or to the ones drawn from now on.
     * 
     * @param type The model.
     * @param allowed Tells whether cannons may be replaced, from their index.
     */
    public void setCannonType(CannonType type, IntPredicate allowed)
    {
        if (tool == Tool.CANNONS)
        {
            cannons.setType(type);
            aim();
        }
        else if (getSelectedCannons() != null && allowed.test(selection.index()))
        {
            final CannonDraft next = editor.redraftCannons(selection.index(), type);
            refusal = next.problem();
            if (refusal == Problem.NONE)
            {
                editor.setCannons(selection.index(), next);
            }
            change();
        }
    }

    /**
     * Choose how much snow the cannons selected make, or the ones drawn from now on. It can be done at any time.
     * 
     * @param mode The mode.
     */
    public void setCannonMode(CannonMode mode)
    {
        if (tool == Tool.CANNONS)
        {
            cannons.setMode(mode);
            draft();
        }
        else if (getSelectedCannons() != null)
        {
            editor.setCannons(selection.index(), mode);
            change();
        }
    }

    /**
     * Get the resort.
     * 
     * @return The editor of the resort.
     */
    public ResortEditor getEditor()
    {
        return editor;
    }

    /**
     * Get the view of the area.
     * 
     * @return The view.
     */
    public MapView getView()
    {
        return view;
    }

    /**
     * Get the tool.
     * 
     * @return The tool.
     */
    public Tool getTool()
    {
        return tool;
    }

    /**
     * Get the points placed with the tool.
     * 
     * @return The points.
     */
    public List<GroundPoint> getPoints()
    {
        return cannons.getFirst() == null ? List.copyOf(points) : List.of(cannons.getFirst().getPoint());
    }

    /**
     * Get the place under the pointer, where the tool would act.
     * 
     * @return The place, <code>null</code> if there is none.
     */
    public GroundPoint getTarget()
    {
        return target;
    }

    /**
     * Tell whether the pointer caught a station or a run.
     * 
     * @return <code>true</code> if it did.
     */
    public boolean isCaught()
    {
        return caught;
    }

    /**
     * Get the lift drawn up to the pointer.
     * 
     * @return The lift, <code>null</code> if there is none.
     */
    public LiftDraft getLift()
    {
        return lift;
    }

    /**
     * Get the run drawn up to the pointer.
     * 
     * @return The run, <code>null</code> if there is none.
     */
    public RunDraft getRun()
    {
        return run;
    }

    /**
     * Get the snow cannons drawn up to the pointer.
     * 
     * @return The cannons, <code>null</code> if there are none.
     */
    public CannonDraft getCannons()
    {
        return cannons.getDraft();
    }

    /**
     * Get the model asked for the snow cannons drawn.
     * 
     * @return The model.
     */
    public CannonType getWishedCannon()
    {
        return cannons.getType();
    }

    /**
     * Get how much snow the cannons drawn will make.
     * 
     * @return The mode.
     */
    public CannonMode getWishedMode()
    {
        return cannons.getMode();
    }

    /**
     * Get the level asked for the runs drawn.
     * 
     * @return The level, <code>null</code> for the one the ground suggests.
     */
    public Grade getWished()
    {
        return wished;
    }

    /**
     * Get the type asked for the lifts drawn.
     * 
     * @return The type, <code>null</code> for the one that suits them.
     */
    public LiftType getWishedType()
    {
        return wishedType;
    }

    /**
     * Tell whether the lift drawn has a turn or a mid station.
     * 
     * @return <code>true</code> if it has.
     */
    public boolean isBent()
    {
        return bent;
    }

    /**
     * Get why the last change asked for the lift selected was refused.
     * 
     * @return The problem, {@link Problem#NONE} if it was not.
     */
    public Problem getRefusal()
    {
        return refusal;
    }

    /**
     * Get the lift selected.
     * 
     * @return The lift, <code>null</code> if there is none.
     */
    public Lift getSelectedLift()
    {
        return selection != null && selection.lift() ? editor.getResort().lifts().get(selection.index()) : null;
    }

    /**
     * Get the snow cannons selected.
     * 
     * @return The cannons, <code>null</code> if there are none.
     */
    public CannonLine getSelectedCannons()
    {
        final boolean chosen = selection != null && selection.kind() == Selection.Kind.CANNONS;
        return chosen ? editor.getResort().cannons().get(selection.index()) : null;
    }

    /**
     * Get what is selected.
     * 
     * @return The selection, <code>null</code> for nothing.
     */
    public Selection getSelection()
    {
        return selection;
    }

    /**
     * Get the run selected.
     * 
     * @return The run, <code>null</code> if none is.
     */
    public Run getSelectedRun()
    {
        final boolean chosen = selection != null && selection.kind() == Selection.Kind.RUN;
        return chosen ? editor.getResort().runs().get(selection.index()) : null;
    }

    /**
     * Get the count of what the player saw change, to draw again only then.
     * 
     * @return The count.
     */
    public int getRevision()
    {
        return revision;
    }

    /**
     * Get the count of the changes of the resort.
     * 
     * @return The count.
     */
    public int getChanges()
    {
        return changes;
    }

    /**
     * Place an end of a lift.
     */
    private void clickLift()
    {
        if (lift == null)
        {
            points.add(target);
            draft();
        }
        else if (lift.problem() == Problem.NONE)
        {
            editor.add(lift);
            points.clear();
            bent = false;
            change();
        }
    }

    /**
     * Place the turn or the mid station of the lift selected.
     */
    private void clickMiddle()
    {
        if (lift.problem() == Problem.NONE)
        {
            editor.setLift(selection.index(), lift);
            tool = Tool.SELECT;
            change();
        }
    }

    /**
     * Give a turn or a mid station to the lift selected, with the next click, or take it away.
     * 
     * @param selected The lift.
     */
    private void toggleMiddle(Lift selected)
    {
        refusal = Problem.NONE;
        if (selected.middle() != null)
        {
            replace(selected.type(), null);
        }
        else if (tool == Tool.MIDDLE)
        {
            tool = Tool.SELECT;
            aim();
        }
        else if (selected.type().getFamily().hasMiddle())
        {
            tool = Tool.MIDDLE;
            aim();
        }
    }

    /**
     * Change the lift selected, unless it cannot be so.
     * 
     * @param type The type, <code>null</code> for the one that suits the lift.
     * @param middle The turn or the mid station, <code>null</code> for a straight line.
     */
    private void replace(LiftType type, GroundPoint middle)
    {
        final LiftDraft next = editor.redraftLift(selection.index(), type, middle);
        final Lift before = getSelectedLift();
        refusal = next.problem();
        if (refusal == Problem.NONE && (next.type() != before.type() || (middle == null) != (before.middle() == null)))
        {
            editor.setLift(selection.index(), next);
            change();
        }
        else
        {
            aim();
        }
    }

    /**
     * Get the number of points to place for a lift.
     * 
     * @return The number.
     */
    private int getLiftPoints()
    {
        return bent ? BENT_POINTS : BENT_POINTS - 1;
    }

    /**
     * Take the turn or the mid station away from the lift drawn.
     */
    private void straighten()
    {
        bent = false;
        if (points.size() > 1)
        {
            points.remove(1);
        }
    }

    /**
     * Forget what is selected.
     */
    private void unselect()
    {
        selection = null;
        refusal = Problem.NONE;
        if (tool == Tool.MIDDLE)
        {
            tool = Tool.SELECT;
        }
    }

    /**
     * Place a point of a run: it starts and ends at a station or on another run, and bends elsewhere.
     */
    private void clickRun()
    {
        if (points.isEmpty())
        {
            if (caught)
            {
                points.add(target);
                draft();
            }
        }
        else if (run.problem() == Problem.NONE)
        {
            if (caught)
            {
                editor.add(run);
                points.clear();
                change();
            }
            else
            {
                points.add(target);
                draft();
            }
        }
    }

    /**
     * Take a change of the resort.
     */
    private void change()
    {
        changes++;
        picker = new Picker(view, editor.getResort(), closeness);
        aim();
    }

    /**
     * Place an end of the snow cannons, if the pointer is on a run.
     */
    private void clickCannons()
    {
        if (cannons.click(editor))
        {
            change();
        }
        else
        {
            aim();
        }
    }

    /**
     * Find what is under the pointer.
     */
    private void aim()
    {
        target = null;
        caught = false;
        cannons.leave();
        if (tool == Tool.CANNONS && !Double.isNaN(pointerX))
        {
            cannons.aim(picker, pointerX, pointerY);
            caught = cannons.getTarget() != null;
            target = caught ? cannons.getTarget().getPoint() : view.getGround(pointerX, pointerY);
        }
        else if (tool != Tool.SELECT && !Double.isNaN(pointerX))
        {
            target = picker.findStation(pointerX, pointerY);
            if (target == null && tool == Tool.RUN)
            {
                target = picker.findRunPoint(pointerX, pointerY);
            }
            caught = target != null;
            if (!caught)
            {
                target = view.getGround(pointerX, pointerY);
            }
        }
        draft();
    }

    /**
     * Draw the lift or the run up to the pointer.
     */
    private void draft()
    {
        lift = null;
        run = null;
        cannons.draft(editor);
        if (target != null)
        {
            final List<GroundPoint> line = new ArrayList<>(points);
            line.add(target);
            switch (tool)
            {
                case LIFT -> lift = line.size() == getLiftPoints() ? editor.draftLift(line, wishedType) : null;
                case MIDDLE -> bend(getSelectedLift());
                case RUN -> run = points.isEmpty() ? null : editor.draftRun(line, wished);
                default ->
                {
                    // A click selects: nothing is drawn.
                }
            }
        }
        revision++;
    }

    /**
     * Draw the selected lift through the pointer.
     * 
     * @param selected The lift, <code>null</code> for none.
     */
    private void bend(Lift selected)
    {
        if (selected != null)
        {
            lift = editor.redraftLift(selection.index(), selected.type(), target);
        }
    }
}
