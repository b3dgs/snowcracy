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

import com.b3dgs.snowcracy.construction.Progress;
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
    /** The cells where a building is near a street. */
    private static final int AROUND = 5;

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
                    add(structure, tx, ty, getShare(town, structure));
                }
                else if (hasLamp(town, tx, ty))
                {
                    items.add(new Item(TownPictures.getLamp(plan.isRoad(tx, ty + 1)),
                                       WHOLE,
                                       tx + ty,
                                       tx + 1 - ty,
                                       depth,
                                       1));
                }
                else if (plan.isFree(tx, ty) && town.getGround().getNature(tx, ty) > 0)
                {
                    items.add(new Item(TownPictures.getNature(town.getGround().getNature(tx, ty)),
                                       WHOLE,
                                       tx + ty,
                                       tx + 1 - ty,
                                       depth,
                                       1));
                }
            }
        }
    }

    /**
     * Get the part of a building that is built.
     * 
     * @param town The town.
     * @param structure The building.
     * @return From 0 to 1.
     */
    private static double getShare(TownEditor town, Structure structure)
    {
        final Progress progress = town.getProgress(structure);
        return progress == null ? 1 : progress.getShare();
    }

    /**
     * Tell whether a street has a lamp: one cell out of two, where it goes straight on near a building.
     * 
     * @param town The town.
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if it has.
     */
    private static boolean hasLamp(TownEditor town, int tx, int ty)
    {
        final TownPlan plan = town.getPlan();
        if (!plan.isRoad(tx, ty) || !town.isRoadBuilt(tx, ty) || (tx + ty) % 2 != 0)
        {
            return false;
        }
        final int along = count(plan, tx - 1, ty, tx + 1, ty);
        final int across = count(plan, tx, ty - 1, tx, ty + 1);
        return Math.max(along, across) == 2 && Math.min(along, across) == 0 && isNear(plan, tx, ty);
    }

    /**
     * Count the streets on both sides of a cell.
     * 
     * @param plan The town.
     * @param beforeX The column of the cell before it.
     * @param beforeY The row of the cell before it.
     * @param afterX The column of the cell after it.
     * @param afterY The row of the cell after it.
     * @return From 0 to 2.
     */
    private static int count(TownPlan plan, int beforeX, int beforeY, int afterX, int afterY)
    {
        return (plan.isRoad(beforeX, beforeY) ? 1 : 0) + (plan.isRoad(afterX, afterY) ? 1 : 0);
    }

    /**
     * Tell whether a building is near.
     * 
     * @param plan The town.
     * @param tx The column.
     * @param ty The row.
     * @return <code>true</code> if there is one.
     */
    private static boolean isNear(TownPlan plan, int tx, int ty)
    {
        for (int i = 0; i < AROUND * AROUND; i++)
        {
            if (plan.getStructure(tx + i % AROUND - AROUND / 2, ty + i / AROUND - AROUND / 2) != null)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Add the strips of a building whose nearest cell is this one.
     * 
     * @param structure The building.
     * @param tx The column of the cell.
     * @param ty Its row.
     * @param share The part of the building that is built, from 0 to 1.
     */
    private void add(Structure structure, int tx, int ty, double share)
    {
        final int last = structure.tx() + structure.type().getWidth() - 1;
        if (ty == structure.ty())
        {
            items.add(createStrip(structure, tx - structure.tx(), share));
        }
        if (tx == last)
        {
            items.add(createStrip(structure, structure.type().getWidth() + ty - structure.ty(), share));
        }
    }

    /**
     * Create a strip of a building.
     * 
     * @param structure The building.
     * @param strip The index of the strip, from the left.
     * @param share The part of the building that is built, from 0 to 1.
     * @return The strip.
     */
    static Item createStrip(Structure structure, int strip, double share)
    {
        final int width = structure.type().getWidth();
        return new Item(structure.type().ordinal(),
                        strip,
                        structure.tx() + structure.ty() + strip,
                        structure.tx() + width - structure.ty(),
                        structure.tx() - structure.ty() + (strip < width ? strip : 2 * width - 1 - strip),
                        share);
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
     * @param depth The depth of its cell, the farthest first.
     * @param share The part of it that is built, from 0 to 1.
     */
    record Item(int thing, int strip, int across, int down, int depth, double share)
    {
        // Values only.
    }
}
