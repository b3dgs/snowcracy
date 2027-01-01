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
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * What the map tells of the state of the lifts and of the runs: how far the works are,
 * the gauges of the lifts, and the badges of the runs.
 */
public final class MapGauges
{
    /** How far the works are, and the life left of the lifts. */
    private final WorkMarks works = new WorkMarks();
    /** The snow of the runs, and how much they need the groomers. */
    private final RunBadges runs = new RunBadges();
    /** The snow of the day, <code>null</code> until it is known. */
    private SnowDay snow;
    /** The hour to show. */
    private int hour;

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
        works.show(resort, operation, view);
        if (snow != null)
        {
            runs.show(resort, operation, snow, hour, view);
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
}
