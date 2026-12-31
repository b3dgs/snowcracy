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
package com.b3dgs.snowcracy.guide;

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * What the guide draws on the map with its pencil: the way of a lift or of a run in dashes, and a circle where to
 * click.
 */
public final class GuideMarks
{
    /** The width of the line, in units of the map. */
    private static final double WIDTH = 3.6;
    /** The length of a dash, in units of the map. */
    private static final double DASH = 11;
    /** The space between two dashes, in units of the map. */
    private static final double SPACE = 8;
    /** The radius around the town, in units of the map. */
    private static final double TOWN = 34;
    /** The radius around another place, in units of the map. */
    private static final double PLACE = 15;
    /** The number of parts between two points of a run. */
    private static final int BENDS = 3;
    /** The time the pencil takes, in seconds. */
    private static final double TIME = 0.8;
    /** The coordinates of a dash. */
    private static final int ENDS = 4;

    /** The dashes, four coordinates each, in pixels of the picture. */
    private double[] dashes = {};
    /** The view of the area. */
    private MapView view;
    /** The way shown. */
    private Object way;
    /** The place to click, <code>null</code> for none. */
    private GroundPoint target;
    /** The radius of the circle around it, in units of the map. */
    private double radius;
    /** How much is drawn, from 0 to 1. */
    private double drawn;
    /** The left of the picture on the display. */
    private double left;
    /** The top of the picture on the display. */
    private double top;
    /** The size of a pixel of the picture on the display. */
    private double scale = 1;
    /** The size of a unit of the map on the display. */
    private double unit = 1;

    /**
     * Create the marks, none at first.
     */
    public GuideMarks()
    {
        super();
    }

    /**
     * Show the marks of an advice.
     * 
     * @param guide What to do next.
     * @param planning What the player does on the map.
     */
    public void show(Guide guide, Planning planning)
    {
        final Advice advice = guide.getAdvice();
        final Object before = way;
        final GroundPoint last = target;
        if (view != planning.getView())
        {
            view = planning.getView();
            way = null;
        }
        target = null;
        if (advice != null && advice.isOfLift())
        {
            showLift(guide, planning);
        }
        else if (advice != null && advice.isOfRun())
        {
            showRun(guide, planning);
        }
        else
        {
            draw(null, List.of());
        }
        radius = Guide.getTown(planning).equals(target) ? TOWN : PLACE;
        if (isOther(way, before) || isOther(target, last))
        {
            drawn = 0;
        }
    }

    /**
     * Tell whether there is something new to draw.
     * 
     * @param now What is shown now, <code>null</code> for nothing.
     * @param before What was shown.
     * @return <code>true</code> if there is.
     */
    private static boolean isOther(Object now, Object before)
    {
        return now != null && !now.equals(before);
    }

    /**
     * Show the way of a first lift.
     * 
     * @param guide What to do next.
     * @param planning What the player does on the map.
     */
    private void showLift(Guide guide, Planning planning)
    {
        final GroundPoint end = guide.getLiftTop();
        final GroundPoint chosen = planning.getLiftEnd();
        // Once the player chose another place, the first idea is only in the way.
        if (end == null || chosen != null && !end.isSame(chosen))
        {
            draw(null, List.of());
        }
        else
        {
            draw(end, List.of(Guide.getTown(planning), end));
        }
        target = switch (guide.getAdvice())
        {
            case LIFT_START -> Guide.getTown(planning);
            case LIFT_END -> end;
            case LIFT_PLAN -> chosen;
            default -> null;
        };
    }

    /**
     * Show the way of a first run.
     * 
     * @param guide What to do next.
     * @param planning What the player does on the map.
     */
    private void showRun(Guide guide, Planning planning)
    {
        final Path path = guide.getWay();
        draw(path, path == null ? List.of() : bend(path));
        target = switch (guide.getAdvice())
        {
            case RUN_START -> guide.getRunTop();
            case RUN_END -> Guide.getTown(planning);
            default -> null;
        };
    }

    /**
     * Let the pencil draw.
     * 
     * @param seconds The time passed.
     */
    public void update(double seconds)
    {
        drawn = Math.min(1, drawn + seconds / TIME);
    }

    /**
     * Follow the map on the display.
     * 
     * @param camera Where the picture is seen.
     * @return <code>true</code> if a place to click moved.
     */
    public boolean look(MapCamera camera)
    {
        final double before = left + top + scale;
        left = camera.getLeft();
        top = camera.getTop();
        scale = camera.getScale();
        unit = getUnit(view, camera.getCloseness()) * scale;
        return target != null && Double.compare(before, left + top + scale) != 0;
    }

