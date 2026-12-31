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
package com.b3dgs.snowcracy.road;

/**
 * What the road has to bring up on a morning, and what the resort has for it.
 * 
 * @param state The state of the road.
 * @param day The people who want to come for the day.
 * @param arriving The people who come to stay.
 * @param guests Those who stay already.
 * @param parked The visitors whose cars the town takes.
 * @param far Those of them who are too far from the lifts to walk.
 * @param coaches The visitors the bus station takes.
 * @param low Whether a lift leaves from the town.
 * @param heights Whether a lift can be reached on foot from the car park on the heights.
 */
public record Morning(RoadState state,
                      double day,
                      double arriving,
                      double guests,
                      int parked,
                      int far,
                      int coaches,
                      boolean low,
                      boolean heights)
{
    // Values only.
}
