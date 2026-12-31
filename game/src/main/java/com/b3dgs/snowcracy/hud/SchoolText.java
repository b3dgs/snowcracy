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
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.school.BadgeBook;
import com.b3dgs.snowcracy.school.Course;
import com.b3dgs.snowcracy.school.SchoolDay;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.Service;

/**
 * The texts of the board of the ski school: its figures, and what would help its pupils.
 */
final class SchoolText
{
    /** The largest figure there is room for. */
    private static final int MOST = 88_888;
    /** The pupils among the places. */
    private static final String USE = "town.use";
    /** Some pupils have no place. */
    private static final String FULL = "school.full";
    /** A class misses its runs. */
    private static final String STRAY = "school.stray";
    /** There is no school. */
    private static final String NONE = "school.none";
    /** There is no pupil. */
    private static final String NOBODY = "school.nobody";
    /** The beginners have no moving carpet. */
    private static final String CARPET = "school.carpet";
    /** There is nothing to do. */
    private static final String FINE = "school.fine";

    /** The texts. */
    private final StringTable strings;

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    SchoolText(StringTable strings)
    {
        super();
        this.strings = strings;
    }

    /**
     * Get the title.
     * 
     * @return The title.
     */
    String getTitle()
    {
        return strings.get("school.title");
    }

    /**
     * Get a text.
     * 
     * @param key Its key.
     * @return The text.
     */
    String get(String key)
    {
        return strings.get(key);
    }

    /**
     * Get the names of the figures.
     * 
     * @return The names, line by line.
     */
    List<String> getNames()
    {
        return List.of(strings.get("school.pupils"),
                       strings.get("school.classes"),
                       strings.get("school.winter"),
                       strings.get("school.total"));
    }

    /**
     * Get the figures.
     * 
     * @param season The days.
     * @return The figures, line by line.
     */
    List<String> getFigures(Season season)
    {
        final SchoolDay day = season.getVisitors().getSchool();
        final BadgeBook badges = season.getVisitors().getBadges();
        return List.of(format(USE, CardText.group(day.getTaught()), CardText.group(getPlaces(season))),
                       CardText.group(day.countClasses()),
                       CardText.group(badges.count()),
                       CardText.group(badges.getTotal()));
    }

    /**
     * Get the widest figures there can be.
     * 
     * @return The figures.
     */
    List<String> getWidestFigures()
    {
        return List.of(format(USE, CardText.group(MOST), CardText.group(MOST)));
    }

    /**
     * Get the places of the school.
     * 
     * @param season The days.
     * @return The places.
     */
    private static int getPlaces(Season season)
    {
        return season.getTownEditor().getAmenities().getCapacity(Service.SCHOOL);
    }

    /**
     * Get what would help the pupils the most.
     * 
     * @param season The days.
     * @return The sentence.
     */
    String getNote(Season season)
    {
        final SchoolDay day = season.getVisitors().getSchool();
        final Course stray = day.getStray();
        final String note;
        if (getPlaces(season) == 0)
        {
            note = strings.get(NONE);
        }
        else if (day.getMissing() > 0)
        {
            note = format(FULL, CardText.group(day.getMissing()));
        }
        else if (day.getTaught() == 0)
        {
            note = strings.get(NOBODY);
        }
        else if (stray != null)
        {
            note = format(STRAY, strings.get(stray.getGrade().getKey()));
        }
        else
        {
            note = strings.get(day.isCarpetMissed() ? CARPET : FINE);
        }
        return note;
    }

    /**
     * Get all the sentences there can be, and the title.
     * 
     * @return The sentences.
     */
    List<String> getSentences()
    {
        final List<String> all = new ArrayList<>(List.of(getTitle(), format(FULL, CardText.group(MOST))));
        for (final String key : List.of(NONE, NOBODY, CARPET, FINE))
        {
            all.add(strings.get(key));
        }
        for (final Grade grade : Grade.values())
        {
            all.add(format(STRAY, strings.get(grade.getKey())));
        }
        return all;
    }

    /**
     * Fill the places of a text.
     * 
     * @param key The key of the text.
     * @param values The values.
     * @return The text.
     */
    private String format(String key, String... values)
    {
        return strings.append(new StringBuilder(), key, values).toString();
    }
}
