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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.operation.Need;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.visitors.Crowding;
import com.b3dgs.snowcracy.visitors.DayCrowding;
import com.b3dgs.snowcracy.weather.SnowDay;
import com.b3dgs.snowcracy.weather.SnowQuality;

/**
 * The badge in the middle of each open run: a sign for its snow, its skiers if any, and a gauge that fills as it needs
 * the groomers. Its edge takes the color of the gauge once the need is high.
 */
final class RunBadges
{
    /** The color of the ground of a badge. */
    private static final int GROUND = 0xFFFFFFFF;
    /** The color of the edge of a badge. */
    private static final int EDGE = 0xFF14161E;
    /** The color of the empty part of a gauge. */
    private static final int EMPTY = 0xFFC3CBD8;
    /** The colors of the gauge, from a low need to an urgent one. */
    private static final int[] NEEDS =
    {
        0xFF2E9E4F, 0xFFE8B800, 0xFFF08C00, 0xFFD01228
    };
    /** The size of the signs of the snow and of the skiers, and the height of the gauge, in units of the map. */
    private static final double SIZE = 12;
    /** The width of the gauge, in units of the map. */
    private static final double GAUGE = 6;
    /** The space between the signs and the gauge, in units of the map. */
    private static final double SPACE = 2;
    /** The size of the part around them, and of the edge around it, in units of the map. */
    private static final double BORDER = 1;
    /** The width of the lines of a sign, in units of the map. */
    private static final double LINE = 1.4;
    /** The reach of a sign around its middle, in units of the map. */
    private static final double REACH = 5.5;

    /** The badges. */
    private final List<Badge> badges = new ArrayList<>();

    /**
     * Create without badges.
     */
    RunBadges()
    {
        super();
    }

    /**
     * Forget the badges.
     */
    void clear()
    {
        badges.clear();
    }

    /**
     * Set the badges: those of the open runs.
     * 
     * @param resort The resort.
     * @param operation What is open, and the state of the runs.
     * @param snow The snow of the day.
     * @param hour The hour to show.
     * @param crowding Where the skiers are, <code>null</code> when there is nobody.
     * @param view The view of the map.
     */
    void show(Resort resort, Operation operation, SnowDay snow, int hour, DayCrowding crowding, MapView view)
    {
        clear();
        for (int i = 0; i < resort.runs().size(); i++)
        {
            if (operation.getRun(i) == Status.OPEN)
            {
                final Path path = resort.runs().get(i).path();
                final GroundPoint middle = path.getPoint(path.size() / 2);
                badges.add(new Badge(view.getX(middle),
                                     view.getY(middle),
                                     operation.getQuality(i, snow, hour),
                                     operation.getCare().getNeed(i, snow, hour),
                                     crowding == null ? Crowding.NONE : crowding.getRun(i),
                                     !resort.runs().get(i).grade().isRoute()));
            }
        }
    }

    /**
     * Draw the badges.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param left The left of the picture on the display.
     * @param top The top of the picture on the display.
     * @param scale The size of a pixel of the picture on the display.
     * @param unit The size of a unit of the map on the display.
     */
    void draw(CommandBuffer commands, Shapes shapes, double left, double top, double scale, double unit)
    {
        for (int i = 0; i < badges.size(); i++)
        {
            final Badge badge = badges.get(i);
            draw(commands, shapes, badge, left + badge.x * scale, top + badge.y * scale, unit);
        }
    }

    /**
     * Draw a badge.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param badge The badge.
     * @param x Its middle on the display.
     * @param y Its middle on the display.
     * @param unit The size of a unit of the map on the display.
     */
    private static void draw(CommandBuffer commands, Shapes shapes, Badge badge, double x, double y, double unit)
    {
        // Whole pixels keep the badge sharp.
        final double border = Math.max(1, Math.rint(BORDER * unit));
        final double size = Math.rint(SIZE * unit);
        final double gauge = Math.rint(GAUGE * unit);
        final double space = Math.rint(SPACE * unit);
        final double people = CrowdSign.getRoom(badge.crowding, size, space);
        final double width = size + people + (badge.groomed ? space + gauge : 0);
        final double left = Math.rint(x - width / 2);
        final double top = Math.rint(y - size / 2);
        final double edge = 2 * border;
        final int color = NEEDS[Need.of(badge.need).ordinal()];
        // The edge calls for the groomers from far away.
        final boolean calling = badge.groomed && Need.of(badge.need).compareTo(Need.HIGH) >= 0;
        shapes.color(calling ? color : EDGE);
        fill(commands, shapes, left - edge, top - edge, width + 2 * edge, size + 2 * edge);
        fill(commands, shapes.color(GROUND), left - border, top - border, width + edge, size + edge);
        shapes.width((float) (LINE * unit));
        SnowSign.draw(commands, shapes, badge.snow, left + size / 2, top + size / 2, REACH * unit);
        CrowdSign.draw(commands, shapes, badge.crowding, left + size + space, top, size);
        if (badge.groomed)
        {
            final double level = Math.rint(size * badge.need);
            final double start = left + width - gauge;
            final double full = top + size - level;
            fill(commands, shapes.color(EMPTY), start, top, gauge, size - level);
            fill(commands, shapes.color(color), start, full, gauge, level);
        }
    }

    /**
     * Fill a rectangle.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param x The left.
     * @param y The top.
     * @param width The width.
     * @param height The height.
     */
    private static void fill(CommandBuffer commands, Shapes shapes, double x, double y, double width, double height)
    {
        shapes.fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
    }

    /**
     * A badge on the map.
     * 
     * @param x Its middle, in pixels of the picture.
     * @param y Its middle, in pixels of the picture.
     * @param snow The snow.
     * @param need How much the run needs the groomers, from 0 to 1.
     * @param crowding How crowded the run is.
     * @param groomed Whether the groomers ever come: never on a ski route.
     */
    private record Badge(double x, double y, SnowQuality snow, double need, Crowding crowding, boolean groomed)
    {
        // Values only.
    }
}
