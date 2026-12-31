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

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.calendar.GameDate;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.economy.Loan;
import com.b3dgs.snowcracy.economy.Treasury;
import com.b3dgs.snowcracy.goals.Goal;
import com.b3dgs.snowcracy.season.Season;

/**
 * The texts of what the player aims for and must avoid: a new stamp, the day the bank waits for, and the end of a
 * bankrupt resort.
 */
final class BankText
{
    /** The percents of a whole. */
    private static final double PERCENT = 100;

    /** The texts. */
    private final StringTable strings;
    /** The texts of the days. */
    private final SeasonText days;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     * @param days The texts of the days.
     */
    BankText(StringTable strings, SeasonText days)
    {
        super();
        this.strings = strings;
        this.days = days;
    }

    /**
     * Get the last day to be out of debt.
     * 
     * @param season The days.
     * @return The day, <code>null</code> without debt or once it is too late.
     */
    static GameDate getLastDay(Season season)
    {
        final Treasury treasury = season.getBudget().getTreasury();
        return treasury.getCash() < 0 && !season.getBudget().isLost() ? treasury.getSolvency().getLastDay() : null;
    }

    /**
     * Tell until when the bank waits, if the resort is in debt.
     * 
     * @param lines Where to add the lines.
     * @param season The days.
     */
    void addDebt(List<String> lines, Season season)
    {
        final GameDate last = getLastDay(season);
        if (last != null)
        {
            lines.add(format("info.bank", days.getDay(last.getDayOfYear()), Integer.toString(last.getYear())));
            lines.add(strings.get("hint.bank"));
        }
    }

    /**
     * Tell about the debt and the loans.
     * 
     * @param lines Where to add the lines.
     * @param season The days.
     */
    void addLoan(List<String> lines, Season season)
    {
        addDebt(lines, season);
        final Budget budget = season.getBudget();
        final Loan loan = budget.getLoan();
        lines.add(format("info.credit",
                         CardText.group(budget.getTreasury().getCredit()),
                         CardText.group(loan.getStep()),
                         Long.toString(Math.round(loan.getRules().interest() * PERCENT)),
                         Long.toString(Math.round(loan.getRules().years()))));
        if (loan.getOwed() > 0)
        {
            lines.add(format("info.loan", CardText.group(loan.getOwed()), CardText.group(loan.getDay())));
        }
    }

    /**
     * Tell about a new stamp.
     * 
     * @param lines Where to add the line.
     * @param season The days.
     */
    void addStamp(List<String> lines, Season season)
    {
        final Goal goal = season.getGoals().getNew(season.getDate().number());
        if (goal != null)
        {
            lines.add(format("info.stamp", strings.get(goal.getKey())));
        }
    }

    /**
     * Tell about the stamps, or how the game ended.
     * 
     * @param lines Where to add the lines.
     * @param season The days.
     */
    void addStamps(List<String> lines, Season season)
    {
        if (season.getBudget().isLost())
        {
            addEnd(lines, season);
        }
        else
        {
            lines.add(strings.get("hint.stamps"));
            addStamp(lines, season);
        }
    }

    /**
     * Tell how the game ended.
     * 
     * @param lines Where to add the lines.
     * @param season The days.
     */
    void addEnd(List<String> lines, Season season)
    {
        final int winters = season.getDate().getYear() - season.getRules().calendar().start().getYear();
        lines.add(strings.get("notice.bankrupt"));
        lines.add(format("notice.life", Integer.toString(winters), Integer.toString(season.getGoals().count())));
        lines.add(strings.get("notice.over"));
    }

    /**
     * Fill the places of a text.
     * 
     * @param key The key.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
