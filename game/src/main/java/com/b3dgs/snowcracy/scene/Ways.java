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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.hud.PanelWay;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.overlay.Words;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapViewer;

/**
 * The ways from the resort shown to the ones beside it: the map unfolds there the first time, then slides.
 */
final class Ways
{
    /** The number of states of a side of the map. */
    private static final int STATES = 4;
    /** Nothing shown yet. */
    private static final int NONE = -1;

    /** Prepares the map. */
    private final MapLoader loader;
    /** The texts. */
    private final StringTable strings;
    /** The names. */
    private final Words words;
    /** What the signs show, <code>NONE</code> to show them again. */
    private int shown = NONE;
    /** Whether the player had a tool. */
    private boolean placing;

    /**
     * Create the ways.
     * 
     * @param loader Prepares the map.
     * @param strings The texts.
     */
    Ways(MapLoader loader, StringTable strings)
    {
        super();
        this.loader = loader;
        this.strings = strings;
        words = new Words(strings);
    }

    /**
     * Show the signs again, for another area or another size.
     */
    void forget()
    {
        shown = NONE;
    }

    /**
     * Go to the resort on a side of the one shown.
     * 
     * @param side The side: -1 at the left, 1 at the right.
     */
    void go(int side)
    {
        final MapViewer viewer = loader.getViewer();
        final int panel = viewer.getCamera().getPanel() + side;
        if (panel == 0 || Math.abs(panel) == 1 && viewer.isUnfolded(panel))
        {
            viewer.getCamera().slide(panel);
        }
        else
        {
            loader.getPanels().unfold(panel, loader.getSeason().getSnowpack().getDepths());
        }
    }

    /**
     * Show the signs of what is shown, only when it changes. They are for the whole map: closer, the player moves it.
     * The map goes back to the area of the player when a tool is taken: it is of no use elsewhere.
     * 
     * @param hud Shows the signs.
     * @param tool Whether the player has a tool.
     */
    void show(Hud hud, boolean tool)
    {
        if (tool && !placing && loader.getViewer().getCamera().getPanel() != 0)
        {
            loader.getViewer().getCamera().slide(0);
        }
        placing = tool;
        final MapCamera camera = loader.getViewer().getCamera();
        final int panel = camera.getPanel();
        final int whole = camera.isWhole() ? 1 : 0;
        final int state = ((panel + 1) * STATES + loader.getPanels().getPending() + 1) * 2 + whole;
        if (state != shown)
        {
            shown = state;
            hud.showWays(camera.isWhole() ? getWay(panel - 1) : null, camera.isWhole() ? getWay(panel + 1) : null);
        }
    }

    /**
     * Get the way to a panel.
     * 
     * @param panel The number of the panel.
     * @return The way, <code>null</code> without a resort there.
     */
    private PanelWay getWay(int panel)
    {
        final Neighbor neighbor = loader.getPanels().getNeighbor(panel);
        final PanelWay way;
        if (panel == 0)
        {
            way = new PanelWay(words.get(loader.getMap().getEditor().getResort().name()),
                               strings.get("way.home"),
                               false);
        }
        else if (neighbor == null)
        {
            way = null;
        }
        else
        {
            final boolean busy = loader.getPanels().getPending() == panel;
            final String place = neighbor.far() ? "way.far" : "way.pass";
            way = new PanelWay(words.get(neighbor.name()), strings.get(busy ? "way.unfolding" : place), busy);
        }
        return way;
    }
}
