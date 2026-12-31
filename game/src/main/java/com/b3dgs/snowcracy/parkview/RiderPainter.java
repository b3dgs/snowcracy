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
package com.b3dgs.snowcracy.parkview;

import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.snowcracy.isometric.Atlas;
import com.b3dgs.snowcracy.parklife.ParkLife;
import com.b3dgs.snowcracy.parklife.Rider;

/**
 * Draws the riders of the snowpark among what stands there.
 */
final class RiderPainter
{
    /** The column of the feet in the picture of a rider, against its width. */
    private static final double FOOT_X = 0.5;
    /** The line of the feet in the picture of a rider, against its height. */
    private static final double FOOT_Y = 50.0 / ParkSheet.RIDER;
    /** The height at which a shadow is half as dark, in meters. */
    private static final double FAINT = 4;

    /** Where the park is in the frame. */
    private final ParkCamera camera;
    /** The riders. */
    private final ParkLife life;
    /** The pictures, <code>null</code> before they are made. */
    private ParkSheet sheet;
    /** Their texture. */
    private int texture;
    /** The light. */
    private int tint;
    /** The next rider to draw. */
    private int next;

    /**
     * Create the painter.
     * 
     * @param camera Where the park is in the frame.
     * @param life The riders.
     */
    RiderPainter(ParkCamera camera, ParkLife life)
    {
        super();
        this.camera = camera;
        this.life = life;
    }

    /**
     * Take other pictures.
     * 
     * @param made The pictures.
     * @param handle Their texture.
     */
    void setSheet(ParkSheet made, int handle)
    {
        sheet = made;
        texture = handle;
    }

    /**
     * Start a frame.
     * 
     * @param light The light.
     */
    void start(int light)
    {
        tint = light;
        next = 0;
    }

    /**
     * Draw the riders who are behind something.
     * 
     * @param commands The frame.
     * @param depth The depth of this thing.
     */
    void draw(CommandBuffer commands, int depth)
    {
        while (next < life.getCount() && life.get(next).getDepth() < depth)
        {
            draw(commands, life.get(next));
            next++;
        }
    }

    /**
     * Draw a rider and the shadow.
     * 
     * @param commands The frame.
     * @param rider The rider.
     */
    private void draw(CommandBuffer commands, Rider rider)
    {
        final double x = camera.getColumn(rider.getX(), rider.getY());
        final double air = rider.getHeight() - rider.getGround();
        final Atlas.Region shadow = sheet.getShadow();
        if (draw(commands,
                 shadow,
                 x - shadow.width() / 2.0,
                 camera.getLine(rider.getX(), rider.getY(), rider.getGround()) - shadow.height() / 2.0))
        {
            commands.alpha((float) (FAINT / (FAINT + air)));
        }
        final Atlas.Region region = sheet.getRider(rider.getPose(), rider.getLook());
        if (draw(commands,
                 region,
                 x - region.width() * FOOT_X,
                 camera.getLine(rider.getX(), rider.getY(), rider.getHeight()) - region.height() * FOOT_Y))
        {
            commands.tint(tint);
        }
    }

    /**
     * Draw a picture if it is in the frame.
     * 
     * @param commands The frame.
     * @param region Its place in the sheet.
     * @param x Its first column, in pixels.
     * @param y Its first line, in pixels.
     * @return <code>true</code> if it was drawn.
     */
    private boolean draw(CommandBuffer commands, Atlas.Region region, double x, double y)
    {
        final boolean seen = x + region.width() > 0 && x < camera.getFrameWidth()
                             && y + region.height() > 0 && y < camera.getFrameHeight();
        if (seen)
        {
            commands.add(texture, region.x(), region.y(), region.width(), region.height())
                    .position((float) Math.rint(x), (float) Math.rint(y));
        }
        return seen;
    }
}
