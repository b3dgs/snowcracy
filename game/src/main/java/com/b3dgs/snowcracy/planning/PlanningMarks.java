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
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunDraft;

/**
 * Draws over the map what is being placed, what is selected, a sign on what is closed today, and a mark on what is not
 * linked with the town. The shapes
 * are made when something changes, and only drawn at each frame.
 */
public final class PlanningMarks
{
    /** The color of the edge of a line. */
    private static final int EDGE = 0xFFFFFFFF;
    /** The color of a lift. */
    private static final int LIFT = 0xFF14161E;
    /** The color of a station while a tool is in use. */
    private static final int STATION = 0xFF1E78D2;
    /** The color of what cannot be placed. */
    private static final int REFUSED = 0xFFD81E3C;
    /** The color of what is selected and of what the pointer caught. */
    private static final int CHOSEN = 0xFFFFC61E;
    /** The color of what is not linked with the town. */
    private static final int UNLINKED = 0xFFF07814;
    /** The color of what is closed today. */
    private static final int CLOSED = 0xFFD01228;
    /** Half of the width of the bar of a closed sign, in shares of its radius. */
    private static final double BAR_WIDTH = 0.62;
    /** Half of the height of this bar. */
    private static final double BAR_HEIGHT = 0.2;
    /** The width of the edge of a line, in units of the marks of the map. */
    private static final double EDGE_WIDTH = 6;
    /** The width of a line. */
    private static final double WIDTH = 3;
    /** The width of the line around what is selected. */
    private static final double CHOSEN_WIDTH = 7;
    /** The radius of a point. */
    private static final double POINT = 5;
    /** The radius of the circle around what the pointer caught. */
    private static final double CAUGHT = 11;
    /** The radius of a mark. */
    private static final double MARK = 6;
    /** The width of the edge of a point or of a mark. */
    private static final double MARK_EDGE = 2;

    /** The lines, the first one under the others. */
    private final List<Stroke> strokes = new ArrayList<>();
    /** The round marks, over the lines. */
    private final List<Dot> dots = new ArrayList<>();
    /** The bars of the signs of what is closed. */
    private final List<Bar> bars = new ArrayList<>();
    /** The view of the area. */
    private MapView view;
    /** The first column of the map, in pixels of the frame. */
    private double left;
    /** The first line of the map, in pixels of the frame. */
    private double top;
    /** The pixels of the frame for one of the picture. */
    private double scale = 1;

    /**
     * Create the marks.
     */
    public PlanningMarks()
    {
        super();
    }

    /**
     * Place the map in the frame, before {@link #show(Planning, Operation)}.
     * 
     * @param x The first column, in pixels of the frame.
     * @param y The first line, in pixels of the frame.
     * @param pixels The pixels of the frame for one of the picture.
     */
    public void setPlace(double x, double y, double pixels)
    {
        left = x;
        top = y;
        scale = pixels;
    }

    /**
     * Make the marks of what the player is doing.
     * 
     * @param planning What the player is doing.
     * @param operation What is open today.
     */
    public void show(Planning planning, Operation operation)
    {
        clear();
        view = planning.getView();
        final Resort resort = planning.getEditor().getResort();
        addMarks(resort, planning.getEditor().getAccess(), operation);
        if (planning.getTool() != Tool.SELECT)
        {
            // Where lifts and runs can start and end, the town first.
            resort.stations().forEach(station -> addPoint(station.getPoint(), STATION, POINT));
        }
        if (planning.getSelection() != null)
        {
            addSelected(resort, planning.getSelection());
        }
        addDraft(planning);
        final GroundPoint target = planning.getTarget();
        if (target != null)
        {
            if (planning.isCaught())
            {
                addDot(getX(target), getY(target), CHOSEN, CAUGHT);
            }
            addPoint(target, LIFT, POINT);
        }
    }

    /**
     * Remove the marks.
     */
    public void clear()
    {
        strokes.clear();
        dots.clear();
        bars.clear();
    }

