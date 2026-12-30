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

import java.util.List;

/**
 * A road the player draws.
 * 
 * @param cells All its cells, from the first to the last one, with those that already have a road.
 * @param cost What the new ones cost, in Flakes.
 * @param problem Why it cannot be planned.
 */
public record RoadDraft(List<Cell> cells, long cost, TownProblem problem)
{
    /**
     * Create the draft.
     */
    public RoadDraft
    {
        cells = List.copyOf(cells);
    }
}
