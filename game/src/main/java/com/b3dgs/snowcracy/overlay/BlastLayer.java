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

import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Station;

/**
 * Draws the blasting lines: a thin orange cable, its few pylons, a spot where each charge is dropped, and a sign.
 */
final class BlastLayer
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the lines, each read once beside what it does)

    /** A pylon, on its foot. */
    private static final Outline PYLON = Outline.line(-2, 0, 0, -6.5, 2, 0);
    /** The head of a pylon. */
    private static final Outline HEAD = Outline.line(-2.4, -6.5, 2.4, -6.5);
    /** Where a charge is dropped. */
    private static final Outline SPOT = Outline.circle(1.9);
    /** The places tried for the sign, in shares of the cable. */
    private static final double[] SIGNS =
    {
        0.5, 0.35, 0.65, 0.2, 0.8, 0.05, 0.95
    };

    /** What it is drawn with. */
    private final Sheet sheet;
    /** The lines. */
    private final List<BlastLine> lines;

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    BlastLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        lines = sheet.resort().blasts();
    }

    /**
     * Draw the cables, where the charges are dropped and the pylons.
     */
    void drawLines()
    {
        final double unit = sheet.unit();
        for (final BlastLine line : lines)
        {
            final Outline cable = sheet.getRoute(line.getPylons()).getLine();
            sheet.pen().draw(cable, Placement.NONE, 3 * unit, 0xBEFFFFFF);
            sheet.pen().draw(cable, Placement.NONE, 1.1 * unit, BlastLine.COLOR);
            for (final Station drop : line.drops())
            {
                final Placement place = Placement.at(sheet.getX(drop.x(), drop.y()),
                                                     sheet.getY(drop.x(), drop.y()),
                                                     unit);
                sheet.pen().draw(SPOT, place, 1.6 * unit, Sheet.WHITE);
                sheet.pen().fill(SPOT, place, BlastLine.COLOR);
            }
            for (final GroundPoint pylon : line.getPylons())
            {
                // The cable goes over its head, which is drawn as if the pylon stood behind it.
                final Placement place = Placement.at(sheet.getX(pylon.x(), pylon.y()),
                                                     sheet.getY(pylon.x(), pylon.y()) + 3 * unit,
                                                     unit);
                sheet.pen().draw(PYLON, place, 2.6 * unit, Sheet.WHITE);
                sheet.pen().draw(PYLON, place, 1 * unit, Sheet.BLACK);
                sheet.pen().draw(HEAD, place, 1 * unit, Sheet.BLACK);
            }
        }
    }

    /**
     * Draw the signs, where there is room for them.
     */
    void drawSigns()
    {
        final double reach = BlastSymbol.REACH * sheet.unit();
        for (final BlastLine line : lines)
        {
            final Route route = sheet.getRoute(line.getPylons());
            for (final double share : SIGNS)
            {
                final Route.Mark mark = route.getMark(share * route.getLength());
                // Beside the cable, not on the places of the charges.
                final double y = mark.y() - 1.4 * reach;
                final Box box = Box.around(mark.x(), y, reach);
                if (sheet.room().isFree(box))
                {
                    BlastSymbol.draw(sheet.pen(), Placement.at(mark.x(), y, sheet.unit()));
                    sheet.room().take(box);
                    break;
                }
            }
        }
    }
}
