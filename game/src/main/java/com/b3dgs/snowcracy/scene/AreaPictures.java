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

import java.util.EnumMap;
import java.util.Map;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.snowcracy.hud.SetupPanel;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.painting.Miniature;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.MapSettings;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Paints the small pictures of the mountains to choose from, one after the other. The one of the random mountain
 * follows its settings.
 */
final class AreaPictures
{
    /** The workers. */
    private final Workers workers;
    /** The settings of the new game. */
    private final NewGame game;
    /** Shows the pictures. */
    private final SetupPanel panel;
    /** What each picture shows, or will show. */
    private final Map<Area, MapSettings> painted = new EnumMap<>(Area.class);
    /** The picture being painted, <code>null</code> for none. */
    private AsyncHandle<?> next;

    /**
     * Create without pictures.
     * 
     * @param workers The workers.
     * @param game The settings of the new game.
     * @param panel Shows the pictures.
     */
    AreaPictures(Workers workers, NewGame game, SetupPanel panel)
    {
        super();
        this.workers = workers;
        this.game = game;
        this.panel = panel;
    }

    /**
     * Paint the next picture that is missing or not up to date, unless one is being painted.
     */
    void update()
    {
        for (final Area area : Area.values())
        {
            final MapSettings settings = area == Area.RANDOM ? game.getRandomMountain() : area.createSettings(1);
            if (!isPending() && !settings.equals(painted.get(area)))
            {
                painted.put(area, settings);
                next = workers.submit(() -> Miniature.paint(settings, new Pause()),
                                      pixels -> panel.setPicture(area, pixels));
            }
        }
    }

    /**
     * Tell whether a picture is being painted.
     * 
     * @return <code>true</code> until it is shown.
     */
    boolean isPending()
    {
        return next != null && next.getState() == AsyncState.PENDING;
    }
}
