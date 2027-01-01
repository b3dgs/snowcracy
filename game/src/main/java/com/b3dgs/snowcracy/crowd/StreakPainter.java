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

import com.b3dgs.lionengine.Angles;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Mesh;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.render.WrapMode;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.viewer.MapCamera;

/**
 * Draws the trails the fast skiers leave on the runs: ribbons that weave around the line of the run as the turns of the
 * skiers do, and let its color be seen between them. They get thinner and clearer behind each skier.
 */
final class StreakPainter
{
    /** The bits of a color before its opacity. */
    private static final int OPACITY = 24;
    /** How much a whole trail is seen, from 0 to 255. */
    private static final double SEEN = 235;
    /** The degrees of a whole turn. */
    private static final double CIRCLE = 360;
    /** How far a trail goes from the line, in units of the marks of the map. */
    private static final double SWAY = 5;
    /** The distance between two turns on the same side, in units of the marks of the map. */
    private static final double TURN = 52;
    /** Half of the width of a whole trail, in units of the marks of the map. */
    private static final double HALF = 2.9;
    /** The part of this width where the trail ends. */
    private static final double THIN = 0.3;
    /** The space between two points of a trail, in pixels. */
    private static final double SPACE = 5;
    /** The shortest part of a line, in pixels: two of its points may be at the same place. */
    private static final double SHORTEST = 1e-6;
    /** The points across a trail: its middle, and its sides where nothing is left of the color. */
    private static final int ACROSS = 3;
    /** The vertices between a point of a trail and the next one. */
    private static final int ROW = Streaks.LANES * ACROSS;
    /** The middle of the only pixel of the picture. */
    private static final double PIXEL = 0.5;
    /** The vertices and the triangles held at first. */
    private static final int CAPACITY = 8192;

    /** The cosine of where each lane is in its turns: they are spread evenly. */
    private static final double[] LANE_COS = new double[Streaks.LANES];
    /** The sine of it. */
    private static final double[] LANE_SIN = new double[Streaks.LANES];

    static
    {
        for (int i = 0; i < Streaks.LANES; i++)
        {
            LANE_COS[i] = Angles.cos(i * CIRCLE / Streaks.LANES);
            LANE_SIN[i] = Angles.sin(i * CIRCLE / Streaks.LANES);
        }
    }

    /** The textures of the renderer. */
    private final TextureStore textures;
    /** One white pixel. */
    private final int white;
    /** All the trails. */
    private final Mesh mesh = new Mesh(CAPACITY, CAPACITY);
    /** The trails drawn. */
    private Streaks streaks;
    /** The unit of the marks, in pixels. */
    private double unit;
    /** Whether the next point goes on from the last one. */
    private boolean joined;
    /** How much a whole trail is seen in this frame, from 0 to 255. */
    private double clearest;

    /**
     * Create the painter.
     * 
     * @param textures The textures of the renderer.
     */
    StreakPainter(TextureStore textures)
    {
        super();
        this.textures = textures;
        white = textures.create(1, 1, new int[]
        {
            CommandBuffer.NO_TINT
        });
    }

    /**
     * Draw the trails, in one piece.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param crowd The skiers.
     * @param size The unit of the marks, in pixels.
     */
    void draw(CommandBuffer commands, MapCamera camera, Crowd crowd, double size)
    {
        streaks = crowd.getStreaks();
        unit = size;
        clearest = SEEN * streaks.getStrength() * crowd.getAlpha();
        mesh.clear();
        final Track[] tracks = crowd.getTracks();
        for (int i = 0; i < tracks.length && clearest >= 1; i++)
        {
            if (tracks[i].getFamily() == null)
            {
                add(commands, camera, tracks[i], i);
            }
        }
        if (mesh.getTriangleCount() > 0)
        {
            commands.add(white, 0, 0, 1, 1).mesh(mesh, WrapMode.CLAMP);
        }
    }

