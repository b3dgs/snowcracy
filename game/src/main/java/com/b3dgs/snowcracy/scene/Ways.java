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
import com.b3dgs.snowcracy.viewer.MapViewer;

/**
 * The ways from the resort shown to the ones beside it: the map unfolds there the first time, then slides.
 */
final class Ways
{
    /** The number of states of a side of the map. */
    private static final int STATES = 5;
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
        final int panel = loader.getViewer().getPanel();
        if (panel != Neighbor.OPPOSITE && Math.abs(panel + side) <= 1)
        {
            reach(panel + side);
        }
    }

    /**
     * Go over the ridge to the resort of the opposite valley, or back.
     */
    void cross()
    {
        reach(loader.getViewer().getPanel() == Neighbor.OPPOSITE ? 0 : Neighbor.OPPOSITE);
    }

    /**
     * Go to a panel, which is prepared the first time.
     * 
     * @param panel The number of the panel.
     */
    void reach(int panel)
    {
        final MapViewer viewer = loader.getViewer();
        if (!viewer.isUnfolded(panel))
        {
            loader.getPanels().unfold(panel, loader.getSeason().getSnowpack().getDepths());
        }
        else if (panel == Neighbor.OPPOSITE || viewer.getPanel() == Neighbor.OPPOSITE)
        {
            viewer.turn(panel == Neighbor.OPPOSITE);
        }
        else
        {
            viewer.getCamera().slide(panel);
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
        if (tool && !placing && !loader.getEstate().isOwned(loader.getViewer().getPanel()))
        {
            reach(0);
        }
        placing = tool;
        final boolean whole = loader.getViewer().getCamera().isWhole();
        final int panel = loader.getViewer().getPanel();
        final int state = ((panel + 1) * STATES + loader.getPanels().getPending() + 1) * 2 + (whole ? 1 : 0);
        if (state != shown)
        {
            shown = state;
            if (!whole)
            {
                hud.showWays(null, null, null);
            }
            else if (panel == Neighbor.OPPOSITE)
            {
                hud.showWays(null, null, getWay(0));
            }
            else
            {
                hud.showWays(getWay(panel - 1),
                             panel < 1 ? getWay(panel + 1) : null,
                             panel == 0 ? getWay(Neighbor.OPPOSITE) : null);
            }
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
            way = new PanelWay(words.get(neighbor.name()), strings.get(getNote(neighbor, busy)), busy);
        }
        return way;
    }

    /**
     * Get what a sign tells under the name of the resort.
     * 
     * @param neighbor The resort.
     * @param busy Whether the map is being prepared there.
     * @return The key of the text.
     */
    private static String getNote(Neighbor neighbor, boolean busy)
    {
        final String note;
        if (neighbor.isOpposite())
        {
            note = busy ? "way.turning" : "way.ridge";
        }
        else if (busy)
        {
            note = "way.unfolding";
        }
        else if (neighbor.isFree())
        {
            note = "way.free";
        }
        else
        {
            note = neighbor.far() ? "way.far" : "way.pass";
        }
        return note;
    }
}
