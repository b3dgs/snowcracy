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

import java.util.ArrayList;
import java.util.List;

/**
 * A building in the town.
 * 
 * @param type Its type.
 * @param tx Its first column.
 * @param ty Its first row.
 */
public record Structure(StructureType type, int tx, int ty)
{
    /**
     * Get the cells it takes.
     * 
     * @return The cells, row after row.
     */
    List<Cell> getCells()
    {
        final List<Cell> cells = new ArrayList<>();
        final int width = type.getWidth();
        for (int i = 0; i < width * type.getHeight(); i++)
        {
            cells.add(new Cell(tx + i % width, ty + i / width));
        }
        return cells;
    }
}
