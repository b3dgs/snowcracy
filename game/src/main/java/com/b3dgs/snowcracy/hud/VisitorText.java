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
import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.school.Lessons;
import com.b3dgs.snowcracy.school.SchoolRules;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.visitors.Party;
import com.b3dgs.snowcracy.visitors.PartyKind;
import com.b3dgs.snowcracy.visitors.SkiLevel;
import com.b3dgs.snowcracy.visitors.Summary;
import com.b3dgs.snowcracy.visitors.Traffic;
import com.b3dgs.snowcracy.visitors.Visitors;

/**
 * The texts of the card of the visitors: all of them, or the party that is followed.
 */
final class VisitorText
{
    /** The key of the name of the people on a snowboard. */
    private static final String BOARDS = "visitors.boards";
    /** The key of a number out of another one. */
    private static final String PART = "visitors.stay_of";
    /** The key of the name of the satisfaction. */
    private static final String OPINION = "visitors.satisfaction";
    /** The key of the name of the budget. */
    private static final String BUDGET = "visitors.budget";
    /** The key of an amount of money. */
    private static final String FLAKES = "unit.flakes";
    /** The start of the keys of the names of people. */
    private static final String FIRST = "name.first.";
    /** The percents of a whole. */
    private static final double PERCENT = 100;
    /** The seconds of a minute. */
    private static final double MINUTE = 60;
    /** The tenths of a whole. */
    private static final int TENTHS = 10;
    /** The number between the names of the two people of a couple. */
    private static final int OTHER = 11;

    /** The texts. */
    private final StringTable strings;
    /** The names of the figures. */
    private final List<String> names = new ArrayList<>();
    /** The figures. */
    private final List<String> values = new ArrayList<>();
    /** The sentences under the figures. */
    private final List<String> notes = new ArrayList<>();
    /** The title. */
    private String title = "";
    /** The picture, <code>null</code> before the first text. */
    private ResourceKey picture;
    /** The satisfaction, from 0 to 1. */
    private double satisfaction;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    VisitorText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Tell about all the visitors.
     * 
     * @param season The days.
     */
    void read(Season season)
    {
        final Visitors visitors = season.getVisitors();
        final Summary summary = visitors.getSummary();
        start("everyone", strings.get("visitors.title"), summary.getSatisfaction());
        add("visitors.people", CardText.group(summary.getPeople()));
        add("visitors.day", CardText.group(summary.getDayVisitors()));
        add(OPINION, getPercent(satisfaction));
        add("visitors.reputation", getPercent(visitors.getReputation() / Visitors.BEST));
        if (season.getNordic().countSkiers() > 0)
        {
            add("visitors.gliders", CardText.group(season.getNordic().countSkiers()));
        }
        for (final SkiLevel level : SkiLevel.values())
        {
            add(level.getKey(), CardText.group(summary.getPeople(level)));
        }
        add(BOARDS, getPercent(summary.getBoarding()));
        add("visitors.renting", getPercent(summary.getRenting()));
        // One digit after the point, the same in all the languages.
        final long tenths = Math.round(summary.getSize() * TENTHS);
        add("visitors.size", tenths / TENTHS + "." + tenths % TENTHS);
        add(BUDGET, format(FLAKES, Long.toString(Math.round(summary.getBudget()))));
        add("visitors.accidents", CardText.group(visitors.getAttendance().getAccidents()));
        notes.add(strings.get(summary.getPeople() == 0 ? "season.no_visitors" : summary.getReason().getKey()));
        notes.add(getQueue(season));
    }

    /**
     * Tell about a party.
     * 
     * @param party The party.
     * @param school How long the pupils of the ski school learn.
     */
    void read(Party party, SchoolRules school)
    {
        start(getPicture(party), getName(party), party.getSatisfaction());
        add("visitors.level", strings.get(party.getLevel().getKey()));
        add("visitors.group", Integer.toString(party.getSize()));
        add(BOARDS,
            format(PART, Integer.toString(party.getBoarders()), Integer.toString(party.getSize())));
        add("visitors.gear", strings.get(getGear(party)));
        final Lessons lessons = party.getLessons();
        if (lessons.getPupils() > 0)
        {
            add("visitors.school",
                format("visitors.learning",
                       strings.get(lessons.getCourse().getKey(lessons.getAge())),
                       Long.toString(Math.round(lessons.getProgress(school) * PERCENT))));
        }
        add(BUDGET, format(FLAKES, Integer.toString(party.getBudget())));
        add("visitors.stay",
            format(PART, Integer.toString(party.getDay()), Integer.toString(party.getDays())));
        add(OPINION, getPercent(satisfaction));
        notes.add(strings.get(party.getReason().getKey()));
        if (lessons.getBadge() != null)
        {
            notes.add(format("visitors.badge", strings.get(lessons.getBadge().getKey(lessons.getAge()))));
        }
        if (party.isGone())
        {
            notes.add(strings.get("visitors.gone"));
        }
    }