    /**
     * Add the trails of a run.
     * 
     * @param commands The frame.
     * @param camera How the map is seen.
     * @param track The line of the run.
     * @param leg Its index.
     */
    private void add(CommandBuffer commands, MapCamera camera, Track track, int leg)
    {
        final double margin = (SWAY + HALF) * unit;
        final double right = commands.getLogicalWidth() + margin;
        final double bottom = commands.getLogicalHeight() + margin;
        double way = 0;
        boolean shown = false;
        double x = camera.getLeft() + track.getPointX(0) * camera.getScale();
        double y = camera.getTop() + track.getPointY(0) * camera.getScale();
        joined = false;
        for (int i = 1; i < track.count(); i++)
        {
            final double nextX = camera.getLeft() + track.getPointX(i) * camera.getScale();
            final double nextY = camera.getTop() + track.getPointY(i) * camera.getScale();
            final double length = Math.max(SHORTEST, Math.hypot(nextX - x, nextY - y));
            final boolean inside = isInside(x, nextX, -margin, right) && isInside(y, nextY, -margin, bottom);
            // The start of this part is the end of the one before.
            final int first = shown ? 1 : 0;
            shown = inside && track.isPointSeen(i - 1) && track.isPointSeen(i);
            joined &= shown;
            final int parts = shown ? (int) Math.ceil(length / SPACE) : -1;
            for (int j = first; j <= parts; j++)
            {
                final double part = (double) j / parts;
                addRow(leg,
                       Maths.mix(track.getPointShare(i - 1), track.getPointShare(i), part),
                       (way + part * length) / (TURN * unit) * CIRCLE,
                       Maths.mix(x, nextX, part),
                       Maths.mix(y, nextY, part),
                       (y - nextY) / length,
                       (nextX - x) / length);
            }
            way += length;
            x = nextX;
            y = nextY;
        }
    }

    /**
     * Tell whether a part of a line is not all on the same side of the display.
     * 
     * @param start Its start.
     * @param end Its end.
     * @param low The first place of the display.
     * @param high The last one.
     * @return <code>true</code> if it may be on the display.
     */
    private static boolean isInside(double start, double end, double low, double high)
    {
        return Math.max(start, end) >= low && Math.min(start, end) <= high;
    }

    /**
     * Add a point of each trail of a run, and join it to the one before. Where nobody passed, nothing is added.
     * 
     * @param leg The index of the run.
     * @param share The part of the way down, from 0 to 1.
     * @param angle Where it is in its turns, in degrees.
     * @param x The column of the run, in pixels.
     * @param y The line of the run, in pixels.
     * @param sideX The column of the direction across the run, of length 1.
     * @param sideY The line of this direction.
     */
    private void addRow(int leg, double share, double angle, double x, double y, double sideX, double sideY)
    {
        final boolean marked = streaks.isMarked(leg, share);
        final double sin = marked ? Angles.sin(angle) : 0;
        final double cos = marked ? Angles.cos(angle) : 0;
        for (int lane = 0; lane < Streaks.LANES && marked; lane++)
        {
            final double trail = streaks.getTrail(leg, lane, share);
            final int color = streaks.getColor(leg, lane, share);
            final double half = Math.max(1, HALF * unit * Maths.mix(THIN, 1, trail));
            final double sway = SWAY * unit * (sin * LANE_COS[lane] + cos * LANE_SIN[lane]);
            addVertex(x + sideX * (sway - half), y + sideY * (sway - half), color);
            addVertex(x + sideX * sway, y + sideY * sway, (int) (clearest * trail) << OPACITY | color);
            addVertex(x + sideX * (sway + half), y + sideY * (sway + half), color);
        }
        if (joined && marked)
        {
            join();
        }
        joined = marked;
    }

    /**
     * Add a vertex.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param color The color, with its opacity.
     */
    private void addVertex(double x, double y, int color)
    {
        mesh.setColor(mesh.addVertex(x, y, PIXEL, PIXEL), color);
    }

    /**
     * Fill the trails between the last two points added to each one. Where nobody passed, nothing is drawn.
     */
    private void join()
    {
        final int start = mesh.getVertexCount() - 2 * ROW;
        for (int lane = 0; lane < Streaks.LANES; lane++)
        {
            final int first = start + lane * ACROSS;
            final int middle = first + 1;
            if ((mesh.getColor(middle) | mesh.getColor(middle + ROW)) >>> OPACITY != 0)
            {
                fill(first);
                fill(middle);
            }
        }
    }

    /**
     * Fill one half of a trail between two points.
     * 
     * @param first The first vertex of its first point.
     */
    private void fill(int first)
    {
        final int next = first + ROW;
        mesh.addTriangle(first, first + 1, next + 1);
        mesh.addTriangle(first, next + 1, next);
    }

    /**
     * Release the picture.
     */
    void close()
    {
        textures.release(white);
    }
}
