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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.snowcracy.resort.NordicTrail;

/**
 * Draws the cross-country ski trails: a dark green line with the white of the snow between its two tracks, their signs
 * and their names.
 */
final class NordicLayer
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the lines, each read once beside what it does)

    /** The width of a trail, in units. */
    static final double WIDTH = 3.2;
    /** The width of the white between its tracks, in units. */
    static final double SNOW = 1;
    /** The color of the names. */
    private static final int NAME = 0xFF004D33;
    /** The places tried for the sign, in shares of a part. */
    private static final double[] SIGNS =
    {
        0.04, 0.12, 0.88, 0.25, 0.75, 0.4, 0.6, 0.5
    };
    /** The places tried for the middle of a name, in shares of a part. */
    private static final double[] PLACES =
    {
        0.5, 0.36, 0.64, 0.26, 0.74, 0.18, 0.82
    };

    /** What it is drawn with. */
    private final Sheet sheet;
    /** The lines of the trails, in the order of the resort. */
    private final List<Route> routes = new ArrayList<>();

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    NordicLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        sheet.resort().trails().forEach(trail -> routes.add(sheet.getRoute(trail.path())));
    }

    /**
     * Draw the lines, the light around all of them first.
     */
    void drawLines()
    {
        routes.forEach(route -> drawParts(route, true));
        routes.forEach(route -> drawParts(route, false));
    }

    /**
     * Draw the signs.
     */
    void drawSigns()
    {
        for (final Route route : routes)
        {
            final int repeats = sheet.getRepeats(route.getLength(), 320);
            for (int i = 0; i < repeats; i++)
            {
                drawSign(route, i, repeats);
            }
        }
    }

    /**
     * Draw a sign where there is room for it.
     * 
     * @param route The line.
     * @param part The part of the line.
     * @param parts The count of parts.
     */
    private void drawSign(Route route, int part, int parts)
    {
        final double reach = NordicSymbol.REACH * sheet.unit();
        for (final double place : SIGNS)
        {
            final Route.Mark mark = route.getMark((part + place) / parts * route.getLength());
            final Box box = Box.around(mark.x(), mark.y(), reach);
            if (mark.visible() && sheet.room().isFree(box))
            {
                NordicSymbol.draw(sheet.pen(), Placement.at(mark.x(), mark.y(), sheet.unit()));
                sheet.room().take(box);
                break;
            }
        }
    }

    /**
     * Draw the names.
     */
    void drawNames()
    {
        final LineLabel label = new LineLabel(sheet, sheet.fonts().italic(), NAME, 5.5);
        for (int i = 0; i < routes.size(); i++)
        {
            final Route route = routes.get(i);
            final NordicTrail trail = sheet.resort().trails().get(i);
            final String name = sheet.words().get(trail.name());
            final int repeats = sheet.getRepeats(route.getLength(), 800);
            for (int j = 0; j < repeats; j++)
            {
                label.write(route, name, 11.5, RunLayer.getPlaces(PLACES, j, repeats));
            }
        }
    }

    /**
     * Draw the parts of a line: dashes where the mountain hides it.
     * 
     * @param route The line.
     * @param edge Whether to draw the light around it, not the line.
     */
    private void drawParts(Route route, boolean edge)
    {
        final double unit = sheet.unit();
        int start = 0;
        while (start < route.size() - 1)
        {
            final boolean visible = route.isVisible(start + 1);
            int end = start + 1;
            while (end < route.size() - 1 && route.isVisible(end + 1) == visible)
            {
                end++;
            }
            if (edge)
            {
                sheet.pen().draw(route.getPart(start, end),
                                 Placement.NONE,
                                 (WIDTH + 2) * unit,
                                 visible ? 0xBEFFFFFF : 0x46FFFFFF);
            }
            else if (visible)
            {
                sheet.pen().draw(route.getPart(start, end), Placement.NONE, WIDTH * unit, NordicTrail.COLOR);
                sheet.pen().draw(route.getPart(start, end), Placement.NONE, SNOW * unit, Sheet.WHITE);
            }
            else
            {
                sheet.pen().draw(route.getDashes(start, end, 3.4 * unit, 5.6 * unit),
                                 Placement.NONE,
                                 1.8 * unit,
                                 NordicTrail.COLOR & 0x78FFFFFF);
            }
            start = end;
        }
    }
}
