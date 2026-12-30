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
package com.b3dgs.snowcracy.viewer;

import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * Shows the map where its camera looks. The map is painted for each closeness, in tiles, on loading workers: what is
 * already painted is drawn larger or smaller until then, so that the map never stops.
 */
public final class MapViewer
{
    /** The camera. */
    private final MapCamera camera = new MapCamera();
    /** The mountain. */
    private final GroundLayer ground;
    /** What is over it. */
    private final ResortLayer resort;
    /** Draws the pictures. */
    private final TilePen pen;

    /**
     * Create the viewer.
     * 
     * @param context What the launcher gives the game.
     * @param workers The workers.
     * @param overlay Draws the runs, the lifts and the names.
     */
    public MapViewer(GameContext context, Workers workers, MapOverlay overlay)
    {
        super();
        final TextureStore textures = context.getRenderer().getTextureStore();
        ground = new GroundLayer(textures, workers);
        resort = new ResortLayer(textures, workers, overlay);
        pen = new TilePen(context.getRenderer());
    }

    /**
     * Take the size of the display.
     * 
     * @param width The width, in pixels.
     * @param height The height, in pixels.
     */
    public void setFrame(int width, int height)
    {
        camera.setFrame(PictureFrame.of(width, height), width, height);
    }

    /**
     * Get a column beside a side of the whole map, whatever the camera shows.
     * 
     * @param units How far from the left, in units of the marks of the map, or from the right if it is negative.
     * @return The column of the display, in pixels.
     */
    public double getX(double units)
    {
        final PictureFrame frame = camera.getFrame();
        final double side = units < 0 ? (double) frame.width() * frame.scale() : 0;
        return frame.x() + side + units * ground.getUnit() * frame.scale();
    }

    /**
     * Get a line under the top or over the bottom of the whole map, whatever the camera shows.
     * 
     * @param units How far from the top, in units of the marks of the map, or from the bottom if it is negative.
     * @return The line of the display, in pixels.
     */
    public double getY(double units)
    {
        final PictureFrame frame = camera.getFrame();
        final double side = units < 0 ? getBottom() : frame.y();
        return side + units * ground.getUnit() * frame.scale();
    }

    /**
     * Get the line under the whole map, whatever the camera shows.
     * 
     * @return The line of the display, in pixels.
     */
    public double getBottom()
    {
        final PictureFrame frame = camera.getFrame();
        return frame.y() + (double) frame.height() * frame.scale();
    }

    /**
     * Show a view.
     * 
     * @param opening The view and its first pictures.
     */
    public void open(Opening opening)
    {
        ground.open(opening.getView(), opening.getGround(), opening.getLook());
        resort.open(opening.getView(), opening.getDrawn());
    }

    /**
     * Forget the view.
     */
    public void close()
    {
        ground.close();
        resort.close();
    }

    /**
     * Take the snow and the town of today, shown if they changed enough to be seen.
     * 
     * @param look The snow and the town of the day.
     */
    public void setLook(Look look)
    {
        if (ground.getLook().isFar(look))
        {
            ground.setLook(look);
        }
    }

    /**
     * Take the resort of today.
     * 
     * @param today The resort.
     */
    public void setResort(Resort today)
    {
        resort.setResort(today);
    }

    /**
     * Move the camera and prepare what it shows.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    public void update(double stepSeconds)
    {
        camera.update(stepSeconds);
        if (isOpen())
        {
            resort.update(stepSeconds, camera);
            ground.update(stepSeconds, camera, resort.isBusy());
        }
    }

    /**
     * Draw the mountain.
     * 
     * @param commands The frame.
     */
    public void drawGround(CommandBuffer commands)
    {
        pen.setCommands(commands);
        ground.draw(pen, camera);
    }

    /**
     * Draw the runs, the lifts and the names, over the mountain.
     * 
     * @param commands The frame.
     */
    public void drawResort(CommandBuffer commands)
    {
        pen.setCommands(commands);
        resort.draw(pen, camera);
    }

    /**
     * Draw the title and the legend.
     * 
     * @param commands The frame.
     */
    public void drawPlates(CommandBuffer commands)
    {
        pen.setCommands(commands);
        resort.drawPlates(pen, camera);
    }

    /**
     * Tell whether a view is shown.
     * 
     * @return <code>true</code> if there is one.
     */
    public boolean isOpen()
    {
        return ground.isOpen();
    }

    /**
     * Tell whether all that is on the display is painted for its closeness.
     * 
     * @return <code>false</code> while something is drawn larger or smaller than it was painted.
     */
    public boolean isSharp()
    {
        return !camera.isMoving()
               && resort.getLevel() == camera.getLevel()
               && (camera.getScale() <= 1 || ground.isCovered(camera.getLevel()));
    }

    /**
     * Get the camera.
     * 
     * @return The camera.
     */
    public MapCamera getCamera()
    {
        return camera;
    }

    /**
     * Get the number of tiles of the mountain.
     * 
     * @return The count.
     */
    int getTiles()
    {
        return ground.getCount();
    }
}
