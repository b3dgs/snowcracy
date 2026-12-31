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
import java.util.Arrays;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.economy.Entry;
import com.b3dgs.snowcracy.economy.Ledger;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * What the card of the budget tells: the money, then what came and went in this season and in the one before. It always
 * has as many lines.
 */
final class BudgetText
{
    /** A figure where nothing came or went. */
    private static final String ZERO = CardText.group(0);
    /** The key of the money. */
    private static final String CASH = "budget.cash";
    /** The key of the cost of what is planned. */
    private static final String PLANNED = "budget.planned";
    /** The key of the price of the lifts. */
    private static final String PASS = "budget.pass";
    /** The key of the title of the accounts of this season. */
    private static final String THIS_SEASON = "budget.current";
    /** The key of the title of the accounts of the season before. */
    private static final String LAST_SEASON = "budget.last";
    /** The key of the sentence under the figures. */
    private static final String RULE = "budget.rule";
    /** The key of the sentence in debt. */
    private static final String DEBT = "budget.debt";
    /** The largest amount there is room for, in Flakes. */
    private static final long MOST = -888_888_888;

    /** The texts. */
    private final StringTable strings;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The money, the cost of what is planned and the price of the lifts. */
    private List<String> today = List.of();
    /** The accounts of this season. */
    private List<String> accounts = List.of();
    /** The accounts of the season before. */
    private List<String> before = List.of();
    /** The sentence under the figures. */
    private String note = "";

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    BudgetText(StringTable strings)
    {
        super();
        this.strings = strings;
        names.add(strings.get("budget.account"));
        for (final Entry entry : Entry.values())
        {
            names.add(strings.get(entry.getKey()));
        }
        names.add(strings.get("budget.result"));
    }

    /**
     * Read the money.
     * 
     * @param season The days.
     * @param plan What is planned.
     */
    void read(Season season, Resort plan)
    {
        final Budget budget = season.getBudget();
        today = List.of(CardText.group(budget.getCash()),
                        CardText.group(budget.getPlanned(plan)),
                        CardText.group(budget.getPass(season.getOperation(), plan)));
        accounts = getAccounts(THIS_SEASON, budget.getCurrent());
        before = getAccounts(LAST_SEASON, budget.getLast());
        note = strings.get(budget.getCash() < 0 ? DEBT : RULE);
    }

    /**
     * Get the title.
     * 
     * @return The title.
     */
    String getTitle()
    {
        return strings.get("budget.title");
    }

    /**
     * Get the names of the figures of today.
     * 
     * @return The names.
     */
    List<String> getTodayNames()
    {
        return List.of(strings.get(CASH), strings.get(PLANNED), strings.get(PASS));
    }

    /**
     * Get the figures of today.
     * 
     * @return The figures, in Flakes, the money first.
     */
    List<String> getToday()
    {
        return today;
    }

    /**
     * Get the names of the accounts.
     * 
     * @return The names, after a title.
     */
    List<String> getNames()
    {
        return names;
    }

    /**
     * Get the accounts of this season.
     * 
     * @return The figures, after a title.
     */
    List<String> getCurrent()
    {
        return accounts;
    }

    /**
     * Get the accounts of the season before.
     * 
     * @return The figures, after a title.
     */
    List<String> getLast()
    {
        return before;
    }

    /**
     * Keep the lines of the accounts where something came or went, with the titles and the result.
     * 
     * @param lines One of the columns: the names, or the figures of a season.
     * @return The lines of this column that are kept.
     */
    List<String> getUsed(List<String> lines)
    {
        final List<String> used = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++)
        {
            if (i == 0 || i == lines.size() - 1 || isUsed(accounts.get(i)) || isUsed(before.get(i)))
            {
                used.add(lines.get(i));
            }
        }
        return used;
    }

    /**
     * Tell whether a figure says something.
     * 
     * @param figure The figure.
     * @return <code>false</code> for nothing.
     */
    private static boolean isUsed(String figure)
    {
        return !CardText.NONE.equals(figure) && !ZERO.equals(figure);
    }

    /**
     * Get the sentence under the figures.
     * 
     * @return The sentence.
     */
    String getNote()
    {
        return note;
    }

    /**
     * Get the widest lines a column of figures can have.
     * 
     * @return The lines.
     */
    List<String> getWidestFigures()
    {
        return List.of(strings.get(THIS_SEASON), strings.get(LAST_SEASON), CardText.group(MOST));
    }

    /**
     * Get the sentences there can be under the figures, and the title.
     * 
     * @return The sentences.
     */
    List<String> getSentences()
    {
        return List.of(getTitle(), strings.get(RULE), strings.get(DEBT));
    }

    /**
     * Write accounts.
     * 
     * @param key The key of their title.
     * @param ledger The accounts, <code>null</code> for none.
     * @return The figures, after the title: what goes is negative.
     */
    private List<String> getAccounts(String key, Ledger ledger)
    {
        final String[] figures = new String[Entry.values().length + 2];
        Arrays.fill(figures, CardText.NONE);
        figures[0] = strings.get(key);
        if (ledger != null)
        {
            for (final Entry entry : Entry.values())
            {
                final long amount = ledger.get(entry);
                figures[entry.ordinal() + 1] = CardText.group(entry.isIncome() ? amount : -amount);
            }
            figures[figures.length - 1] = CardText.group(ledger.getResult());
        }
        return List.of(figures);
    }
}
