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
import java.util.Comparator;
import java.util.List;

import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.resort.LiftType;

/**
 * Draws the lifts: their cables, stations, symbols and names.
 */
final class LiftLayer
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the lines, each read once beside what it does)

    /** A station. */
    private static final Outline STATION = Outline.box(-4.2, -3.2, 4.2, 3.2);
    /** The pulley where a lift turns. */
    private static final Outline PULLEY = Outline.circle(2.4);
    /** The places tried for the symbol, in shares of the cable. */
    private static final double[] SYMBOL_PLACES =
    {
        0.42, 0.55, 0.3, 0.66
    };
    /** The places tried for the middle of the name, in shares of the cable. */
    private static final double[] NAME_PLACES =
    {
        0.7, 0.27, 0.6, 0.78, 0.2, 0.5
    };

    /** What it is drawn with. */
    private final Sheet sheet;
    /** Draws the symbols. */
    private final LiftSymbol symbol;
    /** The lifts. */
    private final List<Lift> lifts;

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    LiftLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        symbol = new LiftSymbol(sheet.pen());
        lifts = sheet.resort().lifts();
    }

    /**
     * Draw the cables.
     */
    void drawLines()
    {
        final double unit = sheet.unit();
        for (final Lift lift : lifts)
        {
            sheet.pen().draw(sheet.getRoute(lift).getLine(), Placement.NONE, 3.8 * unit, 0xC8FFFFFF);
        }
        for (final Lift lift : lifts)
        {
            if (lift.type().getFamily() == LiftFamily.CARPET)
            {
                final List<GroundPoint> line = sheet.resort().getLine(lift);
                final double length = line.get(0).getDistance(line.get(line.size() - 1));
                Tunnel.draw(sheet.pen(), sheet.getRoute(lift), length, unit);
            }
            else
            {
                sheet.pen().draw(sheet.getRoute(lift).getLine(),
                                 Placement.NONE,
                                 getWidth(lift.type()) * unit,
                                 Sheet.BLACK);
            }
        }
    }

    /**
     * Draw the stations, then the symbol of each kind of lift on its cable.
     */
    void drawStations()
    {
        final double unit = sheet.unit();
        for (final Lift lift : lifts)
        {
            final Route route = sheet.getRoute(lift);
            for (int i = 0; i < route.size(); i++)
            {
                final Placement placement = Placement.turned(route.getX(i),
                                                             route.getY(i),
                                                             unit,
                                                             route.getMark(0).angle());
                // A turn has no station: a pulley only.
                final boolean pulley = i > 0 && i < route.size() - 1 && !lift.hasMidStation();
                final Outline shape = pulley ? PULLEY : STATION;
                sheet.pen().draw(shape, placement, 2.2 * unit, Sheet.WHITE);
                sheet.pen().fill(shape, placement, Sheet.BLACK);
                sheet.room().take(Box.around(route.getX(i), route.getY(i), 6 * unit));
            }
        }
        for (final Lift lift : lifts)
        {
            // The gauge of the lift and its skiers go there.
            final Route route = sheet.getRoute(lift);
            final Route.Mark gauge = route.getMark(MapOverlay.GAUGE * route.getLength());
            sheet.room().take(Box.around(gauge.x(), gauge.y(), 13 * unit, 9 * unit));
        }
        for (final Lift lift : lifts)
        {
            if (sheet.getRoute(lift).getLength() >= 46 * unit)
            {
                drawSymbol(lift);
            }
        }
    }

    /**
     * Write the names, the longest lifts first.
     */
    void drawNames()
    {
        final LineLabel label = new LineLabel(sheet, sheet.fonts().bold(), Sheet.BLACK, 4.5);
        // Over the tunnel, not across it.
        final LineLabel over = new LineLabel(sheet, sheet.fonts().bold(), Sheet.BLACK, Tunnel.WIDTH / 2 + Tunnel.RAISE);
        final List<Lift> longest = new ArrayList<>(lifts);
        longest.sort(Comparator.comparingDouble(Lift::length).reversed());
        for (final Lift lift : longest)
        {
            final LineLabel written = lift.type().getFamily() == LiftFamily.CARPET ? over : label;
            final Route route = sheet.getRoute(lift);
            final String name = sheet.words().getUpper(lift.name());
            final int repeats = sheet.getRepeats(route.getLength(), 900);
            for (int i = 0; i < repeats; i++)
            {
                final double[] places = RunLayer.getPlaces(NAME_PLACES, i, repeats);
                if (!written.write(route, name, 10.5, places))
                {
                    written.write(route, name, 9.5, places);
                }
            }
        }
    }

    /**
     * Get the width of a cable.
     * 
     * @param type The kind of lift.
     * @return The width, in units.
     */
    private static double getWidth(LiftType type)
    {
        return switch (type.getFamily())
        {
            case CARPET, SURFACE -> 1.3;
            case CHAIR -> 1.9;
            case CABIN -> 2.4;
        };
    }

    /**
     * Draw the symbol of a lift at the first free place of its cable, or of each part of it where it is seen closer.
     * 
     * @param lift The lift.
     */
    private void drawSymbol(Lift lift)
    {
        final Route route = sheet.getRoute(lift);
        final int repeats = sheet.getRepeats(route.getLength(), 900);
        for (int i = 0; i < repeats; i++)
        {
            drawSymbol(lift, route, RunLayer.getPlaces(SYMBOL_PLACES, i, repeats));
        }
    }

    /**
     * Draw the symbol of a lift at the first free place.
     * 
     * @param lift The lift.
     * @param route Its cable.
     * @param places The places tried, in shares of the cable.
     */
    private void drawSymbol(Lift lift, Route route, double... places)
    {
        for (final double place : places)
        {
            final Route.Mark mark = route.getMark(place * route.getLength());
            final Box box = Box.around(mark.x(), mark.y(), 9 * sheet.unit());
            if (sheet.room().isFree(box))
            {
                symbol.draw(lift.type(), Placement.at(mark.x(), mark.y(), sheet.unit()));
                sheet.room().take(box);
                return;
            }
        }
    }
}
