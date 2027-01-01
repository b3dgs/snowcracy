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
package com.b3dgs.snowcracy.crowd;

import java.util.List;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.LiftFamily;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * Draws the crowd over the map, and finds who is under the pointer.
 */
public final class CrowdPainter
{
    /** The files of the pictures, to read before. */
    public static final List<ResourceKey> FILES = List.of(Outfits.FILE);
    /** The closeness from which a skier can be clicked: from farther, a click is for the runs. */
    public static final double CLICKED = 1.9;
    /** The side of a skier, in units of the marks of the map. */
    private static final double SIDE = 13;
    /** The part of this side on the whole map, where the runs matter more. */
    private static final double FAR = 0.9;
    /** The smallest side of a skier, in pixels. */
    private static final int SMALLEST = 8;
    /** The part of its side a skier is above the middle of its body. */
    private static final double HALF = 0.5;
    /** The part of its side a skier hangs under the cable. */
    private static final double HANGING = 1.05;
    /** How near the pointer catches a skier, in sides of a skier. */
    private static final double REACH = 0.9;
    /** The color of the ring around the party followed. */
    private static final int CHOSEN = 0xFFFFC61E;
    /** The color of the ground of this ring. */
    private static final int SHADE = 0x60FFC61E;
    /** The color of the cabins. */
    private static final int CABIN = 0xFFD81E3C;
    /** The color of their edge. */
    private static final int EDGE = 0xFF14161E;
    /** The color of their windows. */
    private static final int WINDOW = 0xFFBFE0F5;
    /** The size of a cabin, in sides of a skier. */
    private static final double CABIN_SIDE = 0.7;
    /** The width of an edge, in sides of a skier. */
    private static final double EDGE_WIDTH = 0.08;

    /** The color of a trail: a lamp at dusk, seen on the snow as on a run of any level. */
    private static final int TRAIL = 0xFF9A1F;
    /** How much the newest part of a trail is seen, from 0 to 255. */
    private static final int TRAIL_ALPHA = 230;
    /** The bits of a color before its opacity. */
    private static final int OPACITY = 24;
    /** The width of a trail, in shares of a skier. */
    private static final double TRAIL_WIDTH = 0.2;
    /** The width of the thinnest trail, in pixels: it stands out of the line of a run. */
    private static final double THIN = 2;

    /** The skiers. */
    private final Crowd crowd;
    /** Their pictures. */
    private final Outfits outfits;
    /** Where the one that is drawn is. */
    private final Spot spot = new Spot();
    /** Draws the glass over those on the moving carpets. */
    private final TunnelPainter tunnels = new TunnelPainter();
    /** The column drawn, in pixels. */
    private double x;
    /** The line drawn, in pixels. */
    private double y;

    /**
     * Create the painter.
     * 
     * @param crowd The skiers.
     * @param files The files of the pictures, read.
     * @param textures The textures of the renderer.
     */
    public CrowdPainter(Crowd crowd, PictureFiles files, TextureStore textures)
    {
        super();
        this.crowd = crowd;
        outfits = new Outfits(files, textures);
    }

    /**
     * Draw the skiers: one for each party from far, all of them from near.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param camera How the map is seen.
     * @param view The view of the area.
     */
    public void draw(CommandBuffer commands, Shapes shapes, MapCamera camera, MapView view)
    {
        if (crowd.getAlpha() > 0)
        {
            final double unit = getUnit(camera, view);
            final int side = getSide(unit);
            final boolean near = camera.getCloseness() >= CLICKED;
            outfits.setSize(side);
            drawTrails(commands, shapes, camera, side);
            for (int i = 0; i < crowd.getWalkers().size(); i++)
            {
                final Walker walker = crowd.getWalkers().get(i);
                final double alpha = walker.getAlpha() * crowd.getAlpha();
                if (walker.getParty() == crowd.getFollowed())
                {
                    drawRing(commands, shapes, camera, walker, unit);
                }
                for (int member = near ? walker.count() - 1 : 0; member >= 0; member--)
                {
                    locate(camera, walker, member, unit);
                    draw(commands, shapes, walker, member, side, alpha);
                }
            }
            for (int i = 0; i < crowd.getTunnels().size(); i++)
            {
                tunnels.draw(commands, shapes, camera, crowd.getTunnels().get(i), unit);
            }
        }
    }

