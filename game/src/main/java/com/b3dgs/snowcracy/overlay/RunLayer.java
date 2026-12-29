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

import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Draws the runs: their lines, dashed behind the relief, arrows down and names.
 */
final class RunLayer
{
    // CHECKSTYLE OFF: MagicNumber (the shape of the lines, each read once beside what it does)

    /** An arrow to the right. */
    private static final Outline ARROW = Outline.of(6.5, 0, -3.5, -4.4, -1.2, 0, -3.5, 4.4);
    /** The places tried for the middle of a name, in shares of its run. */
    private static final double[] PLACES =
    {
        0.5, 0.36, 0.64, 0.26, 0.74, 0.18, 0.82, 0.43, 0.57, 0.12, 0.88
    };
    /** The places tried for a smaller name. */
    private static final double[] SMALL_PLACES =
    {
        0.5, 0.3, 0.7, 0.2, 0.8
    };

    /** What it is drawn with. */
    private final Sheet sheet;
    /** The runs with their lines, the easiest first. */
    private final List<Item> items = new ArrayList<>();

    /**
     * Create the layer.
     * 
     * @param sheet What it is drawn with.
     */
    RunLayer(Sheet sheet)
    {
        super();
        this.sheet = sheet;
        sheet.resort().runs().forEach(run -> items.add(new Item(run, createRoute(run.path()))));
        items.sort(Comparator.comparing(item -> item.run.grade()));
    }

    /**
     * Draw the lines.
     */
    void drawLines()
    {
        items.forEach(item -> drawParts(item, true));
        items.forEach(item -> drawParts(item, false));
    }

    /**
     * Draw the arrows, one or two for a run.
     */
    void drawArrows()
    {
        final double unit = sheet.unit();
        for (final Item item : items)
        {
            final double length = item.route.getLength();
            if (length > 330 * unit)
            {
                drawArrow(item, 0.22 * length);
                drawArrow(item, 0.78 * length);
            }
            else if (length >= 90 * unit)
            {
                drawArrow(item, 0.8 * length);
            }
        }
    }

    /**
     * Write the names, the longest runs first.
     */
    void drawNames()
    {
        final Comparator<Item> length = Comparator.comparingDouble(item -> item.run.profile().length());
        final List<Item> longest = new ArrayList<>(items);
        longest.sort(length.reversed());
        for (final Item item : longest)
        {
            final OutlineFont font = sheet.fonts().italic();
            final String name = sheet.words().get(item.run.name());
            final int color = getNameColor(item.run.grade());
            if (!new LineLabel(sheet, font, color, 5.5).write(item.route, name, 12.5, PLACES))
            {
                new LineLabel(sheet, font, color, 5).write(item.route, name, 10.5, SMALL_PLACES);
            }
        }
    }

    /**
     * Get the color of the names of a grade, darker than its lines.
     * 
     * @param grade The grade.
     * @return The color.
     */
    private static int getNameColor(Grade grade)
    {
        if (grade == Grade.BLACK)
        {
            return Sheet.BLACK;
        }
        int color = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8)
        {
            color = color << 8 | (int) ((grade.getColor() >> shift & 0xFF) * 0.7);
        }
        return color;
    }

    /**
     * Get the line of a run on the picture.
     * 
     * @param path Its points.
     * @return The line.
     */
    private Route createRoute(Path path)
    {
        final double[] xs = new double[path.size()];
        final double[] ys = new double[path.size()];
        final boolean[] visible = new boolean[path.size()];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = sheet.getX(path.getX(i), path.getY(i));
            ys[i] = sheet.getY(path.getX(i), path.getY(i));
            visible[i] = sheet.panorama().isVisible(path.getX(i) / Terrain.SIZE, path.getY(i) / Terrain.SIZE);
        }
        return new Route(xs, ys, visible);
    }

    /**
     * Draw the parts of a run seen, then those behind the relief, in their order.
     * 
     * @param item The run.
     * @param edge <code>true</code> to draw what is around the line, <code>false</code> to draw the line.
     */
    private void drawParts(Item item, boolean edge)
    {
        final Route route = item.route;
        int start = 0;
        while (start < route.size() - 1)
        {
            final boolean visible = route.isVisible(start + 1);
            int end = start + 1;
            while (end < route.size() - 1 && route.isVisible(end + 1) == visible)
            {
                end++;
            }
            final double unit = sheet.unit();
            if (edge)
            {
                sheet.pen().draw(route.getPart(start, end),
                                 Placement.NONE,
                                 4.4 * unit,
                                 visible ? 0xBEFFFFFF : 0x46FFFFFF);
            }
            else if (visible)
            {
                sheet.pen().draw(route.getPart(start, end), Placement.NONE, 2.3 * unit, item.run.grade().getColor());
            }
            else
            {
                sheet.pen().draw(route.getDashes(start, end, 3.4 * unit, 5.6 * unit),
                                 Placement.NONE,
                                 1.8 * unit,
                                 item.run.grade().getColor() & 0x78FFFFFF);
            }
            start = end;
        }
    }

    /**
     * Draw an arrow on a run, where it is seen.
     * 
     * @param item The run.
     * @param distance The distance from its top, in pixels.
     */
    private void drawArrow(Item item, double distance)
    {
        final Route.Mark mark = item.route.getMark(distance);
        if (mark.visible())
        {
            final Placement placement = Placement.turned(mark.x(), mark.y(), sheet.unit(), mark.angle());
            sheet.pen().draw(ARROW, placement, 1.6 * sheet.unit(), Sheet.WHITE);
            sheet.pen().fill(ARROW, placement, item.run.grade().getColor());
        }
    }

    /**
     * A run with its line.
     * 
     * @param run The run.
     * @param route Its line on the picture.
     */
    private record Item(Run run, Route route)
    {
        // Values only.
    }
}