    /**
     * Draw the marks.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        for (int i = 0; i < strokes.size(); i++)
        {
            final Stroke stroke = strokes.get(i);
            shapes.color(stroke.color).width(stroke.width);
            for (int j = 1; j < stroke.xs.length; j++)
            {
                shapes.line(commands, stroke.xs[j - 1], stroke.ys[j - 1], stroke.xs[j], stroke.ys[j]);
            }
        }
        for (int i = 0; i < dots.size(); i++)
        {
            final Dot dot = dots.get(i);
            shapes.color(EDGE).fillCircle(commands, dot.x, dot.y, dot.edge);
            shapes.color(dot.color).fillCircle(commands, dot.x, dot.y, dot.radius);
        }
        shapes.color(EDGE);
        for (int i = 0; i < bars.size(); i++)
        {
            final Bar bar = bars.get(i);
            shapes.fillRectangle(commands, bar.x, bar.y, bar.width, bar.height);
        }
    }

    /**
     * Add the lift or the run being placed.
     * 
     * @param planning What the player is doing.
     */
    private void addDraft(Planning planning)
    {
        final LiftDraft lift = planning.getLift();
        final RunDraft run = planning.getRun();
        final List<GroundPoint> points = planning.getPoints();
        if (lift != null)
        {
            final List<GroundPoint> line = List.of(lift.from().getPoint(), lift.to().getPoint());
            addLine(line, EDGE, EDGE_WIDTH);
            addLine(line, lift.problem() == Problem.NONE ? LIFT : REFUSED, WIDTH);
        }
        else if (run != null && run.problem() == Problem.NONE)
        {
            addPath(run.path(), EDGE, EDGE_WIDTH);
            addPath(run.path(), run.grade().getColor(), WIDTH);
        }
        else if (run != null)
        {
            final List<GroundPoint> line = new ArrayList<>(points);
            line.add(planning.getTarget());
            addLine(line, REFUSED, WIDTH);
        }
        points.forEach(point -> addPoint(point, LIFT, POINT));
    }

    /**
     * Add a line around what is selected.
     * 
     * @param resort The resort.
     * @param selection The selection.
     */
    private void addSelected(Resort resort, Selection selection)
    {
        if (selection.lift())
        {
            final List<GroundPoint> line = getLine(resort, resort.lifts().get(selection.index()));
            addLine(line, CHOSEN, CHOSEN_WIDTH);
            addLine(line, LIFT, WIDTH);
        }
        else
        {
            final Run run = resort.runs().get(selection.index());
            addPath(run.path(), CHOSEN, CHOSEN_WIDTH);
            addPath(run.path(), run.grade().getColor(), WIDTH);
        }
    }

    /**
     * Add a mark in the middle of each lift and run that is closed today or not linked with the town.
     * 
     * @param resort The resort.
     * @param access Its links.
     * @param operation What is open today.
     */
    private void addMarks(Resort resort, Access access, Operation operation)
    {
        for (int i = 0; i < resort.lifts().size(); i++)
        {
            final int color = getMark(operation.getLift(i), access.getLift(i));
            if (color != 0)
            {
                final List<GroundPoint> line = getLine(resort, resort.lifts().get(i));
                addDot((getX(line.get(0)) + getX(line.get(1))) / 2,
                       (getY(line.get(0)) + getY(line.get(1))) / 2,
                       color,
                       MARK);
            }
        }
        for (int i = 0; i < resort.runs().size(); i++)
        {
            final int color = getMark(operation.getRun(i), access.getRun(i));
            if (color != 0)
            {
                final Path path = resort.runs().get(i).path();
                addPoint(path.getPoint(path.size() / 2), color, MARK);
            }
        }
    }

    /**
     * Get the color of the mark of a lift or of a run.
     * 
     * @param status Whether it is open today.
     * @param link How it is linked with the town in the plan.
     * @return The color, 0 for no mark.
     */
    private static int getMark(Status status, Access.Link link)
    {
        return switch (status)
        {
            case OPEN -> 0;
            case SNOW, WIND, LINK -> CLOSED;
            case PLANNED, SEASON -> link == Access.Link.LINKED ? 0 : UNLINKED;
        };
    }

