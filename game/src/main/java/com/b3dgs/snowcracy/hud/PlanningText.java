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
package com.b3dgs.snowcracy.hud;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunDraft;
import com.b3dgs.snowcracy.resort.RunProfile;
import com.b3dgs.snowcracy.season.Season;

/**
 * Tells in words what the player is doing on the map: what the next click does, the measures of what is drawn or
 * selected, and what is wrong with it.
 */
final class PlanningText
{
    /** The texts. */
    private final StringTable strings;
    /** The texts of the days. */
    private final SeasonText days;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    PlanningText(StringTable strings)
    {
        super();
        this.strings = strings;
        days = new SeasonText(strings);
    }

    /**
     * Get the lines of the panel.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @return The lines, one at least.
     */
    List<String> getLines(Planning planning, Season season)
    {
        final List<String> lines = new ArrayList<>();
        if (planning.getTool() == Tool.LIFT)
        {
            addLift(lines, planning);
        }
        else if (planning.getTool() == Tool.RUN)
        {
            addRun(lines, planning);
        }
        else if (planning.getSelection() != null)
        {
            addSelection(lines, planning);
            lines.addAll(days.getStatus(season, planning.getSelection()));
        }
        else
        {
            lines.addAll(days.getNotice(season, planning.getEditor().getResort()));
            addResort(lines, planning);
        }
        return lines;
    }

    /**
     * Tell about the lift being placed.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addLift(List<String> lines, Planning planning)
    {
        final LiftDraft lift = planning.getLift();
        lines.add(strings.get(planning.getPoints().isEmpty() ? "hint.lift_first" : "hint.lift_second"));
        if (lift != null)
        {
            lines.add(getLift(lift.type(), lift.length(), lift.rise()));
            addProblem(lines, lift.problem());
        }
    }

    /**
     * Tell about the run being placed.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addRun(List<String> lines, Planning planning)
    {
        final RunDraft run = planning.getRun();
        lines.add(strings.get(planning.getPoints().isEmpty() ? "hint.run_first" : "hint.run_next"));
        if (run != null)
        {
            addProblem(lines, run.problem());
            if (run.problem() == Problem.NONE)
            {
                addProfile(lines, run.profile(), run.grade());
            }
        }
    }

    /**
     * Tell about the lift or the run selected.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addSelection(List<String> lines, Planning planning)
    {
        final Selection selection = planning.getSelection();
        final Resort resort = planning.getEditor().getResort();
        final Access access = planning.getEditor().getAccess();
        final Access.Link link;
        if (selection.lift())
        {
            final Lift lift = resort.lifts().get(selection.index());
            lines.add(strings.get(lift.name().key()));
            lines.add(getLift(lift.type(), lift.length(), lift.rise()));
            link = access.getLift(selection.index());
        }
        else
        {
            final Run run = resort.runs().get(selection.index());
            lines.add(strings.get(run.name().key()));
            addProfile(lines, run.profile(), run.grade());
            link = access.getRun(selection.index());
        }
        if (link != Access.Link.LINKED)
        {
            lines.add(strings.get(link.getKey()));
        }
    }

    /**
     * Tell about the resort.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addResort(List<String> lines, Planning planning)
    {
        final boolean empty = planning.getEditor().getResort().lifts().isEmpty();
        lines.add(strings.get(empty ? "hint.start" : "hint.select"));
        final int unlinked = planning.getEditor().getAccess().countUnlinked();
        if (unlinked > 0)
        {
            lines.add(format("info.unlinked", Integer.toString(unlinked)));
        }
    }

    /**
     * Tell what is wrong.
     * 
     * @param lines The lines.
     * @param problem The problem.
     */
    private void addProblem(List<String> lines, Problem problem)
    {
        if (problem != Problem.NONE)
        {
            lines.add(strings.get(problem.getKey()));
        }
    }

    /**
     * Tell about a run.
     * 
     * @param lines The lines.
     * @param profile Its measures.
     * @param grade Its level.
     */
    private void addProfile(List<String> lines, RunProfile profile, Grade grade)
    {
        lines.add(format("info.run",
                         round(profile.length()),
                         round(profile.drop()),
                         round(profile.steepestSlope())));
        final Grade suggested = profile.getSuggestedGrade();
        lines.add(format("info.suggested", strings.get(suggested.getKey())));
        if (grade != suggested)
        {
            lines.add(strings.get("info.wrong_level"));
        }
    }

    /**
     * Tell about a lift.
     * 
     * @param type Its type.
     * @param length Its length, in meters.
     * @param rise Its rise, in meters.
     * @return The text.
     */
    private String getLift(LiftType type, double length, double rise)
    {
        return format("info.lift", strings.get(type.getKey()), round(length), round(rise));
    }

    /**
     * Get a text with its values.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }

    /**
     * Write a number without decimals.
     * 
     * @param value The number.
     * @return The text.
     */
    private static String round(double value)
    {
        return Long.toString(Math.round(value));
    }
}
