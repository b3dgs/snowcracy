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

import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * All that shows a view at once, prepared on a loading worker.
 */
public final class Opening
{
    /** The view. */
    private final MapView view;
    /** The snow and the town. */
    private final Look look;
    /** The mountain. */
    private final int[] ground;
    /** What is over it. */
    private final ResortLayer.Drawn drawn;

    /**
     * Prepare a view.
     * 
     * @param view The view.
     * @param resort The resort.
     * @param look The snow and the town of the day.
     * @param frame The place of the whole map.
     * @param overlay Draws the runs, the lifts and the names.
     */
    public Opening(MapView view, Resort resort, Look look, PictureFrame frame, MapOverlay overlay)
    {
        super();
        this.view = view;
        this.look = look;
        ground = view.drawGround(look);
        drawn = ResortLayer.prepare(view, resort, frame, overlay);
    }

    /**
     * Get the view.
     * 
     * @return The view.
     */
    public MapView getView()
    {
        return view;
    }

    /**
     * Get the snow and the town.
     * 
     * @return The snow and the town of the day.
     */
    Look getLook()
    {
        return look;
    }

    /**
     * Get the picture of the mountain.
     * 
     * @return The pixels, row by row.
     */
    int[] getGround()
    {
        return ground;
    }

    /**
     * Get what is over the mountain.
     * 
     * @return The runs, the lifts, the names, the title and the legend.
     */
    ResortLayer.Drawn getDrawn()
    {
        return drawn;
    }
}