    /**
     * Get the ends of a lift.
     * 
     * @param resort The resort.
     * @param lift The lift.
     * @return Its ends.
     */
    private static List<GroundPoint> getLine(Resort resort, Lift lift)
    {
        return List.of(resort.stations().get(lift.from()).getPoint(), resort.stations().get(lift.to()).getPoint());
    }

    /**
     * Add a line along a path.
     * 
     * @param path The path.
     * @param color The color.
     * @param width The width, in units of the marks of the map.
     */
    private void addPath(Path path, int color, double width)
    {
        final List<GroundPoint> line = new ArrayList<>();
        for (int i = 0; i < path.size(); i++)
        {
            line.add(path.getPoint(i));
        }
        addLine(line, color, width);
    }

    /**
     * Add a line.
     * 
     * @param points Its points.
     * @param color The color.
     * @param width The width, in units of the marks of the map.
     */
    private void addLine(List<GroundPoint> points, int color, double width)
    {
        final float[] xs = new float[points.size()];
        final float[] ys = new float[points.size()];
        for (int i = 0; i < xs.length; i++)
        {
            xs[i] = (float) getX(points.get(i));
            ys[i] = (float) getY(points.get(i));
        }
        strokes.add(new Stroke(color, getSize(width), xs, ys));
    }

    /**
     * Add a round mark at a point.
     * 
     * @param point The point.
     * @param color The color.
     * @param radius The radius, in units of the marks of the map.
     */
    private void addPoint(GroundPoint point, int color, double radius)
    {
        addDot(getX(point), getY(point), color, radius);
    }

    /**
     * Add a round mark.
     * 
     * @param x The column of its middle, in pixels of the frame.
     * @param y The line of its middle, in pixels of the frame.
     * @param color The color.
     * @param radius The radius, in units of the marks of the map.
     */
    private void addDot(double x, double y, int color, double radius)
    {
        dots.add(new Dot(color, (float) x, (float) y, getSize(radius), getSize(radius + MARK_EDGE)));
        if (color == CLOSED)
        {
            final double width = BAR_WIDTH * getSize(radius);
            final double height = BAR_HEIGHT * getSize(radius);
            bars.add(new Bar((float) (x - width), (float) (y - height), (float) (2 * width), (float) (2 * height)));
        }
    }

    /**
     * Get the column of a point.
     * 
     * @param point The point.
     * @return The column, in pixels of the frame.
     */
    private double getX(GroundPoint point)
    {
        return left + view.getX(point) * scale;
    }

    /**
     * Get the line of a point.
     * 
     * @param point The point.
     * @return The line, in pixels of the frame.
     */
    private double getY(GroundPoint point)
    {
        return top + view.getY(point) * scale;
    }

    /**
     * Get a size.
     * 
     * @param units The size, in units of the marks of the map.
     * @return The size, in pixels of the frame.
     */
    private float getSize(double units)
    {
        return (float) (units * view.getUnit() * scale);
    }

    /**
     * A line.
     */
    private static final class Stroke
    {
        /** The color. */
        private final int color;
        /** The width, in pixels. */
        private final float width;
        /** The columns of the points, in pixels. */
        private final float[] xs;
        /** The lines of the points, in pixels. */
        private final float[] ys;

        /**
         * Create the line.
         * 
         * @param color The color.
         * @param width The width, in pixels.
         * @param xs The columns of the points, in pixels.
         * @param ys The lines of the points, in pixels.
         */
        private Stroke(int color, float width, float[] xs, float[] ys)
        {
            super();
            this.color = color;
            this.width = width;
            this.xs = xs;
            this.ys = ys;
        }
    }

    /**
     * The bar of a sign.
     * 
     * @param x Its first column, in pixels.
     * @param y Its first line, in pixels.
     * @param width Its width, in pixels.
     * @param height Its height, in pixels.
     */
    private record Bar(float x, float y, float width, float height)
    {
        // Values only.
    }

    /**
     * A round mark.
     * 
     * @param color The color.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param radius The radius, in pixels.
     * @param edge The radius with the edge, in pixels.
     */
    private record Dot(int color, float x, float y, float radius, float edge)
    {
        // Values only.
    }
}
