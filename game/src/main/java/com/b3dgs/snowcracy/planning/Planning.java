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
import com.b3dgs.snowcracy.resort.BlastDraft;
import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.NordicDraft;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunDraft;

/**
 * What the player is doing on the map: the tool, the points already placed, the lift or the run they would give at the
 * pointer, and the selection. The pointer catches the stations and the runs near it.
 */
public final class Planning // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
{
    /** The resort. */
    private final ResortEditor editor;
    /** The points placed of the run drawn. */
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
    /** Why the last change asked for the lift selected was refused. */
    private Problem refusal = Problem.NONE;
    /** The column of the pointer, in pixels of the picture. */
    private double pointerX = Double.NaN;
    /** The line of the pointer, in pixels of the picture. */
    private double pointerY = Double.NaN;
    /** The place under the pointer, <code>null</code> if there is none. */
    private GroundPoint target;
    /** The end of a lift the pointer catches too, <code>null</code> for none. */
    private GroundPoint hint;
    /** Whether the target is a station or a point of a run. */
    private boolean caught;
    /** The lift drawn. */
    private final LiftTool lifts = new LiftTool();
    /** The run drawn, <code>null</code> if there is none. */
    private RunDraft run;
    /** The snow cannons drawn. */
    private final CannonTool cannons = new CannonTool();
    /** The cross-country ski trail drawn. */
    private final NordicTool trail = new NordicTool();
    /** The blasting line drawn. */
    private final BlastTool blasts = new BlastTool();
    /** Places the snowpark. */
    private final ParkTool parks = new ParkTool();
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
     * Make the pointer catch the end of a lift that is proposed to the player.
     * 
     * @param proposed The place, <code>null</code> for none.
     */
    public void setHint(GroundPoint proposed)
    {
        hint = proposed;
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
        // The blasting lines are drawn from the row of the lifts.
        final boolean again = this.tool == tool && tool != Tool.BLAST || this.tool == Tool.BLAST && tool == Tool.LIFT;
        this.tool = again ? Tool.SELECT : tool;
        refusal = Problem.NONE;
        points.clear();
        lifts.clear();
        cannons.cancel();
        trail.clear();
        blasts.clear();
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
            if (tool == Tool.SELECT)
            {
                parks.look(picker, x, y);
            }
            else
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
        parks.leave();
        if (target != null)
        {
            target = null;
            cannons.leave();
            trail.leave();
            blasts.leave();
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
                case LIFT -> plan(lifts.click(editor, target));
                case CANNONS -> plan(cannons.click(editor));
                case NORDIC -> plan(trail.click(editor, target));
                case BLAST -> plan(blasts.click(editor));
                case SNOWPARK ->
                {
                    tool = parks.click() ? Tool.SELECT : tool;
                    aim();
                }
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
        else if (lifts.cancel() || cannons.cancel() || trail.cancel() || blasts.cancel())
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
     * @param loops Tells whether a cross-country ski trail may be removed, from its index.
     * @param cables Tells whether a blasting line may be removed, from its index.
     */
    public void remove(IntPredicate lifts,
                       IntPredicate runs,
                       IntPredicate lines,
                       IntPredicate loops,
                       IntPredicate cables)
    {
        if (selection != null)
        {
            switch (selection.kind())
            {
                case LIFT -> remove(lifts, editor::removeLift);
                case RUN -> remove(runs, editor::removeRun);
                case TRAIL -> remove(loops, editor::removeTrail);
                case BLAST -> remove(cables, editor::removeBlast);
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
            selection = null;
            refusal = Problem.NONE;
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
            refusal = Problem.NONE;
            points.clear();
            lifts.clear();
            cannons.cancel();
            trail.clear();
            blasts.clear();
            change();
        }
    }

    /**
     * Give a level to the run selected, or to the ones drawn from now on.
     * 
     * @param grade The level, <code>null</code> for the one the ground suggests.
     * @param allowed Tells whether a run may be made a ski route or the opposite, from its index: it is a new work.
     */
    public void setGrade(Grade grade, IntPredicate allowed)
    {
        if (tool == Tool.RUN)
        {
            wished = grade;
            draft();
        }
        else if (getSelectedRun() != null)
        {
            final Run selected = getSelectedRun();
            final Grade next = grade == null ? selected.profile().getSuggestedGrade() : grade;
            if (next.isRoute() == selected.grade().isRoute() || allowed.test(selection.index()))
            {
                editor.setGrade(selection.index(), next);
                change();
            }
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
        if (tool == Tool.LIFT || tool == Tool.BLAST)
        {
            blasts.clear();
            tool = Tool.LIFT;
            lifts.setType(type);
            aim();
        }
        else if (selected != null && allowed.test(selection.index()))
        {
            replace(selected, type);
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
     * Get what places the snowpark.
     * 
     * @return The tool.
     */
    public ParkTool getParkTool()
    {
        return parks;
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
        final List<GroundPoint> placed;
        if (cannons.getFirst() != null)
        {
            placed = List.of(cannons.getFirst().getPoint());
        }
        else
        {
            placed = switch (tool)
            {
                case LIFT -> lifts.getPoints();
                case NORDIC -> trail.getPoints();
                case BLAST -> blasts.getPoints();
                default -> List.copyOf(points);
            };
        }
        return placed;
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
        return tool == Tool.LIFT ? lifts.getDraft() : null;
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
        return lifts.getType();
    }

    /**
     * Tell whether what is drawn cannot go on from its last point to the pointer. What is placed stays as it is.
     * 
     * @return <code>true</code> if it cannot.
     */
    public boolean isStopped()
    {
        // A run without enough money has its whole line.
        final boolean ended = run != null && run.problem() != Problem.NONE && run.problem() != Problem.MONEY;
        return switch (tool)
        {
            case LIFT -> lifts.isStopped();
            case NORDIC -> trail.isStopped() && target != null;
            case BLAST -> blasts.isStopped();
            default -> ended && target != null;
        };
    }

    /**
     * Get what the next click does for the lift drawn.
     * 
     * @return The step.
     */
    public LiftStep getLiftStep()
    {
        return lifts.getStep();
    }

    /**
     * Get the point where a click plans what is drawn: the last one of a lift, the first one of a trail.
     * 
     * @return The point, <code>null</code> before there are two.
     */
    public GroundPoint getEnd()
    {
        return switch (tool)
        {
            case NORDIC -> trail.getEnd();
            case BLAST -> blasts.getEnd();
            default -> lifts.getEnd();
        };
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
     * Get the cross-country ski trail drawn.
     * 
     * @return The trail, up to the pointer, <code>null</code> if there is none.
     */
    public NordicDraft getTrail()
    {
        return trail.getDraft();
    }

    /**
     * Get the blasting line drawn.
     * 
     * @return The line, <code>null</code> if there is none.
     */
    public BlastDraft getBlast()
    {
        return blasts.getDraft();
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
     * Take in a click of a tool.
     * 
     * @param done Whether what was drawn is planned.
     */
    private void plan(boolean done)
    {
        if (done)
        {
            change();
        }
        else
        {
            aim();
        }
    }

    /**
     * Change the type of the lift selected, unless it cannot be so.
     * 
     * @param selected The lift.
     * @param type The type, <code>null</code> for the one that suits the lift.
     */
    private void replace(Lift selected, LiftType type)
    {
        final LiftDraft next = editor.redraftLift(selection.index(), type);
        refusal = next.problem();
        if (refusal == Problem.NONE && next.type() != selected.type())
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
        cannons.leave();
        trail.leave();
        blasts.leave();
        parks.leave();
        if (!Double.isNaN(pointerX))
        {
            switch (tool)
            {
                case LIFT, RUN -> aim(findPlace());
                case CANNONS -> aim(cannons.aim(picker, pointerX, pointerY));
                case NORDIC -> aim(trail.aim(picker, pointerX, pointerY));
                case BLAST -> aim(blasts.aim(picker, pointerX, pointerY));
                case SNOWPARK -> aim(parks.aim(picker, editor.getResort(), pointerX, pointerY));
                default -> parks.look(picker, pointerX, pointerY);
            }
        }
        draft();
    }

    /**
     * Point at a place.
     * 
     * @param place What the pointer catches, <code>null</code> for the ground under it.
     */
    private void aim(GroundPoint place)
    {
        caught = place != null;
        target = caught ? place : view.getGround(pointerX, pointerY);
    }

    /**
     * Find the place the pointer catches: the last point of the lift drawn, else a station, else the end
     * proposed for a lift, or a run to start from.
     * 
     * @return The place, <code>null</code> if there is none.
     */
    private GroundPoint findPlace()
    {
        final GroundPoint end = lifts.getEnd();
        GroundPoint place = end;
        if (end == null || !picker.isNear(end, pointerX, pointerY))
        {
            place = picker.findStation(pointerX, pointerY);
            if (place == null && tool == Tool.RUN)
            {
                place = picker.findRunPoint(pointerX, pointerY);
            }
            else if (place == null && hint != null && picker.isNear(hint, pointerX, pointerY))
            {
                place = hint;
            }
        }
        return place;
    }

    /**
     * Draw the lift or the run up to the pointer.
     */
    private void draft()
    {
        run = null;
        lifts.draft(editor, target);
        cannons.draft(editor);
        if (tool == Tool.NORDIC)
        {
            trail.draft(editor, target);
        }
        else
        {
            trail.forget();
        }
        if (tool == Tool.BLAST)
        {
            blasts.draft(editor, target);
        }
        if (tool == Tool.RUN)
        {
            final List<GroundPoint> line = new ArrayList<>(points);
            if (target != null)
            {
                line.add(target);
            }
            run = line.size() > 1 ? editor.draftRun(line, wished) : null;
        }
        revision++;
    }
}
