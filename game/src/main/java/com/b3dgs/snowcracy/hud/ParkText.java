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
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.snowpark.ParkProblem;

/**
 * The text of the panel over the snowpark: what to do next, and why something cannot be done.
 */
final class ParkText
{
    /** The texts. */
    private final StringTable strings;
    /** The texts of the days. */
    private final SeasonText days;

    /**
     * Create the text.
     * 
     * @param strings The texts of the game.
     */
    ParkText(StringTable strings)
    {
        super();
        this.strings = strings;
        days = new SeasonText(strings);
    }

    /**
     * Get the lines of the panel.
     * 
     * @param planning What the player does in the snowpark.
     * @param season The days.
     * @param resort The resort.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     * @return The lines.
     */
    List<String> getLines(ParkPlanning planning, Season season, Resort resort, String warning)
    {
        final List<String> lines = new ArrayList<>();
        if (planning.isPlacing())
        {
            lines.add(strings.get("hint.park_build"));
        }
        else
        {
            if (warning != null)
            {
                lines.add(strings.get(warning));
            }
            lines.addAll(days.getNotice(season, resort));
            lines.add(strings.get(planning.getPark().getPlan().fixtures().isEmpty() ? "hint.park_empty" : "hint.park"));
        }
        if (planning.getProblem() != ParkProblem.NONE)
        {
            lines.add(strings.get(planning.getProblem().getKey()));
        }
        return lines;
    }
}
