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
package com.b3dgs.snowcracy.overlay;

import java.util.List;

import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Draws the snow cannons: a pearl for each one that can be seen, and a symbol for each line of them.
 */
final class CannonLayer
{
    // CHECKSTYLE OFF: MagicNumber (the sizes of the marks, each read once beside what it does)

    /** The mark of a cannon. */
    private static final Outline PEARL = Outline.circle(1.9);
    /** The size of the symbol. */
    private static final double SYMBOL_SIZE = 0.95;
    /** The space around a symbol, in units. */
    private static final double SPACE = 8.5;

    /** What it is drawn with. */
    private final Sheet sheet;
    /** Draws the symbols. */
    private final CannonSymbol crystal;

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    CannonLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        crystal = new CannonSymbol(sheet.pen());
    }

    /**
     * Draw the cannons.
     */
    void draw()
    {
        sheet.resort().cannons().forEach(line -> line.getPlaces().forEach(this::drawPearl));
        for (final CannonLine line : sheet.resort().cannons())
        {
            drawSymbol(line.getPlaces());
        }
    }

    /**
     * Draw a cannon.
     * 
     * @param place Its place.
     */
    private void drawPearl(GroundPoint place)
    {
        if (isVisible(place))
        {
            final Placement placement = getPlacement(place, 1);
            sheet.pen().draw(PEARL, placement, 1.8 * sheet.unit(), Sheet.WHITE);
            sheet.pen().fill(PEARL, placement, CannonSymbol.COLOR);
        }
    }

    /**
     * Draw the symbol of a line of cannons on the free one the nearest to its middle.
     * 
     * @param places The places of the cannons.
     */
    private void drawSymbol(List<GroundPoint> places)
    {
        for (int i = 0; i < places.size(); i++)
        {
            // From the middle, one after and one before in turn.
            final int step = i % 2 == 0 ? -i / 2 : i / 2 + 1;
            final GroundPoint place = places.get(Math.floorMod(places.size() / 2 + step, places.size()));
            final Placement placement = getPlacement(place, SYMBOL_SIZE);
            final Box box = Box.around(placement.x(), placement.y(), SPACE * sheet.unit());
            if (isVisible(place) && sheet.room().isFree(box))
            {
                sheet.room().take(box);
                crystal.draw(placement);
                break;
            }
        }
    }

    /**
     * Tell whether a place can be seen.
     * 
     * @param place The place.
     * @return <code>false</code> if the mountain hides it.
     */
    private boolean isVisible(GroundPoint place)
    {
        return sheet.panorama().isVisible(place.x() / Terrain.SIZE, place.y() / Terrain.SIZE);
    }

    /**
     * Place a mark.
     * 
     * @param place Its place on the ground.
     * @param size Its size.
     * @return The placement.
     */
    private Placement getPlacement(GroundPoint place, double size)
    {
        return Placement.at(sheet.getX(place.x(), place.y()), sheet.getY(place.x(), place.y()), size * sheet.unit());
    }
}