    /**
     * Get the place to click.
     * 
     * @return The place on the display, <code>null</code> for none.
     */
    public Spot getSpot()
    {
        final double side = 2 * radius * unit;
        return target == null ? null : new Spot(getX() - side / 2, getY() - side / 2, side, side);
    }

    /**
     * Get the column of the place to click.
     * 
     * @return The column on the display, in pixels.
     */
    private double getX()
    {
        return left + view.getX(target) * scale;
    }

    /**
     * Get the line of the place to click.
     * 
     * @return The line on the display, in pixels.
     */
    private double getY()
    {
        return top + view.getY(target) * scale;
    }

    /**
     * Count the dashes under something.
     * 
     * @param x The first column, in pixels.
     * @param y The first line, in pixels.
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     * @return The count.
     */
    public int count(double x, double y, double width, double height)
    {
        int count = 0;
        for (int i = 0; i < dashes.length; i += ENDS)
        {
            final double column = left + dashes[i] * scale - x;
            final double line = top + dashes[i + 1] * scale - y;
            final boolean across = column >= 0 && column < width;
            count += across && line >= 0 && line < height ? 1 : 0;
        }
        return count;
    }

    /**
     * Draw the marks.
     * 
     * @param commands Where to draw.
     * @param shapes Draws the shapes.
     * @param camera Where the picture is seen.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        if (view != null)
        {
            look(camera);
            final int all = dashes.length / ENDS;
            final int count = (int) Math.round(all * drawn) * ENDS;
            for (int pass = 0; pass < 2; pass++)
            {
                Pencil.take(shapes, pass, WIDTH * unit);
                for (int i = 0; i < count; i += ENDS)
                {
                    shapes.line(commands,
                                (float) (left + dashes[i] * scale),
                                (float) (top + dashes[i + 1] * scale),
                                (float) (left + dashes[i + 2] * scale),
                                (float) (top + dashes[i + ENDS - 1] * scale));
                }
            }
            if (target != null)
            {
                Pencil.circle(commands, shapes, getX(), getY(), radius * unit, WIDTH * unit, drawn);
            }
        }
    }

    /**
     * Get the size of a unit of the map.
     * 
     * @param view The view.
     * @param closeness How close it is seen.
     * @return The size, in pixels of the picture.
     */
    private static double getUnit(MapView view, double closeness)
    {
        return view.getUnit() * MapOverlay.getGrowth(closeness) / closeness;
    }

    /**
     * Get the points of a run.
     * 
     * @param path Its line.
     * @return The points.
     */
    private static List<GroundPoint> bend(Path path)
    {
        final Path bent = path.bend(BENDS);
        final List<GroundPoint> points = new ArrayList<>();
        for (int i = 0; i < bent.size(); i++)
        {
            points.add(bent.getPoint(i));
        }
        return points;
    }

    /**
     * Cut a line into dashes, unless it is already.
     * 
     * @param drawing What it is the line of, <code>null</code> for nothing.
     * @param points Its points.
     */
    private void draw(Object drawing, List<GroundPoint> points)
    {
        if (drawing == way && drawing != null)
        {
            return;
        }
        way = drawing;
        final List<double[]> cut = new ArrayList<>();
        // The place along the line where the next dash starts.
        double next = 0;
        double passed = 0;
        for (int i = 1; i < points.size(); i++)
        {
            final double x = view.getX(points.get(i - 1));
            final double y = view.getY(points.get(i - 1));
            final double endX = view.getX(points.get(i));
            final double endY = view.getY(points.get(i));
            final double length = Maths.length(endX - x, endY - y);
            while (next < passed + length)
            {
                final double from = (next - passed) / length;
                final double to = from + DASH * view.getUnit() / length;
                cut.add(new double[]
                {
                    Maths.mix(x, endX, from), Maths.mix(y, endY, from), Maths.mix(x, endX, to), Maths.mix(y, endY, to)
                });
                next += (DASH + SPACE) * view.getUnit();
            }
            passed += length;
        }
        dashes = new double[cut.size() * ENDS];
        for (int i = 0; i < cut.size(); i++)
        {
            System.arraycopy(cut.get(i), 0, dashes, i * ENDS, ENDS);
        }
    }
}
