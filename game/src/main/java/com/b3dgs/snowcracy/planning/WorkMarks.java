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
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.construction.WorkBar;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.operation.Operation;
import com.b3dgs.snowcracy.operation.Works;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.GroundPoint;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.NordicTrail;
import com.b3dgs.snowcracy.resort.Path;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.visitors.DayCrowding;

/**
 * Shows over the map how far the works are on all that is not built yet, and the wear of the lifts that are.
 */
final class WorkMarks
{
    /** The color of the dashes on what is left to build. */
    private static final int LEFT = 0xFFFFFFFF;
    /** The width of these dashes, in units of the marks of the map. */
    private static final double WIDTH = 3;
    /** How high the bar of the works is over the middle of a line. */
    private static final double BAR_RISE = 13;

    /** What is left to build. */
    private final List<Stroke> strokes = new ArrayList<>();
    /** The life left of the lifts that are built. */
    private final LiftGauges gauges = new LiftGauges();
    /** The bars. */
    private final List<Site> sites = new ArrayList<>();
    /** The view of the map. */
    private MapView view;

    /**
     * Create without works.
     */
    WorkMarks()
    {
        super();
    }

    /**
     * Forget the works.
     */
    void clear()
    {
        strokes.clear();
        sites.clear();
        gauges.clear();
    }

    /**
     * Show how far the works are on all that is not built yet: white dashes on the part that is left, and a bar.
     * 
     * @param resort The resort.
     * @param operation What is built and what is open.
     * @param crowding Where the skiers are, <code>null</code> when there is nobody.
     * @param shown The view of the map.
     */
    void show(Resort resort, Operation operation, DayCrowding crowding, MapView shown)
    {
        clear();
        view = shown;
        gauges.show(resort, operation, crowding, view);
        final Works works = operation.getWorks();
        for (final Lift lift : resort.lifts())
        {
            addWork(resort.getLine(lift), works.getProgress(resort, lift), true);
        }
        for (final Run run : resort.runs())
        {
            addWork(run.path(), works.getProgress(run));
        }
        for (final NordicTrail trail : resort.trails())
        {
            addWork(trail.path(), works.getProgress(trail));
        }
        resort.blasts().forEach(line -> addWork(line.getPylons(), works.getProgress(line), true));
        for (final CannonLine line : resort.cannons())
        {
            // The run under them has its own works.
            addWork(line.getPlaces(), works.getProgress(line), false);
        }
    }

    /**
     * Show how far the works of a path are.
     * 
     * @param path The path.
     * @param progress How far they are, <code>null</code> once they are finished.
     */
    private void addWork(Path path, Progress progress)
    {
        if (progress != null)
        {
            addWork(Stroke.getPoints(path), progress, true);
        }
    }

    /**
     * Show how far works are.
     * 
     * @param points The line of what is built.
     * @param progress How far they are, <code>null</code> once they are finished.
     * @param dashed Whether the part that is left is dashed.
     */
    private void addWork(List<GroundPoint> points, Progress progress, boolean dashed)
    {
        if (progress != null)
        {
            final Stroke line = Stroke.of(view, points, LEFT, WIDTH);
            final double[] middle = line.cut(1.0 / 2);
            sites.add(new Site(middle[0], middle[1], progress.getShare()));
            if (dashed)
            {
                final Stroke left = line.getEnd(progress.getShare());
                left.setDashed();
                strokes.add(left);
            }
        }
    }

    /**
     * Draw the dashes on what is left to build.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left The first column of the map on the display.
     * @param top The first line of the map on the display.
     * @param scale The pixels of the display for one of the map.
     * @param unit The pixels of the display for a unit.
     */
    void drawLines(CommandBuffer commands, Shapes shapes, double left, double top, double scale, double unit)
    {
        for (int i = 0; i < strokes.size(); i++)
        {
            strokes.get(i).draw(commands, shapes, left, top, scale, unit);
        }
    }

    /**
     * Draw the bars and the gauges of the lifts.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     * @param left The first column of the map on the display.
     * @param top The first line of the map on the display.
     * @param scale The pixels of the display for one of the map.
     * @param unit The pixels of the display for a unit.
     */
    void drawBars(CommandBuffer commands, Shapes shapes, double left, double top, double scale, double unit)
    {
        gauges.draw(commands, shapes, left, top, scale, unit);
        for (int i = 0; i < sites.size(); i++)
        {
            final Site site = sites.get(i);
            WorkBar.draw(commands,
                         shapes,
                         left + site.x * scale,
                         top + site.y * scale - BAR_RISE * unit,
                         unit,
                         site.share);
        }
    }

    /**
     * Something that is being built.
     * 
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param share The part of the works that is done, from 0 to 1.
     */
    private record Site(double x, double y, double share)
    {
        // Values only.
    }
}
