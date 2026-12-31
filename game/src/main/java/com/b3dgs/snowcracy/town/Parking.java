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
package com.b3dgs.snowcracy.town;

import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Where the visitors who come for a day arrive in the town.
 * 
 * @param places The visitors whose cars the town takes.
 * @param far Those of them who are too far from the lifts to walk.
 * @param coaches The visitors its bus stations take.
 */
public record Parking(int places, int far, int coaches)
{
    /**
     * Count the car parks and the bus stations that are built.
     * 
     * @param town The town.
     * @param walk The longest walk to the lifts, in cells.
     * @return What the town takes.
     */
    public static Parking of(TownEditor town, double walk)
    {
        final TownPlan plan = town.getPlan();
        int places = 0;
        int far = 0;
        int coaches = 0;
        for (final Structure structure : plan.getStructures())
        {
            if (structure.type().getService() == Service.PLACES && town.isBuilt(structure))
            {
                final int capacity = town.getRules().buildings().get(structure.type()).capacity();
                if (structure.type() == StructureType.BUS_STATION)
                {
                    coaches += capacity;
                }
                else
                {
                    places += capacity;
                    far += getWalk(plan, structure) > walk ? capacity : 0;
                }
            }
        }
        return new Parking(places, far, coaches);
    }

    /**
     * Get the walk from a building to the lifts.
     * 
     * @param plan The town.
     * @param structure The building.
     * @return The distance, in cells, 0 if the town has no lift.
     */
    public static double getWalk(TownPlan plan, Structure structure)
    {
        for (final Structure lifts : plan.getStructures())
        {
            if (lifts.type() == StructureType.LIFT_STATION)
            {
                return Maths.length(getMiddle(structure.tx(), structure.type().getWidth())
                                    - getMiddle(lifts.tx(), lifts.type().getWidth()),
                                    getMiddle(structure.ty(), structure.type().getHeight())
                                                                                      - getMiddle(lifts.ty(),
                                                                                                  lifts.type()
                                                                                                       .getHeight()));
            }
        }
        return 0;
    }

    /**
     * Get the middle of a side of a building.
     * 
     * @param first The first cell of the side.
     * @param length Its length, in cells.
     * @return The middle, in cells.
     */
    private static double getMiddle(int first, int length)
    {
        return first + length / 2.0;
    }
}