    /**
     * Find the party under the pointer.
     * 
     * @param column The column of the pointer, in pixels.
     * @param line The line of the pointer, in pixels.
     * @param camera How the map is seen.
     * @param view The view of the area.
     * @return The party, <code>null</code> for none or from too far.
     */
    public Party find(double column, double line, MapCamera camera, MapView view)
    {
        Party found = null;
        if (camera.getCloseness() >= CLICKED && crowd.getAlpha() > 0)
        {
            final double unit = getUnit(camera, view);
            double best = REACH * getSide(unit);
            for (final Walker walker : crowd.getWalkers())
            {
                final double distance = getDistance(column, line, camera, walker, unit);
                if (distance < best)
                {
                    best = distance;
                    found = walker.getParty();
                }
            }
        }
        return found;
    }

    /**
     * Get how far a party is from the pointer.
     * 
     * @param column The column of the pointer, in pixels.
     * @param line The line of the pointer, in pixels.
     * @param camera How the map is seen.
     * @param walker The party.
     * @param unit The unit of the marks, in pixels.
     * @return The distance to the nearest of them who is seen, in pixels.
     */
    private double getDistance(double column, double line, MapCamera camera, Walker walker, double unit)
    {
        double nearest = Double.MAX_VALUE;
        for (int member = 0; member < walker.count(); member++)
        {
            locate(camera, walker, member, unit);
            if (spot.seen)
            {
                nearest = Math.min(nearest, Math.hypot(x - column, y - HALF * getSide(unit) - line));
            }
        }
        return nearest;
    }

    /**
     * Release the pictures.
     */
    public void close()
    {
        outfits.close();
    }

    /**
     * Get the unit of the marks.
     * 
     * @param camera How the map is seen.
     * @param view The view of the area.
     * @return The unit, in pixels.
     */
    public static double getUnit(MapCamera camera, MapView view)
    {
        final double closeness = camera.getCloseness();
        final double far = Maths.mix(FAR, 1, Maths.clamp((closeness - 1) / (CLICKED - 1), 0, 1));
        return far * view.getUnit() * camera.getScale() * MapOverlay.getGrowth(closeness) / closeness;
    }

    /**
     * Get the side of a skier.
     * 
     * @param unit The unit of the marks, in pixels.
     * @return The side, in pixels.
     */
    static int getSide(double unit)
    {
        return Math.max(SMALLEST, (int) Math.round(SIDE * unit));
    }

    /**
     * Find where to draw somebody.
     * 
     * @param camera How the map is seen.
     * @param walker The party.
     * @param member The number in the party.
     * @param unit The unit of the marks, in pixels.
     */
    private void locate(MapCamera camera, Walker walker, int member, double unit)
    {
        crowd.locate(walker, member, spot);
        x = camera.getLeft() + spot.x * camera.getScale() + spot.sideX * unit;
        y = camera.getTop() + spot.y * camera.getScale() + spot.sideY * unit;
        if (isHanging())
        {
            y += HANGING * getSide(unit);
        }
    }

    /**
     * Tell whether the skier hangs under a cable.
     * 
     * @return <code>true</code> on a chairlift or in a cabin.
     */
    private boolean isHanging()
    {
        return spot.family == LiftFamily.CHAIR || spot.family == LiftFamily.CABIN;
    }

    /**
     * Draw somebody who is not behind the mountain.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param walker The party.
     * @param member The number in the party.
     * @param side The side of a skier, in pixels.
     * @param alpha How opaque it is, from 0 to 1.
     */
    private void draw(CommandBuffer commands, Shapes shapes, Walker walker, int member, int side, double alpha)
    {
        final boolean riding = spot.family == LiftFamily.CABIN;
        if (spot.seen && riding && member == 0)
        {
            drawCabin(commands, shapes, side);
        }
        else if (spot.seen && !riding)
        {
            final int outfit = walker.getOutfit(member, Outfits.ADULTS, Outfits.CHILDREN);
            final int gear = walker.isBoarder(member) ? Outfits.BOARD : Outfits.SKIS;
            outfits.draw(commands, outfit, getPose(), gear, x, y, alpha);
        }
    }

