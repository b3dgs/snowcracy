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
 * 
 * <p>
 * The map can unfold: a panel stands at the left of the first one, at its right, or both.
 * </p>
 */
public final class MapViewer
{
    /** The camera. */
    private final MapCamera camera = new MapCamera();
    /** The panels, from left to right: the second one is the first of the map. */
    private final MapPanel[] panels;
    /** The first panel of the map. */
    private final MapPanel home;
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
        final MapOverlay pale = overlay.fade();
        home = new MapPanel(0, camera, textures, workers, overlay);
        panels = new MapPanel[]
        {
            new MapPanel(-1, new MapCamera(), textures, workers, pale), home,
            new MapPanel(1, new MapCamera(), textures, workers, pale)
        };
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
        return frame.x() + side + units * home.getGround().getUnit() * frame.scale();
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
        return side + units * home.getGround().getUnit() * frame.scale();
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
        home.open(opening);
        fold();
    }

    /**
     * Unfold a panel beside the first one.
     * 
     * @param panel The panel, -1 at the left or 1 at the right.
     * @param opening The view of the panel and its first pictures.
     */
    public void unfold(int panel, Opening opening)
    {
        getPanel(panel).open(opening);
        camera.setPanels(Math.min(getFirst(), panel), Math.max(getLast(), panel));
        follow();
    }

    /**
     * Forget all the panels beside the first one.
     */
    private void fold()
    {
        for (final MapPanel panel : panels)
        {
            if (panel != home)
            {
                panel.close();
            }
        }
        camera.setPanels(0, 0);
    }

    /**
     * Forget the view.
     */
    public void close()
    {
        for (final MapPanel panel : panels)
        {
            panel.close();
        }
    }

    /**
     * Tell whether a panel is unfolded.
     * 
     * @param panel The panel, 0 for the first one.
     * @return <code>true</code> if it is shown.
     */
    public boolean isUnfolded(int panel)
    {
        return getPanel(panel).isOpen();
    }

    /**
     * Get where a panel is.
     * 
     * @param panel The panel, 0 for the first one.
     * @return The camera of the panel, which follows the one of the map.
     */
    public MapCamera getCamera(int panel)
    {
        return getPanel(panel).getCamera();
    }

    /**
     * Get a panel.
     * 
     * @param panel The number of the panel, 0 for the first one.
     * @return The panel.
     */
    private MapPanel getPanel(int panel)
    {
        return panels[panel + 1];
    }

    /**
     * Get the panel at the left end of the map.
     * 
     * @return The number of the panel.
     */
    private int getFirst()
    {
        return isUnfolded(-1) ? -1 : 0;
    }

    /**
     * Get the panel at the right end of the map.
     * 
     * @return The number of the panel.
     */
    private int getLast()
    {
        return isUnfolded(1) ? 1 : 0;
    }

    /**
     * Put all the panels where the camera is.
     */
    private void follow()
    {
        for (int i = 0; i < panels.length; i++)
        {
            panels[i].follow(camera);
        }
    }

    /**
     * Take the snow and the town of today, shown if they changed enough to be seen.
     * 
     * @param look The snow and the town of the day, the one of the first panel.
     */
    public void setLook(Look look)
    {
        for (final MapPanel panel : panels)
        {
            if (panel.isOpen())
            {
                panel.setLook(look);
            }
        }
    }

    /**
     * Take the resort of today.
     * 
     * @param today The resort.
     */
    public void setResort(Resort today)
    {
        home.getResort().setResort(today);
    }

    /**
     * Move the camera and prepare what it shows.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    public void update(double stepSeconds)
    {
        camera.update(stepSeconds);
        follow();
        for (int i = 0; i < panels.length; i++)
        {
            panels[i].update(stepSeconds);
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
        // The last tiles of a panel pass over its edge: the next one covers them.
        for (int i = 0; i < panels.length; i++)
        {
            if (panels[i].isOpen() && panels[i].getCamera().isShown(0, 0))
            {
                panels[i].getGround().draw(pen, panels[i].getCamera());
            }
        }
    }

    /**
     * Draw the runs, the lifts and the names, over the mountain.
     * 
     * @param commands The frame.
     */
    public void drawResort(CommandBuffer commands)
    {
        pen.setCommands(commands);
        for (int i = 0; i < panels.length; i++)
        {
            if (panels[i].isOpen() && panels[i].getCamera().isShown(0, 0))
            {
                panels[i].getResort().draw(pen, panels[i].getCamera());
            }
        }
    }

    /**
     * Draw the title of the panel in the middle of the display, and the legend.
     * 
     * @param commands The frame.
     */
    public void drawPlates(CommandBuffer commands)
    {
        pen.setCommands(commands);
        getPanel(camera.getPanel()).getResort().drawTitle(pen, camera);
        home.getResort().drawLegend(pen, camera);
    }

    /**
     * Tell whether a view is shown.
     * 
     * @return <code>true</code> if there is one.
     */
    public boolean isOpen()
    {
        return home.isOpen();
    }

    /**
     * Tell whether all that is on the display is painted for its closeness.
     * 
     * @return <code>false</code> while something is drawn larger or smaller than it was painted.
     */
    public boolean isSharp()
    {
        boolean sharp = !camera.isMoving();
        for (final MapPanel panel : panels)
        {
            sharp &= panel.isSharp();
        }
        return sharp;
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
        return home.getGround().getCount();
    }
}
