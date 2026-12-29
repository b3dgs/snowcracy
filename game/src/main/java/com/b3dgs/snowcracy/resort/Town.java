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
package com.b3dgs.snowcracy.resort;

import java.util.List;

/**
 * What is built in the valley.
 * 
 * @param roads The roads.
 * @param streets The streets of the town.
 * @param buildings The buildings of the town and of the hamlets.
 */
public record Town(List<Path> roads, List<Path> streets, List<Building> buildings)
{
    /**
     * Create the town.
     */
    public Town
    {
        roads = List.copyOf(roads);
        streets = List.copyOf(streets);
        buildings = List.copyOf(buildings);
    }
}
