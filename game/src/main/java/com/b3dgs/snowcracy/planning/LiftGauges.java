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
import com.b3dgs.snowcracy.maintenance.Maintenance;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.visitors.Crowding;
import com.b3dgs.snowcracy.visitors.DayCrowding;

/**
 * The gauge near the top of each lift: a level that goes down until the overhaul of the lift is due, then an
 * exclamation mark, or a wrench while it is under repair. Beside it are the skiers of a lift that is open.
 */
final class LiftGauges
{
    /** The color of the ground of a gauge. */
    private static final int GROUND = 0xFFFFFFFF;
    /** The color of the edge of a gauge. */
    private static final int EDGE = 0xFF14161E;
    /** The color of the life already used. */
    private static final int EMPTY = 0xFFC3CBD8;
    /** The color of the life left. */
    private static final int GOOD = 0xFF1E5AA8;
    /** The color of the life left when the overhaul is needed before the next winter. */
    private static final int DUE = 0xFFF08C00;
    /** The color of a late overhaul, and of a broken lift. */
    private static final int LATE = 0xFFD01228;
    /** The width of the level of a gauge, in units of the map. */
    private static final double WIDTH = 6;
    /** The height of a full gauge, in units of the map. */
    private static final double HEIGHT = 12;
    /** The size of the part around the level, and of the edge around it, in units of the map. */
    private static final double BORDER = 1;
    /** The space between the skiers and the level, in units of the map. */
    private static final double SPACE = 2;
    /** The width of the exclamation mark of a late overhaul, in units of the map. */
    private static final double MARK = 2;
    /** The height of the dot of the exclamation mark, and of the space above it, in units of the map. */
    private static final double DOT = 2;
    /** The size of the mark of a broken lift, in units of the map. */
    private static final double BROKEN = 8.5;
    /** The place of the head of the wrench on each axis, in units of the map. */
    private static final double HEAD = 2.4;
    /** The size of the head of the wrench. */
    private static final double HEAD_SIZE = 2.9;
    /** The end of the opening of the wrench on each axis. */
    private static final double MOUTH = 5.2;
    /** The width of the opening of the wrench. */
    private static final double MOUTH_WIDTH = 2;
    /** The end of the handle of the wrench on each axis. */
    private static final double HANDLE = 4.2;
    /** The width of the handle of the wrench. */
    private static final double HANDLE_WIDTH = 2.3;
    /** The gauges. */
    private final List<Gauge> gauges = new ArrayList<>();

    /**
     * Create without gauges.
     */
    LiftGauges()
    {
        super();
    }

    /**
     * Forget the gauges.
     */
    void clear()
    {
        gauges.clear();
    }

