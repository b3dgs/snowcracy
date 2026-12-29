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
import java.util.function.IntPredicate;

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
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
        points.clear();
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
            revision++;
        }
        else if (target != null)
        {
            if (tool == Tool.LIFT)
            {
                clickLift();
            }
            else
            {
                clickRun();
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
     */
    public void remove(IntPredicate lifts, IntPredicate runs)
    {
        if (selection != null && (selection.lift() ? lifts : runs).test(selection.index()))
        {
            if (selection.lift())
            {
                editor.removeLift(selection.index());
            }
            else
            {
                editor.removeRun(selection.index());
            }
            selection = null;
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
            selection = null;
            points.clear();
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
        return List.copyOf(points);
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
     * Get the level asked for the runs drawn.
     * 
     * @return The level, <code>null</code> for the one the ground suggests.
     */
    public Grade getWished()
    {
        return wished;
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
        return selection == null || selection.lift() ? null : editor.getResort().runs().get(selection.index());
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
        if (points.isEmpty())
        {
            points.add(target);
            draft();
        }
        else if (lift.problem() == Problem.NONE)
        {
            editor.add(lift);
            points.clear();
            change();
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
     * Find what is under the pointer.
     */
    private void aim()
    {
        target = null;
        caught = false;
        if (tool != Tool.SELECT && !Double.isNaN(pointerX))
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
        if (!points.isEmpty() && target != null)
        {
            if (tool == Tool.LIFT)
            {
                lift = editor.draftLift(points.get(0), target);
            }
            else
            {
                final List<GroundPoint> line = new ArrayList<>(points);
                line.add(target);
                run = editor.draftRun(line, wished);
            }
        }
        revision++;
    }
}