    /**
     * Get the picture of a party.
     * 
     * @param party The party.
     * @return The name of its picture.
     */
    private static String getPicture(Party party)
    {
        final boolean board = party.getKind() == PartyKind.ALONE && party.getBoarders() > 0;
        return board ? "alone-board" : party.getKind().name().toLowerCase(Locale.ENGLISH);
    }

    /**
     * Get where the equipment of a party comes from.
     * 
     * @param party The party.
     * @return The key of the text.
     */
    private static String getGear(Party party)
    {
        final String rented = party.isEquipped() ? "visitors.rented" : "visitors.missing";
        return party.isRenting() ? rented : "visitors.own";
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
     * Get the picture.
     * 
     * @return The file.
     */
    ResourceKey getPicture()
    {
        return picture;
    }

    /**
     * Get the names of the figures.
     * 
     * @return The names.
     */
    List<String> getNames()
    {
        return names;
    }

    /**
     * Get the figures.
     * 
     * @return The figures, one for each name.
     */
    List<String> getValues()
    {
        return values;
    }

    /**
     * Get the sentences under the figures.
     * 
     * @return The sentences.
     */
    List<String> getNotes()
    {
        return notes;
    }

    /**
     * Get the satisfaction.
     * 
     * @return From 0 to 1.
     */
    double getSatisfaction()
    {
        return satisfaction;
    }

    /**
     * Get the name of a party.
     * 
     * @param party The party.
     * @return The name.
     */
    private String getName(Party party)
    {
        final PartyKind kind = party.getKind();
        final String name = (kind == PartyKind.FAMILY ? "name.family." : FIRST) + party.getName();
        final String other = FIRST + (party.getName() + OTHER) % Visitors.NAMES;
        return kind == PartyKind.COUPLE ? format(kind.getKey(), strings.get(name), strings.get(other))
                                        : format(kind.getKey(), strings.get(name));
    }

    /**
     * Get the longest queue.
     * 
     * @param season The days.
     * @return The sentence.
     */
    private String getQueue(Season season)
    {
        final Traffic traffic = season.getVisitors().getTraffic();
        final int slowest = traffic.getSlowest();
        final long minutes = slowest < 0 ? 0 : Math.round(traffic.getWait(slowest) / MINUTE);
        final String text;
        if (minutes == 0)
        {
            text = strings.get("visitors.no_queue");
        }
        else
        {
            final Lift lift = traffic.getTrails().getResort().lifts().get(slowest);
            text = format("visitors.queue", Long.toString(minutes), strings.get(lift.name().key()));
        }
        return text;
    }

    /**
     * Start other texts.
     * 
     * @param image The name of the picture.
     * @param head The title.
     * @param opinion The satisfaction, from 0 to 1.
     */
    private void start(String image, String head, double opinion)
    {
        names.clear();
        values.clear();
        notes.clear();
        title = head;
        picture = new ResourceKey("images/visitors/" + image + ".png");
        satisfaction = opinion;
    }

    /**
     * Add a figure.
     * 
     * @param key The key of its name.
     * @param value The figure.
     */
    private void add(String key, String value)
    {
        names.add(strings.get(key));
        values.add(value);
    }

    /**
     * Write a share.
     * 
     * @param share The share, from 0 to 1.
     * @return The text.
     */
    private String getPercent(double share)
    {
        return format("unit.percent", Long.toString(Math.round(share * PERCENT)));
    }

    /**
     * Write a text with values.
     * 
     * @param key The key of the text.
     * @param arguments The values.
     * @return The text.
     */
    private String format(String key, String... arguments)
    {
        return strings.append(new StringBuilder(), key, arguments).toString();
    }
}
