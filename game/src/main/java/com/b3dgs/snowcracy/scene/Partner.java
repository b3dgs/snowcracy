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

import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.town.Service;

/**
 * A resort of the map: the first one of the player, or a neighbor that can be bought.
 * 
 * @param side Its side, the number of its panel on the map, 0 for the first one.
 * @param map Its area.
 * @param season Its days, those of a neighbor prepared by the first resort.
 */
record Partner(int side, PisteMap map, Season season)
{
    /** The name of the side in a saved game. */
    private static final String SIDE_KEY = "side";

    /**
     * Prepare the days of a neighbor. Nothing happens in it before the player buys it.
     * 
     * @param neighbor The neighbor.
     * @param map Its area.
     * @param home The days of the first resort of the player.
     * @return The neighbor.
     */
    static Partner create(Neighbor neighbor, PisteMap map, Season home)
    {
        return new Partner(neighbor.side(),
                           map,
                           home.prepare(map.getTerrain(), map.getEditor(), neighbor.share()));
    }

    /**
     * Read a resort the player bought from a saved game.
     * 
     * @param source Gives the areas.
     * @param first The area of the first resort of the player.
     * @param home Its days.
     * @param file What was written.
     * @return The resort, which joined the first one.
     * @throws IllegalArgumentException If it does not fit the area.
     */
    static Partner read(MapSource source, PisteMap first, Season home, StateReader file)
    {
        final int side = file.getInt(SIDE_KEY, 0);
        for (final Neighbor neighbor : first.getNeighbors())
        {
            if (neighbor.side() == side)
            {
                final PisteMap map = source.create(first, neighbor);
                map.getEditor().read(file.getPart(SavedGame.RESORT));
                final Partner partner = create(neighbor, map, home);
                home.join(partner.season);
                partner.season.read(file.getPart(SavedGame.SEASON));
                return partner;
            }
        }
        throw new IllegalArgumentException("No neighbor on this side: " + side);
    }

    /**
     * Get what the mountain looks like today.
     * 
     * @return The snow and the size of the town.
     */
    Look getLook()
    {
        return getLook(season.getSnowpack().getDepths());
    }

    /**
     * Get what the mountain looks like.
     * 
     * @param snow The snow.
     * @return The snow and the size of the town.
     */
    Look getLook(SnowDepths snow)
    {
        return new Look(snow, season.getTownEditor().getAmenities().getCapacity(Service.BEDS));
    }

    /**
     * Write the resort for a saved game.
     * 
     * @param file Where to write.
     */
    void write(StateWriter file)
    {
        file.put(SIDE_KEY, side);
        file.putPart(SavedGame.RESORT, map.getEditor()::write);
        file.putPart(SavedGame.SEASON, season::write);
    }
}
