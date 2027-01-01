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
package com.b3dgs.snowcracy.scene;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.construction.Progress;
import com.b3dgs.snowcracy.construction.WorkBar;
import com.b3dgs.snowcracy.link.LinkPlan;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Station;
import com.b3dgs.snowcracy.season.ResortLink;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapViewer;

/**
 * Draws the cable cars between the resorts over the fold of the map, or up to the ridge on each side of it, and their
 * cabins while they run.
 */
final class LinkLayer
{
    /** The color around the cable. */
    private static final int HALO = 0xC8FFFFFF;
    /** The color of a cable that is built. */
    private static final int CABLE = 0xFF14161E;
    /** The color of a cable that is planned. */
    private static final int PLANNED = 0xFF7888A0;
    /** The color of the cabins. */
    private static final int CABIN = 0xFFFFC61E;
    /** The width around the cable, at the size of the first map. */
    private static final double HALO_WIDTH = 4.6;
    /** The width of the cable. */
    private static final double WIDTH = 2.6;
    /** The half of the side of a station. */
    private static final double STATION = 5;
    /** The half of the side of a cabin. */
    private static final double SIDE = 4;
    /** The width of an edge. */
    private static final double EDGE = 1.4;
    /** The part of the cable a cabin does in a second. */
    private static final double PACE = 0.05;
    /** The meters between two cabins of a gondola lift that are drawn. */
    private static final double GAP = 900;

    /** How high the bar of the works is over a link. */
    private static final double BAR_RISE = 13;

    /** The resorts. */
    private final Estate estate;
    /** The place of the first cabin, from 0 to 1 on the way there, then to 2 on the way back. */
    private double turn;

    /**
     * Create the layer.
     * 
     * @param estate The resorts.
     */
    LinkLayer(Estate estate)
    {
        super();
        this.estate = estate;
    }

    /**
     * Move the cabins.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    void update(double stepSeconds)
    {
        turn = (turn + PACE * stepSeconds) % 2;
    }

    /**
     * Draw the cable cars of the side of the map that is shown.
     * 
     * @param commands The frame.
     * @param shapes Draws the lines.
     * @param viewer The map.
     */
    void draw(CommandBuffer commands, Shapes shapes, MapViewer viewer)
    {
        final boolean back = viewer.isTurned();
        final int panel = back ? Neighbor.OPPOSITE : 0;
        final MapView view = estate.getView(panel);
        if (view == null)
        {
            return;
        }
        final Sight sight = new Sight(view, viewer.getCamera(panel), back);
        for (int side = -1; side <= Neighbor.OPPOSITE; side++)
        {
            final ResortLink link = estate.isOwned(side) ? estate.get(side).season().getLink() : null;
            if (link != null && link.getPlan() != null && sight.isSeen(link.getPlan()))
            {
                if (link.getPlan().isPath())
                {
                    drawPath(commands, shapes, link, sight);
                }
                else
                {
                    draw(commands, shapes, link, sight);
                }
            }
        }
    }

    /**
     * Draw the sign of a path between the lifts of two resorts.
     * 
     * @param commands The frame.
     * @param shapes Draws the sign.
     * @param link The path.
     * @param sight The map.
     */
    private static void drawPath(CommandBuffer commands, Shapes shapes, ResortLink link, Sight sight)
    {
        final List<Station> part = sight.getPart(link.getPlan());
        drawBox(commands,
                shapes,
                sight.getX(part.get(0), part.get(1), 1),
                sight.getY(part.get(0), part.get(1), 1),
                STATION * sight.getUnit(),
                link.isPlanned() ? PLANNED : CABIN);
        drawWorks(commands, shapes, link, sight, 1);
    }

    /**
     * Draw a cable car.
     * 
     * @param commands The frame.
     * @param shapes Draws the lines.
     * @param link The cable car.
     * @param sight The map.
     */
    private void draw(CommandBuffer commands, Shapes shapes, ResortLink link, Sight sight)
    {
        final LinkPlan plan = link.getPlan();
        final List<Station> part = sight.getPart(plan);
        final Station from = part.get(0);
        final Station to = part.get(1);
        final double unit = sight.getUnit();
        final int color = link.isPlanned() ? PLANNED : CABLE;
        drawLine(commands, shapes.color(HALO).width((float) (HALO_WIDTH * unit)), sight, from, to);
        drawLine(commands, shapes.color(color).width((float) (WIDTH * unit)), sight, from, to);
        drawBox(commands, shapes, sight.getX(from, to, 0), sight.getY(from, to, 0), STATION * unit, color);
        drawBox(commands, shapes, sight.getX(from, to, 1), sight.getY(from, to, 1), STATION * unit, color);
        drawWorks(commands, shapes, link, sight, 1.0 / 2);
        if (link.isRunning())
        {
            final int count = plan.type() == LiftType.GONDOLA ? (int) Math.ceil(plan.getLength() / GAP) : 1;
            final double share = LinkPlan.getLength(from, to) / plan.getLength();
            for (int i = 0; i < 2 * count; i++)
            {
                final double place = (turn + (double) i / count) % 2;
                // The whole way there and back, of which this side shows its part.
                final double way = (place > 1 ? 2 - place : place) / share;
                if (way < 1)
                {
                    drawBox(commands, shapes, sight.getX(from, to, way), sight.getY(from, to, way), SIDE * unit, CABIN);
                }
            }
        }
    }

