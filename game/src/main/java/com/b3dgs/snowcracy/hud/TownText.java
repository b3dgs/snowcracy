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
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.town.TownProblem;

/**
 * The text of the panel of the town: what the player can do now, and why something cannot be done.
 */
final class TownText
{
    /** The texts. */
    private final StringTable strings;
    /** The news of the days. */
    private final SeasonText days;

    /**
     * Create the text.
     * 
     * @param strings The texts of the game.
     */
    TownText(StringTable strings)
    {
        super();
        this.strings = strings;
        days = new SeasonText(strings);
    }

    /**
     * Get why no groomer can be bought.
     * 
     * @param season The days.
     * @return The name of the text.
     */
    static String getProblem(Season season)
    {
        return season.getOperation().getCare().getFleet().hasPlace() ? "problem.money" : "town.groomers_full";
    }

    /**
     * Get the lines of the panel.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     * @param resort The resort.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     * @return The lines.
     */
    List<String> getLines(TownPlanning planning, Season season, Resort resort, String warning)
    {
        final List<String> lines = new ArrayList<>();
        if (planning.isRoad())
        {
            lines.add(strings.get(planning.isRoadStarted() ? "hint.road_next" : "hint.road_first"));
        }
        else if (planning.getType() != null)
        {
            lines.add(strings.get("hint.town_build"));
        }
        else
        {
            if (warning != null)
            {
                lines.add(strings.get(warning));
            }
            lines.addAll(days.getNotice(season, resort));
            lines.add(strings.get("hint.town"));
        }
        if (planning.getProblem() != TownProblem.NONE)
        {
            lines.add(strings.get(planning.getProblem().getKey()));
        }
        else if (planning.getDraft() != null && planning.isRoadStarted())
        {
            lines.add(strings.append(new StringBuilder(), "info.cost", CardText.group(planning.getDraft().cost()))
                             .toString());
        }
        return lines;
    }
}
