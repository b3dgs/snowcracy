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
 * A run on the plan. Its ends are nodes: the cell of a station, or the number of a junction.
 * 
 * @param level The level.
 * @param start The top.
 * @param end The bottom.
 * @param line The line.
 * @param cells The cells, from top to bottom.
 */
record RunPlan(RunLevel level, End start, End end, RunLine line, List<Integer> cells)
{
    /**
     * An end of a run.
     * 
     * @param node The node.
     * @param run The run it leaves or meets there, {@link RunEnd#NONE} at a station.
     */
    record End(int node, int run)
    {
        // Values only.
    }
}
