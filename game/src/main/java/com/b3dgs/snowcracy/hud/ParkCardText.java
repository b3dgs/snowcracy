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
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.FeatureRule;
import com.b3dgs.snowcracy.snowpark.Fixture;
import com.b3dgs.snowcracy.snowpark.ParkDay;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.snowpark.ParkRules;
import com.b3dgs.snowcracy.snowpark.ParkStatus;
import com.b3dgs.snowcracy.visitors.SkiLevel;

/**
 * The texts of the card of the snowpark: who rides there today, or what a feature is.
 */
final class ParkCardText extends FigureText
{
    /** The lines of figures. */
    private static final int LINES = 6;
    /** The part of a pleasure under which something is missing. */
    private static final double LOW = 0.35;
    /** All of something, in percent. */
    private static final double PERCENT = 100;
    /** The largest figure the card has room for. */
    private static final int MOST = 9_999;
    /** The largest price it has room for, in Flakes. */
    private static final int MOST_FLAKES = 9_999_999;
    /** Among how many people a place is used. */
    private static final String USE = "town.use";
    /** A depth of snow. */
    private static final String DEPTH = "park.centimeters";
    /** A part of something. */
    private static final String PART = "park.percent";
    /** When a feature is paid and built. */
    private static final String RULE = "park.rule";
    /** The price of a feature. */
    private static final String PRICE = "town.price";
    /** The title of the day. */
    private static final String HEADING = "park.title";
    /** The snow there is. */
    private static final String SNOW = "park.snow";
    /** The snow a feature needs. */
    private static final String NEED = "park.need";
    /** The people who ride. */
    private static final String RIDERS = "park.riders";
    /** The people a feature takes. */
    private static final String PLACES = "park.places";
    /** What can be ridden. */
    private static final String OPEN = "park.features";
    /** What the shapers cost. */
    private static final String CARE = "park.care";
    /** Who a feature is for. */
    private static final String LEVEL = "park.level";
    /** How much those who learn like the park. */
    private static final String EASY = "park.liked_easy";
    /** How much the good riders like it. */
    private static final String HARD = "park.liked_hard";
    /** Too many riders. */
    private static final String FULL = "park.note_full";
    /** Nothing for those who learn. */
    private static final String NO_EASY = "park.note_easy";
    /** Nothing for the good riders. */
    private static final String NO_HARD = "park.note_hard";
    /** All is well. */
    private static final String FINE = "park.note_fine";
    /** The names of the figures. */
    private static final List<String> NAMES =
        List.of(SNOW, NEED, RIDERS, PLACES, OPEN, CARE, LEVEL, EASY, HARD, PRICE);
    /** The sentences there can be under the figures, with those of the states. */
    private static final List<String> NOTES = List.of(HEADING, RULE, FULL, NO_EASY, NO_HARD, FINE);

    /**
     * Create the texts.
     * 
     * @param strings The texts of the game.
     */
    ParkCardText(StringTable strings)
    {
        super(strings, LINES);
    }

    /**
     * Read what the card shows.
     * 
     * @param planning What the player does in the snowpark.
     * @param season The days.
     */
    void read(ParkPlanning planning, Season season)
    {
        final Fixture selected = planning.getSelected();
        final ParkRules rules = planning.getPark().getRules();
        if (planning.isPlacing())
        {
            read(planning.getFeature(), rules);
            end(get(RULE));
        }
        else if (selected != null)
        {
            read(selected.feature(), rules);
            end(get(season.getPark().getToday().getStatus(selected).getKey()));
        }
        else
        {
            read(season.getPark().getToday(), planning.getPark().getPlan().fixtures().size());
        }
    }

    /**
     * Read what a feature is.
     * 
     * @param feature The feature.
     * @param rules What it costs and offers.
     */
    private void read(Feature feature, ParkRules rules)
    {
        final FeatureRule rule = rules.get(feature);
        start(feature.getKey());
        add(PRICE, CardText.group(rule.price()));
        add(CARE, CardText.group(Math.round(rule.price() * rules.care())));
        add(LEVEL, get(feature.getGrade().getKey()));
        add(PLACES, CardText.group(rule.riders()));
        add(NEED, write(DEPTH, CardText.group(Math.round(rule.snow()))));
    }

    /**
     * Read who rides today.
     * 
     * @param day The snowpark of the day.
     * @param features The features of the park.
     */
    private void read(ParkDay day, int features)
    {
        start(HEADING);
        final double easy = getAppeal(day, SkiLevel.BEGINNER, SkiLevel.INTERMEDIATE);
        final double hard = getAppeal(day, SkiLevel.ADVANCED, SkiLevel.EXPERT);
        add(SNOW, write(DEPTH, CardText.group(Math.round(day.getDepth()))));
        add(OPEN, write(USE, CardText.group(day.getOpen().size()), CardText.group(features)));
        add(RIDERS, write(USE, CardText.group(day.getRiders()), CardText.group(day.getPlaces())));
        add(CARE, CardText.group(day.getCare()));
        add(EASY, write(PART, CardText.group(Math.round(easy * PERCENT))));
        add(HARD, write(PART, CardText.group(Math.round(hard * PERCENT))));
        end(get(getNote(day, easy, hard)));
    }

    /**
     * Get what is told of a day.
     * 
     * @param day The snowpark of the day.
     * @param easy How much those who learn like it, from 0 to 1.
     * @param hard How much the good riders like it, from 0 to 1.
     * @return The key.
     */
    private static String getNote(ParkDay day, double easy, double hard)
    {
        final String key;
        if (day.getStatus() != ParkStatus.OPEN)
        {
            key = day.getStatus().getKey();
        }
        else if (day.getRoom() < 1)
        {
            key = FULL;
        }
        else if (Math.min(easy, hard) >= LOW)
        {
            key = FINE;
        }
        else
        {
            key = easy < hard ? NO_EASY : NO_HARD;
        }
        return key;
    }

    /**
     * Get how much two levels like the park.
     * 
     * @param day The snowpark of the day.
     * @param first The first level.
     * @param second The second one.
     * @return The mean, from 0 to 1.
     */
    private static double getAppeal(ParkDay day, SkiLevel first, SkiLevel second)
    {
        return (day.getAppeal(first::getTaste) + day.getAppeal(second::getTaste)) / 2;
    }

    @Override
    List<String> getAllNames()
    {
        return getAll(NAMES);
    }

    @Override
    List<String> getWidestFigures()
    {
        return List.of(CardText.group(MOST_FLAKES), write(USE, CardText.group(MOST), CardText.group(MOST)));
    }

    @Override
    List<String> getSentences()
    {
        final List<String> keys = new ArrayList<>(NOTES);
        for (final Feature feature : Feature.values())
        {
            keys.add(feature.getKey());
        }
        for (final ParkStatus status : ParkStatus.values())
        {
            keys.add(status.getKey());
        }
        return getAll(keys);
    }

    /**
     * Get several texts.
     * 
     * @param keys Their keys.
     * @return The texts.
     */
    private List<String> getAll(Iterable<String> keys)
    {
        final List<String> texts = new ArrayList<>();
        for (final String key : keys)
        {
            texts.add(get(key));
        }
        return texts;
    }
}
