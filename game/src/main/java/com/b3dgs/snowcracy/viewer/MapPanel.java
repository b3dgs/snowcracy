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

import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;

/**
 * A panel of the map: its mountain, what is over it, and where it is on the display.
 */
final class MapPanel
{
    /** How far out of the display a panel is prepared, in pixels. */
    private static final double MARGIN = 200;

    /** The number of the panel, 0 for the first one. */
    private final int number;
    /** The mountain. */
    private final GroundLayer ground;
    /** What is over it. */
    private final ResortLayer resort;
    /** Where the panel is. */
    private final MapCamera camera;

    /**
     * Create a panel, not shown yet.
     * 
     * @param number The number of the panel, 0 for the first one.
     * @param camera Where the panel is: the one of the map for the first panel.
     * @param textures The textures.
     * @param workers The workers.
     * @param overlay Draws the runs, the lifts and the names.
     */
    MapPanel(int number, MapCamera camera, TextureStore textures, Workers workers, MapOverlay overlay)
    {
        super();
        this.number = number;
        this.camera = camera;
        ground = new GroundLayer(textures, workers);
        resort = new ResortLayer(textures, workers, overlay);
    }

    /**
     * Show a view.
     * 
     * @param opening The view and its first pictures.
     */
    void open(Opening opening)
    {
        ground.open(opening.getView(), opening.getGround(), opening.getLook());
        resort.open(opening.getView(), opening.getDrawn());
    }

    /**
     * Forget the view.
     */
    void close()
    {
        ground.close();
        resort.close();
    }

    /**
     * Follow the camera of the map.
     * 
     * @param map The camera.
     */
    void follow(MapCamera map)
    {
        if (number != 0)
        {
            camera.follow(map, number == Neighbor.OPPOSITE ? 0 : number);
        }
    }

    /**
     * Prepare what the panel shows. Out of the display it keeps what it has, and leaves the workers to the others.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    void update(double stepSeconds)
    {
        if (isOpen() && camera.isShown(0, MARGIN))
        {
            resort.update(stepSeconds, camera);
            ground.update(stepSeconds, camera, resort.isBusy());
        }
    }

    /**
     * Take the snow and the town of today, shown if they changed enough to be seen. The town of a neighbor stays as it
     * is.
     * 
     * @param day The snow and the town of the day.
     */
    void setLook(Look day)
    {
        final Look look = number == 0 ? day : new Look(day.snow(), ground.getLook().beds());
        if (ground.getLook().isFar(look))
        {
            ground.setLook(look);
        }
    }

    /**
     * Get the number of the panel.
     * 
     * @return The number, 0 for the first one.
     */
    int getNumber()
    {
        return number;
    }

    /**
     * Get the mountain.
     * 
     * @return The mountain.
     */
    GroundLayer getGround()
    {
        return ground;
    }

    /**
     * Get what is over the mountain.
     * 
     * @return The runs, the lifts and the names.
     */
    ResortLayer getResort()
    {
        return resort;
    }

    /**
     * Get where the panel is.
     * 
     * @return The camera.
     */
    MapCamera getCamera()
    {
        return camera;
    }

    /**
     * Tell whether the panel is shown.
     * 
     * @return <code>true</code> if it has a view.
     */
    boolean isOpen()
    {
        return ground.isOpen();
    }

    /**
     * Tell whether all that is on the display is painted for its closeness.
     * 
     * @return <code>false</code> while something is drawn larger or smaller than it was painted.
     */
    boolean isSharp()
    {
        final boolean covered = camera.getScale() <= 1 || ground.isCovered(camera.getLevel());
        return !isOpen() || !camera.isShown(0, 0) || covered && resort.getLevel() == camera.getLevel();
    }
}