    /**
     * Set the gauges: those of the lifts that are built.
     * 
     * @param resort The resort.
     * @param operation What is open, and the state of the lifts.
     * @param crowding Where the skiers are, <code>null</code> when there is nobody.
     * @param view The view of the map.
     */
    void show(Resort resort, Operation operation, DayCrowding crowding, MapView view)
    {
        clear();
        final Maintenance maintenance = operation.getMaintenance();
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            if (operation.getLift(i) != Status.PLANNED)
            {
                final Lift lift = resort.lifts().get(i);
                final double left = 1 - maintenance.getUsed(resort, lift);
                final int color = maintenance.isDue(resort, lift) ? DUE : GOOD;
                add(resort.getLine(lift),
                    view,
                    new Look(left,
                             left > 0 ? color : LATE,
                             operation.getRepair(i) > 0,
                             operation.getLift(i) == Status.OPEN ? getCrowding(crowding, i) : null));
            }
        }
    }

    /**
     * Get how crowded a lift that is open is.
     * 
     * @param crowding Where the skiers are, <code>null</code> when there is nobody.
     * @param lift The index of the lift.
     * @return The level.
     */
    private static Crowding getCrowding(DayCrowding crowding, int lift)
    {
        return crowding == null ? Crowding.NONE : crowding.getLift(lift);
    }

    /**
     * Add the gauge of a lift.
     * 
     * @param line The points of the lift, from its bottom.
     * @param view The view of the map.
     * @param look What the gauge shows.
     */
    private void add(List<GroundPoint> line, MapView view, Look look)
    {
        double length = 0;
        for (int i = 1; i < line.size(); i++)
        {
            length += getLength(view, line.get(i - 1), line.get(i));
        }
        double left = MapOverlay.GAUGE * length;
        int part = 1;
        while (part < line.size() - 1 && left > getLength(view, line.get(part - 1), line.get(part)))
        {
            left -= getLength(view, line.get(part - 1), line.get(part));
            part++;
        }
        final GroundPoint from = line.get(part - 1);
        final GroundPoint to = line.get(part);
        final double share = Maths.clamp(left / Math.max(1, getLength(view, from, to)), 0, 1);
        gauges.add(new Gauge(Maths.mix(view.getX(from), view.getX(to), share),
                           Maths.mix(view.getY(from), view.getY(to), share),
                           look));
    }

    /**
     * Get the length of a part of a lift on the picture.
     * 
     * @param view The view of the map.
     * @param from Its start.
     * @param to Its end.
     * @return The length, in pixels.
     */
    private static double getLength(MapView view, GroundPoint from, GroundPoint to)
    {
        return Maths.length(view.getX(to) - view.getX(from), view.getY(to) - view.getY(from));
    }

    /**
     * Draw the gauges.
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
        for (int i = 0; i < gauges.size(); i++)
        {
            final Gauge gauge = gauges.get(i);
            final double x = left + gauge.x * scale;
            final double y = top + gauge.y * scale;
            if (gauge.look.broken)
            {
                drawBroken(commands, shapes, x, y, unit);
            }
            else
            {
                drawLife(commands, shapes, gauge.look, x, y, unit);
            }
        }
    }

    /**
     * Draw the life left, with the skiers on its left.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param look What the gauge shows.
     * @param x Its middle.
     * @param y Its middle.
     * @param unit The size of a unit of the map on the display.
     */
    private static void drawLife(CommandBuffer commands, Shapes shapes, Look look, double x, double y, double unit)
    {
        // Whole pixels keep the gauge sharp.
        final double border = Math.max(1, Math.rint(BORDER * unit));
        final double width = Math.rint(WIDTH * unit);
        final double height = Math.rint(HEIGHT * unit);
        final double people = look.crowding == null ? 0 : height + Math.rint(SPACE * unit);
        final double start = Math.rint(x - (people + width) / 2);
        final double left = start + people;
        final double top = Math.rint(y - height / 2);
        fillAround(commands, shapes.color(EDGE), start, top, people + width, height, 2 * border);
        fillAround(commands, shapes.color(GROUND), start, top, people + width, height, border);
        if (look.crowding != null)
        {
            CrowdSign.draw(commands, shapes, look.crowding, start, top, height);
        }
        if (look.left > 0)
        {
            final double level = Maths.clamp(Math.rint(height * look.left), 1, height);
            fill(commands, shapes.color(EMPTY), left, top, width, height - level);
            fill(commands, shapes.color(look.color), left, top + height - level, width, level);
        }
        else
        {
            final double mark = Math.max(1, Math.rint(MARK * unit));
            final double dot = Math.max(1, Math.rint(DOT * unit));
            final double middle = left + Math.rint((width - mark) / 2);
            fillAround(commands, shapes.color(look.color), left, top, width, height, border);
            fill(commands, shapes.color(GROUND), middle, top, mark, height - 2 * dot);
            fill(commands, shapes, middle, top + height - dot, mark, dot);
        }
    }

    /**
     * Fill a rectangle and what is around it.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes, with their color.
     * @param x The left.
     * @param y The top.
     * @param width The width.
     * @param height The height.
     * @param around The size of what is around.
     */
    private static void fillAround(CommandBuffer commands,
                                   Shapes shapes,
                                   double x,
                                   double y,
                                   double width,
                                   double height,
                                   double around)
    {
        fill(commands, shapes, x - around, y - around, width + 2 * around, height + 2 * around);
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
     * Draw the mark of a broken lift.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param x Its middle.
     * @param y Its middle.
     * @param unit The size of a unit of the map on the display.
     */
    private static void drawBroken(CommandBuffer commands, Shapes shapes, double x, double y, double unit)
    {
        drawDisc(commands, shapes, GROUND, x, y, (BROKEN + 1) * unit);
        drawDisc(commands, shapes, LATE, x, y, BROKEN * unit);
        shapes.color(GROUND)
              .width((float) (HANDLE_WIDTH * unit))
              .line(commands,
                    (float) (x + HEAD * unit),
                    (float) (y - HEAD * unit),
                    (float) (x - HANDLE * unit),
                    (float) (y + HANDLE * unit));
        drawDisc(commands, shapes, GROUND, x + HEAD * unit, y - HEAD * unit, HEAD_SIZE * unit);
        shapes.color(LATE)
              .width((float) (MOUTH_WIDTH * unit))
              .line(commands,
                    (float) (x + HEAD * unit),
                    (float) (y - HEAD * unit),
                    (float) (x + MOUTH * unit),
                    (float) (y - MOUTH * unit));
    }

    /**
     * Draw a disc.
     * 
     * @param commands The commands of the frame.
     * @param shapes The shapes.
     * @param color Its color.
     * @param x Its middle.
     * @param y Its middle.
     * @param size Its radius.
     */
    private static void drawDisc(CommandBuffer commands, Shapes shapes, int color, double x, double y, double size)
    {
        shapes.color(color).fillCircle(commands, (float) x, (float) y, (float) size);
    }

    /**
     * What a gauge shows.
     * 
     * @param left The part of the life left, 0 or less when the overhaul is late.
     * @param color The color of this part.
     * @param broken <code>true</code> if the lift is under repair.
     * @param crowding How crowded the lift is, <code>null</code> when it is closed.
     */
    private record Look(double left, int color, boolean broken, Crowding crowding)
    {
        // Values only.
    }

    /**
     * A gauge on the map.
     * 
     * @param x Its middle, in pixels of the picture.
     * @param y Its middle, in pixels of the picture.
     * @param look What it shows.
     */
    private record Gauge(double x, double y, Look look)
    {
        // Values only.
    }
}
