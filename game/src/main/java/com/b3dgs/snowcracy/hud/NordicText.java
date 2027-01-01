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
import com.b3dgs.snowcracy.nordic.NordicDay;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.NordicDraft;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.NordicDays;
import com.b3dgs.snowcracy.season.Season;

/**
 * Tells in words about the cross-country ski trails: the one being drawn, and the one selected.
 */
final class NordicText
{
    /** The meters in a tenth of a kilometer. */
    private static final double HUNDRED = 100;
    /** The tenths of a whole. */
    private static final int TENTHS = 10;

    /** The texts. */
    private final StringTable strings;
    /** The texts of the days. */
    private final SeasonText days;

    /**
     * Create the text.
     * 
     * @param strings The texts.
     */
    NordicText(StringTable strings)
    {
        super();
        this.strings = strings;
        days = new SeasonText(strings);
    }

    /**
     * Tell about the cross-country ski trail being placed.
     * 
     * @param lines The lines.
     * @param planning What the player is doing.
     * @param season The days.
     */
    void addDraft(List<String> lines, Planning planning, Season season)
    {
        final NordicDraft trail = planning.getTrail();
        final List<GroundPoint> points = planning.getPoints();
        final String key;
        if (points.isEmpty())
        {
            key = "hint.trail_first";
        }
        else
        {
            key = planning.getEnd() == null ? "hint.trail_next" : "hint.trail_close";
        }
        lines.add(strings.get(key));
        if (trail != null)
        {
            final boolean still = points.size() == 1 && points.get(0).equals(planning.getTarget());
            if (trail.problem() != Problem.NONE && !still)
            {
                lines.add(strings.get(trail.problem().getKey()));
            }
            if (trail.length() >= 1)
            {
                addMeasures(lines, trail.length(), trail.climb(), season);
            }
        }
    }

    /**
     * Tell about the cross-country ski trail selected.
     * 
     * @param lines The lines.
     * @param resort The resort.
     * @param index The index of the trail.
     * @param season The days.
     */
    void addTrail(List<String> lines, Resort resort, int index, Season season)
    {
        final NordicTrail trail = resort.trails().get(index);
        lines.add(strings.get(trail.name().key()));
        addMeasures(lines, trail.length(), trail.climb(), season);
    }

    /**
     * Tell whether a cross-country ski trail is open.
     * 
     * @param lines The lines.
     * @param season The days.
     * @param index The index of the trail.
     */
    void addStatus(List<String> lines, Season season, int index)
    {
        final NordicDays nordic = season.getNordic();
        final NordicDay.State trail = nordic.getToday().getTrail(index);
        final Status status = trail.status();
        if (status == Status.SNOW)
        {
            lines.add(format("status.snow_run",
                             round(Math.floor(trail.depth())),
                             round(nordic.getRules().depth())));
        }
        else if (status == Status.PLANNED)
        {
            final Operation operation = season.getOperation();
            final NordicTrail planned = operation.getResort().trails().get(index);
            new WorkText(strings).add(lines, operation.getWorks().getProgress(planned), season.isWinter());
        }
        else if (status == Status.SEASON)
        {
            lines.add(format(status.getKey(), days.getDay(season.getRules().calendar().winter().first())));
        }
        else if (status == Status.OPEN && season.isNight())
        {
            lines.add(days.getNight());
        }
        else
        {
            lines.add(strings.get(status.getKey()));
            if (status == Status.OPEN)
            {
                lines.add(format("status.gliders", CardText.group(nordic.countSkiers())));
            }
        }
    }

    /**
     * Tell the measures of a cross-country ski trail.
     * 
     * @param lines The lines.
     * @param length Its length, in meters.
     * @param climb What a lap climbs, in meters.
     * @param season The days.
     */
    private void addMeasures(List<String> lines, double length, double climb, Season season)
    {
        lines.add(format("info.trail", getKilometers(length), round(climb)));
        lines.add(format("info.cost", CardText.group(season.getBudget().getPrices().getTrailCost(length))));
    }

    /**
     * Write a length in kilometers, with one digit after the point, the same in all the languages.
     * 
     * @param length The length, in meters.
     * @return The text.
     */
    private static String getKilometers(double length)
    {
        final long tenths = Math.round(length / HUNDRED);
        return tenths / TENTHS + "." + tenths % TENTHS;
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