    /**
     * Draw how far the works of a link are.
     * 
     * @param commands The frame.
     * @param shapes Draws the bar.
     * @param link The link.
     * @param sight The map.
     * @param place The place of the bar, from 0 to 1 along the link.
     */
    private static void drawWorks(CommandBuffer commands, Shapes shapes, ResortLink link, Sight sight, double place)
    {
        final Progress progress = link.getProgress();
        if (progress != null)
        {
            final List<Station> part = sight.getPart(link.getPlan());
            final double unit = sight.getUnit();
            WorkBar.draw(commands,
                         shapes,
                         sight.getX(part.get(0), part.get(1), place),
                         sight.getY(part.get(0), part.get(1), place) - BAR_RISE * unit,
                         unit,
                         progress.getShare());
        }
    }

    /**
     * Draw a line between two stations.
     * 
     * @param commands The frame.
     * @param shapes Draws the line, with its color and its width.
     * @param sight The map.
     * @param from The first station.
     * @param to The second one.
     */
    private static void drawLine(CommandBuffer commands, Shapes shapes, Sight sight, Station from, Station to)
    {
        shapes.line(commands,
                    (float) sight.getX(from, to, 0),
                    (float) sight.getY(from, to, 0),
                    (float) sight.getX(from, to, 1),
                    (float) sight.getY(from, to, 1));
    }

    /**
     * Draw a station or a cabin.
     * 
     * @param commands The frame.
     * @param shapes Draws the box.
     * @param x The column of its middle, in pixels.
     * @param y The line of its middle, in pixels.
     * @param half The half of its side, in pixels.
     * @param color The color.
     */
    private static void drawBox(CommandBuffer commands, Shapes shapes, double x, double y, double half, int color)
    {
        final double edge = half * EDGE;
        shapes.color(color == CABIN ? CABLE : HALO)
              .fillRectangle(commands, (float) (x - edge), (float) (y - edge), (float) (2 * edge), (float) (2 * edge));
        shapes.color(color)
              .fillRectangle(commands, (float) (x - half), (float) (y - half), (float) (2 * half), (float) (2 * half));
    }

    /**
     * How a side of the map is seen.
     * 
     * @param view Its picture.
     * @param camera Where it is on the display.
     * @param back Whether it is the opposite valley.
     */
    private record Sight(MapView view, MapCamera camera, boolean back)
    {
        /**
         * Tell whether a cable goes on this side of the range.
         * 
         * @param plan The cable.
         * @return <code>true</code> if it does.
         */
        boolean isSeen(LinkPlan plan)
        {
            return !back || plan.isBent();
        }

        /**
         * Get the part of a cable on this side.
         * 
         * @param plan The cable.
         * @return Its two ends, from the resort of this side.
         */
        List<Station> getPart(LinkPlan plan)
        {
            return back ? plan.getBack() : plan.getFront();
        }

        /**
         * Get the size of the lines.
         * 
         * @return The size, in pixels.
         */
        double getUnit()
        {
            final double closeness = camera.getCloseness();
            return view.getUnit() * camera.getScale() * MapOverlay.getGrowth(closeness) / closeness;
        }

        /**
         * Get the column of a point of a cable.
         * 
         * @param from The start of the cable.
         * @param to Its end.
         * @param share The place of the point, from 0 to 1.
         * @return The column, in pixels.
         */
        double getX(Station from, Station to, double share)
        {
            final double x = Maths.mix(view.getX(from.getPoint()), view.getX(to.getPoint()), share);
            return camera.getLeft() + x * camera.getScale();
        }

        /**
         * Get the line of a point of a cable.
         * 
         * @param from The start of the cable.
         * @param to Its end.
         * @param share The place of the point, from 0 to 1.
         * @return The line, in pixels.
         */
        double getY(Station from, Station to, double share)
        {
            final double y = Maths.mix(view.getY(from), view.getY(to), share);
            return camera.getTop() + y * camera.getScale();
        }
    }
}
