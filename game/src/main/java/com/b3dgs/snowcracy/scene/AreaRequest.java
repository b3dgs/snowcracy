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
package com.b3dgs.snowcracy.scene;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * An area to prepare.
 * 
 * @param settings What the area is made from.
 * @param start What was on it at the start.
 * @param difficulty How heavily each thing weighs.
 * @param saved The saved game to go on with, <code>null</code> to start one.
 */
record AreaRequest(MapSettings settings, Start start, Difficulty difficulty, StateReader saved)
{
    /** The first area shown to a new player. */
    static final AreaRequest FIRST = new AreaRequest(MapSettings.of(MapScene.FIRST_SEED),
                                                      Start.EMPTY,
                                                      Difficulty.USUAL,
                                                      null);

    /**
     * Get the same start on the area of the next seed.
     * 
     * @return The area to prepare.
     */
    AreaRequest next()
    {
        if (settings.area() != Area.RANDOM)
        {
            return new AreaRequest(settings.area().createSettings(settings.seed() + 1), start, difficulty, null);
        }
        final MapSettings next = new MapSettings(settings.seed() + 1,
                                                 settings.maxHeight(),
                                                 settings.maxSlope(),
                                                 settings.flatness(),
                                                 settings.trees(),
                                                 settings.liftAccess(),
                                                 settings.exposure());
        return new AreaRequest(next, start, difficulty, null);
    }

    /**
     * Get the same area as at its start, without the saved game.
     * 
     * @return The area to prepare.
     */
    AreaRequest restart()
    {
        return new AreaRequest(settings, start, difficulty, null);
    }

    /**
     * Create the area, with what the player did on it when it is a saved game.
     * 
     * @param source Gives the areas.
     * @return The area.
     * @throws IllegalArgumentException If the saved game does not fit it.
     */
    PisteMap createMap(MapSource source)
    {
        final PisteMap map = source.create(settings, start);
        if (saved != null)
        {
            map.getEditor().read(saved.getPart(SavedGame.RESORT));
        }
        return map;
    }

    /**
     * Create the days of the area, those of the saved game when it is one.
     * 
     * @param map The area.
     * @param rules What the days follow.
     * @return The days.
     * @throws IllegalArgumentException If the saved game does not fit the area.
     */
    Season createSeason(PisteMap map, SeasonRules rules)
    {
        final Season season = new Season(rules.weigh(difficulty),
                                         map.getTerrain(),
                                         map.getEditor(),
                                         start.getShare());
        if (saved != null)
        {
            season.read(saved.getPart(SavedGame.SEASON));
        }
        return season;
    }

    /**
     * Create the resorts the player bought in the saved game.
     * 
     * @param source Gives the areas.
     * @param map The area.
     * @param season Its days.
     * @return The resorts, none without a saved game.
     * @throws IllegalArgumentException If the saved game does not fit them.
     */
    List<Partner> createPartners(MapSource source, PisteMap map, Season season)
    {
        final List<Partner> partners = new ArrayList<>();
        if (saved != null && saved.has(SavedGame.PARTNERS))
        {
            for (final StateReader file : saved.getList(SavedGame.PARTNERS))
            {
                partners.add(Partner.read(source, map, season, file));
            }
        }
        return partners;
    }
}
