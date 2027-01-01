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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import com.b3dgs.snowcracy.hud.Sale;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.viewer.MapCamera;
import com.b3dgs.snowcracy.viewer.MapViewer;

/**
 * The resorts of the map: those of the player, and the neighbors visited so far, which are for sale. The player builds
 * in the one shown, or in the first one while a resort for sale is shown.
 */
final class Estate
{
    /** The number of panels of a map: beside the first one, this one, and on the other side. */
    private static final int PANELS = 4;

    /** The resorts, by panel from left to right, <code>null</code> where nothing is known yet. */
    private final Partner[] partners = new Partner[PANELS];
    /** The view of each of them, <code>null</code> before it is unfolded. */
    private final MapView[] views = new MapView[PANELS];
    /** What the player plans in each of them, <code>null</code> before it is unfolded. */
    private final Planning[] plannings = new Planning[PANELS];
    /** The panel of the resort the player builds in. */
    private int used;
    /** The panel shown. */
    private int visited;

    /**
     * Create without a resort.
     */
    Estate()
    {
        super();
    }

    /**
     * Take the first resort of the player. The others are kept if it is still the same.
     * 
     * @param first The first resort.
     * @param owned The other resorts of the player.
     * @param view The view of the first one.
     */
    void open(Partner first, Collection<Partner> owned, MapView view)
    {
        if (getFirst() == null || getFirst().map() != first.map())
        {
            Arrays.fill(partners, null);
            Arrays.fill(plannings, null);
            for (final Partner partner : owned)
            {
                partners[partner.side() + 1] = partner;
            }
            used = 0;
        }
        visited = 0;
        Arrays.fill(views, null);
        unfold(first, view);
    }

    /**
     * Take the view of a resort.
     * 
     * @param partner The resort.
     * @param view Its view.
     */
    void unfold(Partner partner, MapView view)
    {
        final int index = partner.side() + 1;
        partners[index] = partner;
        views[index] = view;
        if (plannings[index] == null)
        {
            plannings[index] = new Planning(partner.map().getEditor(), view);
            plannings[index].getParkTool().setPark(partner.season().getPark().getEditor());
        }
        else
        {
            plannings[index].setView(view);
        }
    }

    /**
     * Follow the panel shown: the player builds in its resort once it is theirs, with the same tool in hand. What is
     * half drawn is finished or given up first.
     * 
     * @param panel The panel shown.
     * @return <code>true</code> if another resort is used or shown.
     */
    boolean follow(int panel)
    {
        final int next = isOwned(panel) && views[panel + 1] != null ? panel : 0;
        final Planning before = getPlanning();
        final boolean moved = next != used && before.getPoints().isEmpty();
        if (moved)
        {
            final Tool tool = before.getTool();
            final Planning after = plannings[next + 1];
            before.choose(Tool.SELECT);
            after.choose(Tool.SELECT);
            if (tool != Tool.SELECT)
            {
                after.choose(tool);
            }
            used = next;
        }
        final boolean other = visited != panel;
        visited = panel;
        return moved || other;
    }

    /**
     * Buy the resort shown.
     * 
     * @return <code>true</code> if it is now one of the player.
     */
    boolean buy()
    {
        final Partner partner = partners[visited + 1];
        return partner != null && getSeason().buy(partner.season());
    }

    /**
     * Merge with the resort shown.
     * 
     * @return <code>true</code> if it was merged.
     */
    boolean merge()
    {
        final Partner partner = partners[visited + 1];
        return partner != null && getSeason().merge(partner.season());
    }

    /**
     * Get what the resort shown costs.
     * 
     * @return The offer, <code>null</code> if it is not for sale.
     */
    Sale getSale()
    {
        final Partner partner = partners[visited + 1];
        final Sale sale;
        if (partner == null || isOwned(visited))
        {
            sale = null;
        }
        else
        {
            final Resort resort = partner.map().getEditor().getResort();
            final Season own = getSeason();
            sale = new Sale(resort,
                            partner.season().getBudget().getPrice(),
                            own.getFree(),
                            own.getVisitors().getFame(),
                            own.getRules().prices().budget().merger());
        }
        return sale;
    }

    /**
     * Tell whether a resort is one of the player.
     * 
     * @param panel Its panel.
     * @return <code>true</code> if the player builds there.
     */
    boolean isOwned(int panel)
    {
        final Partner partner = partners[panel + 1];
        return partner != null && getFirst().season().isOwned(partner.season());
    }

    /**
     * Get the picture of a panel.
     * 
     * @param panel The panel.
     * @return The picture, <code>null</code> if it is not unfolded.
     */
    MapView getView(int panel)
    {
        return views[panel + 1];
    }

    /**
     * Get a resort.
     * 
     * @param panel Its panel.
     * @return The resort, <code>null</code> if it is not known yet.
     */
    Partner get(int panel)
    {
        return partners[panel + 1];
    }

    /**
     * Get the first resort of the player.
     * 
     * @return The resort, <code>null</code> before the first area.
     */
    Partner getFirst()
    {
        return partners[1];
    }

    /**
     * Get the resorts of the player, without the first one.
     * 
     * @return The resorts bought.
     */
    List<Partner> getBought()
    {
        final List<Partner> bought = new ArrayList<>();
        for (final Partner partner : partners)
        {
            if (partner != null && partner.side() != 0 && isOwned(partner.side()))
            {
                bought.add(partner);
            }
        }
        return bought;
    }

    /**
     * Get the panel of the resort the player builds in.
     * 
     * @return The panel, 0 for the first one.
     */
    int getUsed()
    {
        return used;
    }

    /**
     * Get what the player plans in the resort used.
     * 
     * @return The planning, <code>null</code> before the first area.
     */
    Planning getPlanning()
    {
        return plannings[used + 1];
    }

    /**
     * Get the days of the resort used, once there is an area.
     * 
     * @return The days.
     */
    Season getSeason()
    {
        return partners[used + 1].season();
    }

    /**
     * Point at the map, unless it is on another resort.
     * 
     * @param viewer Shows the map.
     * @param x The column of the pointer.
     * @param y The line of the pointer.
     * @return <code>true</code> if it is on the resort used.
     */
    boolean aim(MapViewer viewer, double x, double y)
    {
        final MapCamera camera = viewer.getCamera(used);
        final boolean mine = viewer.isOn(used, x);
        if (mine)
        {
            getPlanning().move(camera.getPictureX(x), camera.getPictureY(y));
        }
        else
        {
            getPlanning().leave();
        }
        return mine;
    }

    /**
     * Check if the player has something to lose on this map.
     * 
     * @return <code>true</code> if something was changed or bought, or if a resort has already lived.
     */
    boolean isPlayed()
    {
        final ResortEditor editor = getPlanning().getEditor();
        final boolean changed = editor.isChanged() || getSeason().getTownEditor().isChanged();
        final Season season = getSeason();
        final boolean lived = season.getRules().calendar().isStarted(season.getTime())
                              && !editor.getResort().lifts().isEmpty();
        return changed || lived || !getBought().isEmpty();
    }

    /**
     * Tell on which side of the view the town of the resort used is.
     * 
     * @return <code>true</code> if it is in the right half.
     */
    boolean isTownRight()
    {
        final Planning planning = getPlanning();
        final MapView view = planning.getView();
        return view.getX(planning.getEditor().getResort().stations().get(0).getPoint()) > view.getWidth() / 2.0;
    }
}
