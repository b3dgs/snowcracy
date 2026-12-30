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
package com.b3dgs.snowcracy.townview;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownGround;
import com.b3dgs.snowcracy.town.TownPlan;

/**
 * What stands on the ground of the town, the farthest first. A building on several cells is cut in upright strips of
 * half a cell, each at the depth of its nearest cell, so that it hides what is behind it and nothing else.
 */
final class TownScenery
{
    /** The strip of what is drawn whole. */
    static final int WHOLE = -1;

    /** What stands there. */
    private final List<Item> items = new ArrayList<>();

    /**
     * Sort what stands in a town.
     * 
     * @param town The town.
     */
    TownScenery(TownEditor town)
    {
        super();
        final TownPlan plan = town.getPlan();
        for (int depth = 1 - TownGround.SIZE; depth < TownGround.SIZE; depth++)
        {
            for (int tx = Math.max(0, depth); tx < Math.min(TownGround.SIZE, TownGround.SIZE + depth); tx++)
            {
                final int ty = tx - depth;
                final Structure structure = plan.getStructure(tx, ty);
                if (structure != null)
                {
                    add(structure, tx, ty, !town.isBuilt(structure));
                }
                else if (plan.isFree(tx, ty) && town.getGround().getNature(tx, ty) > 0)
                {
                    items.add(new Item(TownPictures.getNature(town.getGround().getNature(tx, ty)),
                                       WHOLE,
                                       tx + ty,
                                       tx + 1 - ty,
                                       false));
                }
            }
        }
    }

    /**
     * Add the strips of a building whose nearest cell is this one.
     * 
     * @param structure The building.
     * @param tx The column of the cell.
     * @param ty Its row.
     * @param planned Whether the building is only planned.
     */
    private void add(Structure structure, int tx, int ty, boolean planned)
    {
        final int last = structure.tx() + structure.type().getWidth() - 1;
        if (ty == structure.ty())
        {
            items.add(createStrip(structure, tx - structure.tx(), planned));
        }
        if (tx == last)
        {
            items.add(createStrip(structure, structure.type().getWidth() + ty - structure.ty(), planned));
        }
    }

    /**
     * Create a strip of a building.
     * 
     * @param structure The building.
     * @param strip The index of the strip, from the left.
     * @param planned Whether the building is only planned.
     * @return The strip.
     */
    static Item createStrip(Structure structure, int strip, boolean planned)
    {
        return new Item(structure.type().ordinal(),
                        strip,
                        structure.tx() + structure.ty() + strip,
                        structure.tx() + structure.type().getWidth() - structure.ty(),
                        planned);
    }

    /**
     * Get what stands in the town.
     * 
     * @return The strips, the farthest first.
     */
    List<Item> getItems()
    {
        return items;
    }

    /**
     * Something that is drawn at once.
     * 
     * @param thing The index of its picture.
     * @param strip The index of the strip of the picture, {@link TownScenery#WHOLE} for all of it.
     * @param across The place of its left side, in half cells.
     * @param down The place of its foot, in half cells.
     * @param planned Whether it is only planned.
     */
    record Item(int thing, int strip, int across, int down, boolean planned)
    {
        // Values only.
    }
}
