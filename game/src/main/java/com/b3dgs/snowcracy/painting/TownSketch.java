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
package com.b3dgs.snowcracy.painting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.snowcracy.painting.TownItem.Kind;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Building;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * The buildings that can be seen on a picture with the trees beside them, measured once: the town is then painted again
 * at any size without the ground.
 * 
 * @param items What there is to paint, from far to near.
 * @param seed The seed of the area.
 * @param sun The side of the sun, 1 on the right, -1 on the left.
 * @param zoom The size of the picture against the whole one.
 */
record TownSketch(List<TownItem> items, long seed, int sun, double zoom)
{
    // CHECKSTYLE OFF: MagicNumber (the trees beside the chalets, each read once beside what it does)

    /** The pixels of the drawing of a building of size 1. */
    private static final double DRAWN = 265;

    /**
     * Create the sketch.
     */
    TownSketch
    {
        items = List.copyOf(items);
    }

    /**
     * Measure the buildings of a resort.
     * 
     * @param terrain The ground.
     * @param view The view.
     * @param chosen Tells which buildings to measure.
     * @param resort The resort.
     * @return The sketch.
     */
    static TownSketch of(Terrain terrain, Panorama view, Predicate<Building> chosen, Resort resort)
    {
        final boolean trees = terrain.getSettings().trees() > 0;
        final List<TownItem> items = new ArrayList<>();
        for (final Building building : resort.town().buildings())
        {
            final double u = building.x() / Terrain.SIZE;
            final double v = building.y() / Terrain.SIZE;
            if (chosen.test(building) && view.isVisible(u, v))
            {
                final TownItem item = new TownItem(Kind.valueOf(building.kind().name()),
                                                   view.getX(u, v),
                                                   view.getY(u, v),
                                                   building.size() * view.getScale(v) / DRAWN,
                                                   building.shape(),
                                                   building.look(),
                                                   terrain.getAltitude(u, v),
                                                   building.beds());
                items.add(item);
                if (trees && item.kind() == Kind.CHALET)
                {
                    addTree(items, item, view.getSize());
                }
            }
        }
        items.sort(Comparator.comparingDouble(TownItem::y));
        return new TownSketch(items, terrain.getSettings().getGroundSeed(), terrain.getSun().getSide(), view.getZoom());
    }

    /**
     * Add a tree beside some of the chalets, a little behind them. It depends on the chalet only, so that it stays when
     * others come.
     * 
     * @param items The items to complete.
     * @param item The chalet.
     * @param size The size of the marks on the view.
     */
    private static void addTree(List<TownItem> items, TownItem item, double size)
    {
        final RandomSource random = new RandomSource((long) (item.shape() * Integer.MAX_VALUE));
        if (random.nextDouble() < 0.55)
        {
            final int side = random.nextDouble() < 0.5 ? 1 : -1;
            items.add(new TownItem(Kind.TREE,
                                   item.x() + side * (9 + 4 * random.nextDouble()) * size,
                                   item.y() - (1 + 3 * random.nextDouble()) * size,
                                   (0.8 + 0.6 * random.nextDouble()) * size,
                                   random.nextDouble(),
                                   0,
                                   item.altitude(),
                                   item.beds()));
        }
    }

    /**
     * Get what is there with some beds.
     * 
     * @param beds The beds of the town.
     * @return The items, from far to near.
     */
    List<TownItem> get(int beds)
    {
        final List<TownItem> there = new ArrayList<>();
        for (final TownItem item : items)
        {
            if (item.beds() <= beds)
            {
                there.add(item);
            }
        }
        return there;
    }

    /**
     * Get the same town on a part of the picture, without what cannot be seen on it.
     * 
     * @param area The part.
     * @return The town of the part.
     */
    TownSketch cut(Area area)
    {
        final List<TownItem> kept = new ArrayList<>();
        for (final TownItem item : items)
        {
            if (Area.around(item).isOver(area))
            {
                kept.add(item.move(-area.left(), -area.top()));
            }
        }
        return new TownSketch(kept, seed, sun, zoom);
    }

    /**
     * Get the part of a picture where something can be painted.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @return The part, <code>null</code> if nothing is.
     */
    Area getArea(int width, int height)
    {
        Area area = null;
        for (final TownItem item : items)
        {
            final Area around = Area.around(item);
            area = area == null ? around : area.join(around);
        }
        return area == null ? null : area.cut(width, height);
    }
}
