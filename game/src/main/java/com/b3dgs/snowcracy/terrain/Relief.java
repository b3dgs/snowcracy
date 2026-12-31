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
package com.b3dgs.snowcracy.terrain;

import java.util.List;

import com.b3dgs.snowcracy.terrain.Massif.Summit;

/**
 * The shape of a mountain made by hand, before its erosion: what chance decides on the other ones. Heights are in
 * shares of the highest summit, and places in sides of the area.
 * 
 * @param seed The seed of the details: small ribs, rock bands, ranges behind.
 * @param rise The height of the highest summit over the valley, in meters.
 * @param ranges The height of the ranges behind, 1 for the usual one.
 * @param flowLeft Whether the river runs to the left.
 * @param foreground The height of the hills in front of the valley, in meters.
 * @param benches The number of benches of the face.
 * @param village The place of the village.
 * @param summits The summits from left to right, one hidden on each side of the area.
 * @param spurs The ridges that come down to the viewer.
 * @param valleys The side valleys.
 * @param cones The mountains before the crest.
 * @param shelves The high plains.
 * @param lakes The lakes.
 */
record Relief(long seed,
              double rise,
              double ranges,
              boolean flowLeft,
              double foreground,
              int benches,
              Spot village,
              List<Summit> summits,
              List<Spur> spurs,
              List<SideValley> valleys,
              List<Cone> cones,
              List<Shelf> shelves,
              List<Oval> lakes)
{
    /**
     * Get the summits in meters.
     * 
     * @return The summits.
     */
    Summit[] createSummits()
    {
        return summits.stream()
                      .map(summit -> new Summit(summit.u(), summit.v(), summit.height() * rise, summit.pass() * rise))
                      .toArray(Summit[]::new);
    }

    /**
     * Get the spurs in meters.
     * 
     * @return The spurs.
     */
    Spur[] createSpurs()
    {
        return spurs.stream().map(spur -> spur.scale(rise)).toArray(Spur[]::new);
    }

    /**
     * A place.
     * 
     * @param u From left to right.
     * @param v From front to back.
     */
    record Spot(double u, double v)
    {
        // Values only.
    }
}
