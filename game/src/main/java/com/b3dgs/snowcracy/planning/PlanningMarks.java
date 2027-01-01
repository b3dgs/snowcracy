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
import com.b3dgs.snowcracy.nordic.NordicDay;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Status;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.Access;
import com.b3dgs.snowcracy.resort.BlastDraft;
import com.b3dgs.snowcracy.resort.BlastLine;
import com.b3dgs.snowcracy.resort.CannonDraft;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.LiftDraft;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Problem;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.resort.RunDraft;
import com.b3dgs.snowcracy.season.BlastDays;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Draws over the map what is being placed, what is selected, how far the works are, a sign on what is closed today, and
 * a mark on what is not linked with the town. The shapes are made when something changes, and only drawn where the
 * camera looks at each frame.
 */
public final class PlanningMarks // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|ClassFanOut|TrailingComment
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
    /** The color of the run under snow cannons, and of the cannons. */
    private static final int SNOW = 0xFF1EA0DC;
    /** The color around the runs a blasting line keeps safe. */
    private static final int SAFE = 0xFF6FE3B0;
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
    /** The width of a cross-country ski trail. */
    private static final double TRAIL_WIDTH = 4;
    /** The width of the white between its two tracks. */
    private static final double TRACKS = 1.2;
    /** The width of the line around what is selected. */
    private static final double CHOSEN_WIDTH = 7;
    /** The width of the line around a run that is kept safe. */
    private static final double SAFE_WIDTH = 10;
    /** The width of a blasting line. */
    private static final double CABLE_WIDTH = 2;
    /** The radius of the place of a charge. */
    private static final double CHARGE = 4;
    /** The radius of a pylon of a blasting line. */
    private static final double PYLON = 2.5;
    /** The width of the snowpark. */
    private static final double PARK_WIDTH = 5;
    /** The radius of the sign of the snowpark. */
    private static final double SIGN = 11;
    /** The radius of a point. */
    private static final double POINT = 5;
    /** The radius of a snow cannon. */
    private static final double CANNON = 3.5;
    /** The radius of the circle around what the pointer caught. */
    private static final double CAUGHT = 11;
    /** The radius of a mark. */
    private static final double MARK = 6;
    /** The width of the edge of a point or of a mark. */
    private static final float MARK_EDGE = 2;

    /** The lines, the first one under the others. */
    private final List<Stroke> strokes = new ArrayList<>();
    /** The round marks, over the lines. */
    private final List<Dot> dots = new ArrayList<>();
    /** How far the works are, and the state of the lifts and of the runs. */
    private final MapGauges gauges = new MapGauges();
    /** The sign of the snowpark. */
    private final ParkMark parkSign = new ParkMark();
    /** Where the snowpark is, <code>null</code> without any. */
    private GroundPoint park;
    /** The view of the area. */
    private MapView view;

    /**
     * Create the marks.
     */
    public PlanningMarks()
    {
        super();
    }

    /**
     * Make the marks of what the player is doing.
     * 
     * @param planning What the player is doing.
     * @param season What is built, open and used.
     */
    public void show(Planning planning, Season season)
    {
        final Operation operation = season.getOperation();
        final BlastDays blasts = season.getBlasts();
        clear();
        view = planning.getView();
        final Resort resort = planning.getEditor().getResort();
        gauges.show(resort, operation, view);
        addMarks(resort, planning.getEditor().getAccess(), operation);
        addMarks(resort, season.getNordic().getToday());
        addMarks(resort, blasts);
        addSafe(planning, blasts);
        addPark(planning);
        if (planning.getTool() == Tool.LIFT || planning.getTool() == Tool.RUN)
        {
            // Where lifts and runs can start and end, the town first.
            resort.stations().forEach(station -> addPoint(station.getPoint(), STATION, POINT));
        }
        if (planning.getSelection() != null)
        {
            addSelected(resort, planning.getSelection());
        }
        if (planning.getTool() == Tool.NORDIC)
        {
            addTrailDraft(planning);
        }
        else if (planning.getTool() == Tool.BLAST)
        {
            addBlastDraft(planning);
        }
        else
        {
            addDraft(planning);
        }
        final CannonDraft cannons = planning.getCannons();
        if (cannons != null)
        {
            addCannons(cannons.line(), EDGE, EDGE_WIDTH, cannons.problem() == Problem.NONE ? SNOW : REFUSED);
        }
        final GroundPoint target = planning.getTarget();
        if (target != null)
        {
            if (planning.isCaught())
            {
                addDot(view.getX(target), view.getY(target), CHOSEN, CAUGHT);
            }
            addPoint(target, LIFT, POINT);
        }
    }

    /**
     * Get the gauges, to give them the snow before the marks are made.
     * 
     * @return The state of the lifts and of the runs.
     */
    public MapGauges getGauges()
    {
        return gauges;
    }

    /**
     * Remove the marks.
     */
    public void clear()
    {
        strokes.clear();
        dots.clear();
        gauges.clear();
        park = null;
    }

    /**
     * Draw the marks.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param camera Where the map is.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera)
    {
        if (view != null)
        {
            final double left = camera.getLeft();
            final double top = camera.getTop();
            final double scale = camera.getScale();
            final double growth = MapOverlay.getGrowth(camera.getCloseness()) / camera.getCloseness();
            final double unit = view.getUnit() * scale * growth;
            gauges.drawLines(commands, shapes, left, top, scale, unit);
            for (int i = 0; i < strokes.size(); i++)
            {
                final Stroke stroke = strokes.get(i);
                stroke.draw(commands, shapes, left, top, scale, unit);
            }
            gauges.drawBars(commands, shapes, left, top, scale, unit);
            for (int i = 0; i < dots.size(); i++)
            {
                final Dot dot = dots.get(i);
                drawDot(commands, shapes, dot, left + dot.x * scale, top + dot.y * scale, unit);
            }
            if (park != null)
            {
                parkSign.draw(commands,
                          shapes,
                          left + view.getX(park) * scale,
                          top + view.getY(park) * scale,
                          SIGN * unit);
                gauges.drawPark(commands,
                                shapes,
                                left + view.getX(park) * scale,
                                top + view.getY(park) * scale + SIGN * unit,
                                unit);
            }
        }
    }

    /**
     * Draw a round mark.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param dot The mark.
     * @param x The column of its middle on the display.
     * @param y The line of its middle on the display.
     * @param unit The pixels of the display for a unit.
     */
    private static void drawDot(CommandBuffer commands, Shapes shapes, Dot dot, double x, double y, double unit)
    {
        final float middleX = (float) x;
        final float middleY = (float) y;
        final double radius = dot.radius * unit;
        shapes.color(EDGE).fillCircle(commands, middleX, middleY, (float) (radius + MARK_EDGE * unit));
        shapes.color(dot.color).fillCircle(commands, middleX, middleY, (float) radius);
        if (dot.color == CLOSED)
        {
            final double width = BAR_WIDTH * radius;
            final double height = BAR_HEIGHT * radius;
            shapes.color(EDGE)
                  .fillRectangle(commands,
                                 (float) (x - width),
                                 (float) (y - height),
                                 (float) (2 * width),
                                 (float) (2 * height));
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
        if (lift != null && !planning.isStopped())
        {
            final List<GroundPoint> line = lift.getLine();
            addLine(line, EDGE, EDGE_WIDTH);
            addLine(line, lift.problem() == Problem.NONE ? LIFT : REFUSED, WIDTH);
        }
        else if (run != null && run.path() != null)
        {
            // What is already placed stays as it is, whatever the last part is.
            addPath(run.path(), EDGE, EDGE_WIDTH);
            addRun(run.path(), run.problem() == Problem.MONEY ? null : run.grade());
        }
        else if (points.size() > 1)
        {
            addLine(points, EDGE, EDGE_WIDTH);
            addLine(points, LIFT, WIDTH);
        }
        if (planning.isStopped())
        {
            addLine(List.of(points.get(points.size() - 1), planning.getTarget()), REFUSED, WIDTH);
        }
        if (planning.getEnd() != null)
        {
            // Where a second click plans the lift.
            addPoint(planning.getEnd(), CHOSEN, CAUGHT);
        }
        points.forEach(point -> addPoint(point, LIFT, POINT));
    }

    /**
     * Add snow cannons, with the part of the run they cover.
     * 
     * @param line The cannons.
     * @param edge The color of the edge of the run.
     * @param edgeWidth The width of this edge, in units of the marks of the map.
     * @param color The color of the run and of the cannons.
     */
    private void addCannons(CannonLine line, int edge, double edgeWidth, int color)
    {
        final Path bent = line.path().bend(Stroke.BENDS);
        final List<GroundPoint> covered = new ArrayList<>();
        for (int i = line.getFirst() * Stroke.BENDS; i <= line.getLast() * Stroke.BENDS; i++)
        {
            covered.add(bent.getPoint(i));
        }
        addLine(covered, edge, edgeWidth);
        addLine(covered, color, WIDTH);
        line.getPlaces().forEach(place -> addPoint(place, color, CANNON));
    }

    /**
     * Add the snowpark, and where it would be with its tool in hand.
     * 
     * @param planning What the player is doing.
     */
    private void addPark(Planning planning)
    {
        final ParkTool tool = planning.getParkTool();
        park = tool.getPlace();
        addPark(tool.getPlacedLine(), ParkMark.COLOR);
        addPark(tool.getDraftLine(), tool.isRefused() ? REFUSED : ParkMark.COLOR);
    }

    /**
     * Add the line of a snowpark.
     * 
     * @param line Its line, empty for none.
     * @param color Its color.
     */
    private void addPark(List<GroundPoint> line, int color)
    {
        if (!line.isEmpty())
        {
            addLine(line, EDGE, PARK_WIDTH + EDGE_WIDTH - WIDTH);
            addLine(line, color, PARK_WIDTH);
        }
    }

    /**
     * Add a line around what is selected.
     * 
     * @param resort The resort.
     * @param selection The selection.
     */
    private void addSelected(Resort resort, Selection selection)
    {
        switch (selection.kind())
        {
            case LIFT ->
            {
                final List<GroundPoint> line = resort.getLine(resort.lifts().get(selection.index()));
                addLine(line, CHOSEN, CHOSEN_WIDTH);
                addLine(line, LIFT, WIDTH);
            }
            case RUN ->
            {
                final Run run = resort.runs().get(selection.index());
                addPath(run.path(), CHOSEN, CHOSEN_WIDTH);
                addRun(run.path(), run.grade());
            }
            case TRAIL -> addTrail(resort.trails().get(selection.index()).path(), CHOSEN, CHOSEN_WIDTH + 1);
            case BLAST -> addBlast(resort.blasts().get(selection.index()), CHOSEN, CHOSEN_WIDTH, BlastLine.COLOR);
            default -> addCannons(resort.cannons().get(selection.index()), CHOSEN, CHOSEN_WIDTH, SNOW);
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
                final List<GroundPoint> line = resort.getLine(resort.lifts().get(i));
                final GroundPoint first = line.get(line.size() - 2);
                final GroundPoint last = line.get(line.size() - 1);
                addDot((view.getX(first) + view.getX(last)) / 2,
                       (view.getY(first) + view.getY(last)) / 2,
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
     * Mark the cross-country ski trails that are closed today.
     * 
     * @param resort The resort.
     * @param today The trails today.
     */
    private void addMarks(Resort resort, NordicDay today)
    {
        for (int i = 0; i < resort.trails().size(); i++)
        {
            final int color = getMark(today.getTrail(i).status(), Access.Link.LINKED);
            if (color != 0)
            {
                final Path path = resort.trails().get(i).path();
                addPoint(path.getPoint(path.size() / 2), color, MARK);
            }
        }
    }

    /**
     * Mark the blasting lines that cannot work today.
     * 
     * @param resort The resort.
     * @param today The lines today.
     */
    private void addMarks(Resort resort, BlastDays today)
    {
        for (int i = 0; i < resort.blasts().size(); i++)
        {
            final int color = getMark(today.getStatus(i), Access.Link.LINKED);
            if (color != 0)
            {
                addPoint(resort.blasts().get(i).getLine().get(0), color, MARK);
            }
        }
    }

    /**
     * Show the runs that the blasting line drawn or selected keeps safe.
     * 
     * @param planning What the player is doing.
     * @param blasts The blasting lines.
     */
    private void addSafe(Planning planning, BlastDays blasts)
    {
        final BlastDraft draft = planning.getBlast();
        final BlastLine line = draft == null ? BlastTool.getSelected(planning) : draft.line();
        if (line != null)
        {
            for (final Run safe : blasts.getSafe(planning.getEditor().getResort(), List.of(line)))
            {
                addPath(safe.path(), SAFE, SAFE_WIDTH);
                addRun(safe.path(), safe.grade());
            }
        }
    }

    /**
     * Add the blasting line that is drawn.
     * 
     * @param planning What the player is doing.
     */
    private void addBlastDraft(Planning planning)
    {
        final BlastDraft draft = planning.getBlast();
        final List<GroundPoint> points = planning.getPoints();
        if (draft != null && !planning.isStopped())
        {
            final boolean possible = draft.problem() == Problem.NONE || draft.problem() == Problem.NO_SLOPE;
            addBlast(draft.line(), EDGE, EDGE_WIDTH, possible ? BlastLine.COLOR : REFUSED);
        }
        else if (planning.isStopped())
        {
            addLine(points, EDGE, EDGE_WIDTH);
            addLine(points, BlastLine.COLOR, CABLE_WIDTH);
            addLine(List.of(points.get(points.size() - 1), planning.getTarget()), REFUSED, WIDTH);
        }
        if (planning.getEnd() != null)
        {
            // Where a second click plans the line.
            addPoint(planning.getEnd(), CHOSEN, CAUGHT);
        }
        points.forEach(point -> addPoint(point, LIFT, POINT));
    }

    /**
     * Add a blasting line: its cable, its pylons and where it drops its charges.
     * 
     * @param line The line.
     * @param edge The color around the cable.
     * @param width The width of this color, in units of the marks of the map.
     * @param color The color of the cable.
     */
    private void addBlast(BlastLine line, int edge, double width, int color)
    {
        addLine(line.getPylons(), edge, width);
        addLine(line.getPylons(), color, CABLE_WIDTH);
        line.getPylons().forEach(place -> addPoint(place, LIFT, PYLON));
        line.drops().forEach(place -> addPoint(place.getPoint(), BlastLine.COLOR, CHARGE));
    }

    /**
     * Add the cross-country ski trail that is drawn.
     * 
     * @param planning What the player is doing.
     */
    private void addTrailDraft(Planning planning)
    {
        final Path path = planning.getTrail() == null ? null : planning.getTrail().path();
        if (path != null)
        {
            if (planning.getTrail().isRefused())
            {
                addPath(path, EDGE, EDGE_WIDTH + 1);
                addPath(path, REFUSED, TRAIL_WIDTH);
            }
            else
            {
                addTrail(path, EDGE, EDGE_WIDTH + 1);
            }
        }
        final List<GroundPoint> points = planning.getPoints();
        if (planning.isStopped())
        {
            addLine(List.of(points.get(points.size() - 1), planning.getTarget()), REFUSED, WIDTH);
        }
        points.forEach(point -> addPoint(point, NordicTrail.COLOR, POINT));
        if (planning.getEnd() != null)
        {
            // Where a click closes the loop.
            addPoint(planning.getEnd(), CHOSEN, CAUGHT);
        }
    }

    /**
     * Add a cross-country ski trail.
     * 
     * @param path Its line.
     * @param edge The color around it.
     * @param width The width of this color, in units.
     */
    private void addTrail(Path path, int edge, double width)
    {
        addPath(path, edge, width);
        addPath(path, NordicTrail.COLOR, TRAIL_WIDTH);
        addPath(path, EDGE, TRACKS);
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
            // A broken lift has its own mark.
            case OPEN, BROKEN -> 0;
            case SNOW, WIND, STAFF, POWER, AVALANCHE, DANGER, ORDER, LINK -> CLOSED;
            case PLANNED, SEASON -> link == Access.Link.LINKED ? 0 : UNLINKED;
        };
    }

    /**
     * Add the line of a run.
     * 
     * @param path Its path.
     * @param grade Its grade, <code>null</code> when it is refused.
     */
    private void addRun(Path path, Grade grade)
    {
        if (grade == null)
        {
            addPath(path, REFUSED, WIDTH);
        }
        else if (grade.isRoute())
        {
            addPath(path, LIFT, WIDTH);
            addPath(path, grade.getColor(), WIDTH);
            strokes.get(strokes.size() - 1).setDashed();
        }
        else
        {
            addPath(path, grade.getColor(), WIDTH);
        }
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
        strokes.add(Stroke.of(view, Stroke.getPoints(path), color, width));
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
        strokes.add(Stroke.of(view, points, color, width));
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
        addDot(view.getX(point), view.getY(point), color, radius);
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
        dots.add(new Dot(color, x, y, radius));
    }

    /**
     * A round mark.
     * 
     * @param color The color.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param radius The radius, in pixels.
     */
    private record Dot(int color, double x, double y, double radius)
    {
        // Values only.
    }
}
