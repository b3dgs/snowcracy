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
package com.b3dgs.snowcracy.planning;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.visitors.Crowding;
import com.b3dgs.snowcracy.visitors.DayCrowding;
import com.b3dgs.snowcracy.visitors.Traffic;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * What the map tells of the state of the lifts and of the runs: how far the works are,
 * the gauges of the lifts, the badges of the runs and the riders of the snowpark.
 */
public final class MapGauges
{
    /** The size of the riders of the snowpark, in units of the map. */
    private static final double SIZE = 12;
    /** The size of the part around them, and of the edge around it, in units of the map. */
    private static final double BORDER = 1;
    /** The color of this part. */
    private static final int GROUND = 0xFFFFFFFF;
    /** The color of this edge. */
    private static final int EDGE = 0xFF14161E;

    /** How far the works are, and the life left of the lifts. */
    private final WorkMarks works = new WorkMarks();
    /** The snow of the runs, and how much they need the groomers. */
    private final RunBadges runs = new RunBadges();
    /** The snow of the day, <code>null</code> until it is known. */
    private SnowDay snow;
    /** The hour to show. */
    private int hour;
    /** Where the skiers are, <code>null</code> when there is nobody. */
    private DayCrowding crowding;

    /**
     * Create without gauges.
     */
    MapGauges()
    {
        super();
    }

    /**
     * Set the snow the next gauges show.
     * 
     * @param day The snow of the day.
     * @param shown The hour to show.
     */
    public void setSnow(SnowDay day, int shown)
    {
        snow = day;
        hour = shown;
    }

    /**
     * Set the skiers the next gauges show.
     * 
     * @param traffic Where the skiers are, <code>null</code> when there is nobody.
     */
    public void setTraffic(Traffic traffic)
    {
        crowding = traffic == null ? null : traffic.getCrowding();
    }

    /**
     * Forget the gauges.
     */
    void clear()
    {
        works.clear();
        runs.clear();
    }

    /**
     * Set the works, the gauges of the lifts that are built and the badges of the open runs.
     * 
     * @param resort The resort.
     * @param operation What is open, and the state of the lifts and of the runs.
     * @param view The view of the map.
     */
    void show(Resort resort, Operation operation, MapView view)
    {
        works.show(resort, operation, crowding, view);
        if (snow != null)
        {
            runs.show(resort, operation, snow, hour, crowding, view);
        }
    }

    /**
     * Draw the dashes on what is left to build.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param left The left of the picture on the display.
     * @param top The top of the picture on the display.
     * @param scale The size of a pixel of the picture on the display.
     * @param unit The size of a unit of the map on the display.
     */
    void drawLines(CommandBuffer commands, Shapes shapes, double left, double top, double scale, double unit)
    {
        works.drawLines(commands, shapes, left, top, scale, unit);
    }

    /**
     * Draw the gauges, the bars of the works over them.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param left The left of the picture on the display.
     * @param top The top of the picture on the display.
     * @param scale The size of a pixel of the picture on the display.
     * @param unit The size of a unit of the map on the display.
     */
    void drawBars(CommandBuffer commands, Shapes shapes, double left, double top, double scale, double unit)
    {
        runs.draw(commands, shapes, left, top, scale, unit);
        works.drawBars(commands, shapes, left, top, scale, unit);
    }

    /**
     * Draw the riders of the snowpark, while it has some.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param x The middle of the sign of the snowpark on the display.
     * @param y The bottom of this sign on the display.
     * @param unit The size of a unit of the map on the display.
     */
    void drawPark(CommandBuffer commands, Shapes shapes, double x, double y, double unit)
    {
        if (crowding != null && crowding.isParkOpen() && crowding.getPark() != Crowding.NONE)
        {
            final double border = Math.max(1, Math.rint(BORDER * unit));
            final double size = Math.rint(SIZE * unit);
            final double left = Math.rint(x - size / 2);
            final double top = Math.rint(y) + 2 * border;
            fillAround(commands, shapes.color(EDGE), left, top, size, 2 * border);
            fillAround(commands, shapes.color(GROUND), left, top, size, border);
            CrowdSign.draw(commands, shapes, crowding.getPark(), left, top, size);
        }
    }

    /**
     * Fill a square and what is around it.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param left The left of the square.
     * @param top Its top.
     * @param size Its size.
     * @param around The size of what is around.
     */
    private static void fillAround(CommandBuffer commands,
                                   Shapes shapes,
                                   double left,
                                   double top,
                                   double size,
                                   double around)
    {
        shapes.fillRectangle(commands,
                             (float) (left - around),
                             (float) (top - around),
                             (float) (size + 2 * around),
                             (float) (size + 2 * around));
    }
}
