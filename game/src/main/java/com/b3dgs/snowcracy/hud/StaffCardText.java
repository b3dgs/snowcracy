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
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.staff.Absence;
import com.b3dgs.snowcracy.staff.Staff;
import com.b3dgs.snowcracy.staff.Trade;
import com.b3dgs.snowcracy.staff.Worker;

/**
 * What the card of the staff tells: the people one by one, those who are off today first.
 */
final class StaffCardText
{
    /** The people on a page. */
    static final int ROWS = 12;
    /** The lines before them: the names of the columns, and the average. */
    static final int HEAD = 2;
    /** The key of the name of the names. */
    private static final String NAME = "people.name";
    /** The key of the name of the trades. */
    private static final String TRADE = "people.trade";
    /** The key of the name of the day. */
    private static final String TODAY = "people.today";
    /** The key of the name of the pays. */
    private static final String PAY = "people.pay";
    /** The key of the name of the average. */
    private static final String AVERAGE = "people.average";
    /** The key of the text of somebody at work. */
    private static final String AT_WORK = "people.at_work";
    /** A letter as wide as any, after a first name. */
    private static final String WIDE = " W.";
    /** The widest pay. */
    private static final String WIDEST_PAY = "888";

    /** The texts. */
    private final StringTable strings;
    /** The names of the people of the page. */
    private final List<String> names = new ArrayList<>();
    /** What they do. */
    private final List<String> trades = new ArrayList<>();
    /** What they do today. */
    private final List<String> days = new ArrayList<>();
    /** What they are paid. */
    private final List<String> pays = new ArrayList<>();
    /** The average, then the people of the page. */
    private final List<double[]> gauges = new ArrayList<>();
    /** The title. */
    private String title = "";
    /** The page and the count of pages. */
    private String note = "";
    /** The page shown, from 0. */
    private int page;
    /** The count of pages. */
    private int pages = 1;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    StaffCardText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Turn the pages.
     * 
     * @param count The pages, negative for the ones before.
     */
    void turn(int count)
    {
        page = Maths.clamp(page + count, 0, pages - 1);
    }

    /**
     * Tell whether there is a page.
     * 
     * @param count The pages from the one shown, negative for the ones before.
     * @return <code>true</code> if there is.
     */
    boolean canTurn(int count)
    {
        return page + count >= 0 && page + count < pages;
    }

    /**
     * Read the people.
     * 
     * @param season The days.
     */
    void read(Season season)
    {
        final Staff staff = season.getStaff();
        final List<Worker> people = new ArrayList<>(staff.getPeople());
        // The order of the list does not follow what changes each day, except for those who are off.
        people.sort(Comparator.comparing((Worker worker) -> Boolean.valueOf(!worker.isAway()))
                              .thenComparing(Worker::getTrade));
        pages = Math.max(1, (people.size() + ROWS - 1) / ROWS);
        turn(0);
        names.clear();
        trades.clear();
        days.clear();
        pays.clear();
        gauges.clear();
        names.add(strings.get(NAME));
        trades.add(strings.get(TRADE));
        days.add(strings.get(TODAY));
        pays.add(strings.get(PAY));
        names.add(people.isEmpty() ? "" : strings.get(AVERAGE));
        trades.add("");
        days.add("");
        pays.add(people.isEmpty() ? ""
                                  : Long.toString(Math.round(average(people, staff::getSalary))));
        if (!people.isEmpty())
        {
            gauges.add(new double[]
            {
                average(people, Worker::getForm), average(people, Worker::getSkill), average(people, Worker::getMood)
            });
        }
        people.stream().skip((long) page * ROWS).limit(ROWS).forEach(worker -> add(staff, worker));
        while (names.size() < HEAD + ROWS)
        {
            names.add("");
        }
        readSentences(staff, people.size());
    }

    /**
     * Read the title and the note.
     * 
     * @param staff The staff.
     * @param count The people.
     */
    private void readSentences(Staff staff, int count)
    {
        final int away = staff.getAway(Trade.CREW) + staff.getAway(Trade.DRIVERS);
        if (staff.isSigned())
        {
            title = format("people.title", count - away, count);
        }
        else
        {
            title = count == 0 ? strings.get("people.none") : format("people.back", count);
        }
        note = format("people.page", page + 1, pages);
    }

