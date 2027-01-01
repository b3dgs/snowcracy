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
import com.b3dgs.snowcracy.avalanche.DangerLevel;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Selection;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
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
    /** What is told about the state of the lifts. */
    private final MaintenanceText lifts;
    /** The lines of the link with the first resort. */
    private final LinkText links;
    /** The texts of the people hired. */
    private final StaffText staff;
    /** The texts of the road. */
    private final RoadText road;
    /** The texts of the bank and of the stamps. */
    private final BankText bank;
    /** Whether the guide already tells how to start. */
    private boolean guided;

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
        lifts = new MaintenanceText(strings);
        links = new LinkText(strings);
        staff = new StaffText(strings);
        road = new RoadText(strings);
        bank = new BankText(strings, days);
    }

    /**
     * Tell whether nothing is drawn nor selected.
     * 
     * @param planning What the player is doing.
     * @return <code>true</code> if so.
     */
    static boolean isIdle(Planning planning)
    {
        return planning.getTool() == Tool.SELECT && planning.getSelection() == null;
    }

    /**
     * Set whether the guide already tells how to start.
     * 
     * @param told <code>true</code> if it does.
     */
    void setGuided(boolean told)
    {
        guided = told;
    }

    /**
     * Get the lines of the panel.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param page What is shown when nothing is drawn nor selected.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     * @return The lines, one at least.
     */
    List<String> getLines(Planning planning, Season season, Page page, String warning)
    {
        final List<String> lines = new ArrayList<>();
        if (planning.getTool() == Tool.LIFT)
        {
            addLift(lines, planning);
        }
        else if (planning.getTool() == Tool.RUN)
        {
            addRun(lines, planning, season);
        }
        else if (planning.getTool() == Tool.CANNONS)
        {
            addCannons(lines, planning);
        }
        else if (LineNotes.isDrawn(planning.getTool()))
        {
            new LineNotes(strings).addDraft(lines, planning, season);
        }
        else if (planning.getTool() == Tool.SNOWPARK)
        {
            addPark(lines, planning);
        }
        else if (planning.getSelection() != null)
        {
            addSelection(lines, planning, season);
            addProblem(lines, planning.getRefusal());
            lines.addAll(days.getStatus(season, planning.getSelection()));
            if (planning.getSelectedLift() != null && SeasonText.isBuilt(season, planning.getSelection()))
            {
                lifts.addLift(lines, season, planning.getEditor().getResort(), planning.getSelectedLift());
            }
        }
        else
        {
            if (warning != null)
            {
                lines.add(strings.get(warning));
            }
            addPage(lines, planning, season, page);
        }
        return lines;
    }

    /**
     * Tell about a page.
     * 
     * @param lines The lines to add to.
     * @param planning What the player does.
     * @param season The days.
     * @param page What it is about.
     */
    private void addPage(List<String> lines, Planning planning, Season season, Page page)
    {
        switch (page)
        {
            case RULES -> addRules(lines, season, planning.getEditor().getResort());
            case STAFF -> staff.addPeople(lines, season);
            case ACCESS -> road.addAccess(lines, season);
            case STAMPS -> bank.addStamps(lines, season);
            case SCHOOL -> lines.add(strings.get("hint.school"));
            case MONEY -> addMoney(lines, season, planning.getEditor().getResort());
            default -> addDay(lines, season, planning);
        }
    }

    /**
     * Tell what is new in the resort, and what can be done.
     * 
     * @param lines The lines to add to.
     * @param season The days.
     * @param planning What the player does.
     */
    private void addDay(List<String> lines, Season season, Planning planning)
    {
        if (season.getBudget().isLost())
        {
            bank.addEnd(lines, season);
            return;
        }
        bank.addStamp(lines, season);
        final Resort resort = planning.getEditor().getResort();
        lines.addAll(days.getNotice(season, resort));
        bank.addDebt(lines, season);
        lifts.addResort(lines, season, resort);
        staff.addResort(lines, season);
        road.addResort(lines, season);
        addResort(lines, planning);
        links.addLink(lines, season);
    }

    /**
     * Tell about what the game does by itself.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param resort The resort.
     */
    private void addRules(List<String> lines, Season season, Resort resort)
    {
        final Orders orders = season.getOperation().getOrders();
        lines.add(strings.get("hint.rules"));
        lines.add(strings.get("hint.orders"));
        if (!orders.isAutomatic(Automation.OPENING))
        {
            lines.add(strings.get("hint.opening"));
        }
        if (!orders.isAutomatic(Automation.GROOMING))
        {
            lines.add(strings.get("hint.grooming"));
        }
        if (!orders.isAutomatic(Automation.OVERHAUL))
        {
            lines.add(strings.get("hint.overhaul"));
        }
        staff.addPay(lines, season);
        if (!orders.isAutomatic(Automation.EVENING))
        {
            lines.add(strings.get("hint.evening"));
        }
        if (!orders.isAutomatic(Automation.EVENTS))
        {
            lines.add(strings.get("hint.events"));
        }
        addFare(lines, season, resort);
    }

    /**
     * Tell about the price of the lifts, if the player chooses it.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param resort The resort.
     */
    private void addFare(List<String> lines, Season season, Resort resort)
    {
        final Operation operation = season.getOperation();
        if (!operation.getOrders().isAutomatic(Automation.PRICE))
        {
            final Budget budget = season.getBudget();
            lines.add(format("info.fare", Integer.toString(budget.getFare())));
            final int usual = budget.getUsualPass(operation, resort);
            if (usual > 0)
            {
                lines.add(format("info.usual_fare", Integer.toString(usual)));
            }
        }
    }

    /**
     * Tell about the loans and the price of the lifts.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param resort The resort.
     */
    private void addMoney(List<String> lines, Season season, Resort resort)
    {
        bank.addLoan(lines, season);
        addFare(lines, season, resort);
    }

    /**
     * Tell whether the pointer is still on the first point placed: nothing is wrong yet.
     * 
     * @param planning What the player is doing.
     * @return <code>true</code> if it is.
     */
    private static boolean isStill(Planning planning)
    {
        final List<GroundPoint> points = planning.getPoints();
        return points.size() == 1 && points.get(0).equals(planning.getTarget());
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
        lines.add(strings.get(planning.getLiftStep().getKey()));
        if (lift != null && !isStill(planning))
        {
            addProblem(lines, lift.problem());
        }
    }

    /**
     * Tell about the run being placed.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void addRun(List<String> lines, Planning planning, Season season)
    {
        final RunDraft run = planning.getRun();
        lines.add(strings.get(planning.getPoints().isEmpty() ? "hint.run_first" : "hint.run_next"));
        if (run != null)
        {
            addProblem(lines, isStill(planning) ? Problem.NONE : run.problem());
            if (run.profile() != null)
            {
                addProfile(lines, run.profile(), run.grade(), season);
            }
        }
    }

    /**
     * Tell about the snow cannons being placed.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addCannons(List<String> lines, Planning planning)
    {
        final String key;
        if (planning.getEditor().getResort().runs().isEmpty())
        {
            key = "hint.cannon_none";
        }
        else if (!planning.getWishedCannon().isLine())
        {
            key = "hint.cannon_single";
        }
        else
        {
            key = planning.getPoints().isEmpty() ? "hint.cannon_first" : "hint.cannon_next";
        }
        lines.add(strings.get(key));
        if (planning.getCannons() != null)
        {
            addProblem(lines, planning.getCannons().problem());
        }
    }

    /**
     * Add what to do to place the snowpark.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     */
    private void addPark(List<String> lines, Planning planning)
    {
        lines.add(strings.get(planning.getEditor().getResort().runs().isEmpty() ? "hint.park_none" : "hint.park_run"));
        final String problem = planning.getParkTool().getProblem().getKey();
        if (!problem.isEmpty())
        {
            lines.add(strings.get(problem));
        }
    }

    /**
     * Tell about what is selected.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void addSelection(List<String> lines, Planning planning, Season season)
    {
        final Selection selection = planning.getSelection();
        final Resort resort = planning.getEditor().getResort();
        final Access access = planning.getEditor().getAccess();
        final Access.Link link;
        switch (selection.kind())
        {
            case LIFT ->
            {
                lines.add(strings.get(resort.lifts().get(selection.index()).name().key()));
                link = access.getLift(selection.index());
            }
            case RUN ->
            {
                addRun(lines, resort.runs().get(selection.index()), season);
                link = access.getRun(selection.index());
            }
            case TRAIL, BLAST ->
            {
                new LineNotes(strings).addSelected(lines, planning, season);
                link = Access.Link.LINKED;
            }
            default ->
            {
                addCannons(lines, resort, selection.index());
                link = Access.Link.LINKED;
            }
        }
        if (link != Access.Link.LINKED)
        {
            lines.add(strings.get(link.getKey()));
        }
    }

    /**
     * Tell about a run selected.
     * 
     * @param lines The lines.
     * @param run The run.
     * @param season The days.
     */
    private void addRun(List<String> lines, Run run, Season season)
    {
        lines.add(strings.get(run.name().key()));
        addProfile(lines, run.profile(), run.grade(), season);
    }

    /**
     * Tell about snow cannons selected.
     * 
     * @param lines The lines.
     * @param resort The resort.
     * @param index The index of the cannons.
     */
    private void addCannons(List<String> lines, Resort resort, int index)
    {
        lines.add(format("info.cannons",
                         strings.get(resort.cannons().get(index).type().getKey()),
                         strings.get(resort.getRun(resort.cannons().get(index)).name().key())));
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
        if (!empty || !guided)
        {
            lines.add(strings.get(empty ? "hint.start" : "hint.select"));
        }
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
     * @param season The days.
     */
    private void addProfile(List<String> lines, RunProfile profile, Grade grade, Season season)
    {
        lines.add(format("info.run",
                         round(profile.length()),
                         round(profile.drop()),
                         round(profile.steepestSlope())));
        final long cost = season.getBudget().getPrices().getRunCost(grade, profile.length());
        lines.add(format("info.cost", CardText.group(cost)));
        final Grade suggested = profile.getSuggestedGrade();
        if (grade.isRoute())
        {
            final DangerLevel limit = season.getOperation().getRules().getLimit(profile);
            lines.add(strings.get("info.route"));
            lines.add(format("info.route_limit",
                             Integer.toString(limit.getNumber()),
                             strings.get(limit.getKey())));
        }
        else
        {
            lines.add(format("info.suggested", strings.get(suggested.getKey())));
        }
        if (grade != suggested && !grade.isRoute())
        {
            lines.add(strings.get("info.wrong_level"));
        }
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