    /**
     * Get the pose of the skier.
     * 
     * @return The pose.
     */
    private int getPose()
    {
        final int pose;
        if (spot.waiting || spot.family == LiftFamily.SURFACE || spot.family == LiftFamily.CARPET)
        {
            pose = Outfits.STANDING;
        }
        else if (spot.family == LiftFamily.CHAIR)
        {
            pose = Outfits.SITTING;
        }
        else
        {
            pose = spot.right ? Outfits.RIGHT : Outfits.LEFT;
        }
        return pose;
    }

    /**
     * Draw the cabin of a party.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param side The side of a skier, in pixels.
     */
    private void drawCabin(CommandBuffer commands, Shapes shapes, int side)
    {
        final double width = CABIN_SIDE * side;
        final double edge = Math.max(1, EDGE_WIDTH * side);
        final double left = x - width / 2;
        final double top = y - HANGING * side;
        shapes.color(EDGE).fillRectangle(commands, (float) left, (float) top, (float) width, (float) width);
        shapes.color(CABIN)
              .fillRectangle(commands,
                             (float) (left + edge),
                             (float) (top + edge),
                             (float) (width - 2 * edge),
                             (float) (width - 2 * edge));
        shapes.color(WINDOW)
              .fillRectangle(commands,
                             (float) (left + edge),
                             (float) (top + 2 * edge),
                             (float) (width - 2 * edge),
                             (float) (width / 2 - edge));
    }

    /**
     * Draw where those who are too fast to be followed come from.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param camera How the map is seen.
     * @param side The side of a skier, in pixels.
     */
    private void drawTrails(CommandBuffer commands, Shapes shapes, MapCamera camera, int side)
    {
        shapes.width((float) Math.max(THIN, TRAIL_WIDTH * side));
        for (int i = 0; i < crowd.getWalkers().size(); i++)
        {
            final Walker walker = crowd.getWalkers().get(i);
            drawTrail(commands, shapes, camera, walker.getTrail(), walker.getAlpha() * crowd.getAlpha());
        }
    }

    /**
     * Draw where somebody too fast to be followed comes from.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes, with the width of the trail.
     * @param camera How the map is seen.
     * @param trail The last places.
     * @param alpha How much it is seen, from 0 to 1.
     */
    private static void drawTrail(CommandBuffer commands,
                                  Shapes shapes,
                                  MapCamera camera,
                                  Trail trail,
                                  double alpha)
    {
        for (int i = 1; i < trail.getCount(); i++)
        {
            final int seen = (int) (TRAIL_ALPHA * alpha * i / (Trail.MOST - 1));
            shapes.color(seen << OPACITY | TRAIL)
                  .line(commands,
                        (float) (camera.getLeft() + trail.getX(i - 1) * camera.getScale()),
                        (float) (camera.getTop() + trail.getY(i - 1) * camera.getScale()),
                        (float) (camera.getLeft() + trail.getX(i) * camera.getScale()),
                        (float) (camera.getTop() + trail.getY(i) * camera.getScale()));
        }
    }

    /**
     * Draw the ring around the party followed.
     * 
     * @param commands The frame.
     * @param shapes Draws shapes.
     * @param camera How the map is seen.
     * @param walker The party.
     * @param unit The unit of the marks, in pixels.
     */
    private void drawRing(CommandBuffer commands, Shapes shapes, MapCamera camera, Walker walker, double unit)
    {
        locate(camera, walker, 0, unit);
        final int side = getSide(unit);
        final float radius = (float) side;
        final float middle = (float) (y - HALF * side);
        shapes.color(SHADE).fillCircle(commands, (float) x, middle, radius);
        shapes.color(CHOSEN)
              .width((float) Math.max(2, EDGE_WIDTH * 2 * side))
              .circle(commands, (float) x, middle, radius);
    }
}