    /**
     * Add somebody.
     * 
     * @param staff The staff.
     * @param worker The person.
     */
    private void add(Staff staff, Worker worker)
    {
        final Absence absence = worker.getAbsence();
        names.add(worker.getName());
        trades.add(strings.get(getKey(worker.getTrade())));
        if (staff.isSigned())
        {
            days.add(strings.get(absence == null ? AT_WORK : absence.getKey()));
        }
        else
        {
            days.add("");
        }
        pays.add(Long.toString(staff.getSalary(worker)));
        gauges.add(new double[]
        {
            worker.getForm(), worker.getSkill(), worker.getMood()
        });
    }

    /**
     * Get the average of something.
     * 
     * @param people The people, at least one.
     * @param value What it is.
     * @return The average.
     */
    private static double average(List<Worker> people, ToDoubleFunction<Worker> value)
    {
        return people.stream().mapToDouble(value).average().orElse(0);
    }

    /**
     * Get the key of the name of a trade.
     * 
     * @param trade The trade.
     * @return The key.
     */
    private static String getKey(Trade trade)
    {
        return trade == Trade.CREW ? "people.crew" : "people.drivers";
    }

    /**
     * Get a text with numbers.
     * 
     * @param key The key.
     * @param values The numbers.
     * @return The text.
     */
    private String format(String key, int... values)
    {
        final String[] texts = new String[values.length];
        for (int i = 0; i < values.length; i++)
        {
            texts[i] = Integer.toString(values[i]);
        }
        return strings.append(new StringBuilder(), key, texts).toString();
    }

    /**
     * Get the title.
     * 
     * @return The title.
     */
    String getTitle()
    {
        return title;
    }

    /**
     * Get the note.
     * 
     * @return The page and the count of pages.
     */
    String getNote()
    {
        return note;
    }

    /**
     * Get the names, under the one of their column.
     * 
     * @return The names, as many whatever the page.
     */
    List<String> getNames()
    {
        return names;
    }

    /**
     * Get the trades, under the name of their column.
     * 
     * @return The trades.
     */
    List<String> getTrades()
    {
        return trades;
    }

    /**
     * Get what they do today, under the name of the column.
     * 
     * @return The texts.
     */
    List<String> getDays()
    {
        return days;
    }

    /**
     * Get the pays, under the name of their column.
     * 
     * @return The pays of a day.
     */
    List<String> getPays()
    {
        return pays;
    }

    /**
     * Get the form, the skill and the mood, from 0 to 1.
     * 
     * @return Those of everybody, then those of the people of the page; empty with nobody.
     */
    List<double[]> getGauges()
    {
        return gauges;
    }

    /**
     * Get the names of the gauges.
     * 
     * @return The names.
     */
    List<String> getGaugeNames()
    {
        return List.of(strings.get("people.form"), strings.get("people.skill"), strings.get("people.mood"));
    }

    /**
     * Get the longest names there can be.
     * 
     * @param staff The staff.
     * @return The names.
     */
    List<String> getWidestNames(Staff staff)
    {
        final List<String> widest = new ArrayList<>();
        staff.getNames().forEach(name -> widest.add(name + WIDE));
        widest.add(strings.get(NAME));
        widest.add(strings.get(AVERAGE));
        return widest;
    }

    /**
     * Get what the column of the trades can have.
     * 
     * @return The texts.
     */
    List<String> getWidestTrades()
    {
        final List<String> widest = new ArrayList<>(List.of(strings.get(TRADE)));
        for (final Trade trade : Trade.values())
        {
            widest.add(strings.get(getKey(trade)));
        }
        return widest;
    }

    /**
     * Get what the column of the day can have.
     * 
     * @return The texts.
     */
    List<String> getWidestDays()
    {
        final List<String> widest = new ArrayList<>(List.of(strings.get(TODAY), strings.get(AT_WORK)));
        for (final Absence absence : Absence.values())
        {
            widest.add(strings.get(absence.getKey()));
        }
        return widest;
    }

    /**
     * Get what the column of the pays can have.
     * 
     * @return The texts.
     */
    List<String> getWidestPays()
    {
        return List.of(strings.get(PAY), WIDEST_PAY);
    }
}
