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

import java.util.List;
import java.util.function.ObjIntConsumer;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.Neighbor;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.SnowDepths;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.viewer.Opening;
import com.b3dgs.snowcracy.viewer.PictureFrame;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Unfolds the map on a neighbor: its panel is prepared on a loading worker the first time it is asked, while the resort
 * lives on.
 */
final class PanelLoader
{
    /** The workers. */
    private final Workers workers;
    /** Gives the areas. */
    private final MapSource source;
    /** Shows the map. */
    private final MapViewer viewer;
    /** Draws a resort of the player. */
    private final MapOverlay overlay;
    /** Draws a resort that is not one of the player. */
    private final MapOverlay pale;
    /** The resorts of the map. */
    private final Estate estate = new Estate();
    /** The area of the player, <code>null</code> before the first one. */
    private PisteMap map;
    /** Its neighbors. */
    private List<Neighbor> neighbors = List.of();
    /** Told when a panel is unfolded, with its ground. */
    private ObjIntConsumer<Elevations> listener;
    /** The panel being prepared, <code>null</code> for none. */
    private AsyncHandle<?> next;
    /** The number of the last panel asked, 0 for none. */
    private int asked;

    /**
     * Create the loader.
     * 
     * @param workers The workers.
     * @param source Gives the areas.
     * @param viewer Shows the map.
     * @param overlay Draws a resort of the player.
     */
    PanelLoader(Workers workers, MapSource source, MapViewer viewer, MapOverlay overlay)
    {
        super();
        this.workers = workers;
        this.source = source;
        this.viewer = viewer;
        this.overlay = overlay;
        pale = overlay.fade();
    }

    /**
     * Tell what to do when a panel is unfolded.
     * 
     * @param unfolded Takes the ground of the panel and its number.
     */
    void setListener(ObjIntConsumer<Elevations> unfolded)
    {
        listener = unfolded;
    }

    /**
     * Take the area of the player, whose panel is the only one shown.
     * 
     * @param area The area.
     */
    void open(PisteMap area)
    {
        if (map != area)
        {
            map = area;
            neighbors = area.getNeighbors();
        }
    }

    /**
     * Get the resorts of the map.
     * 
     * @return Those of the player and those for sale.
     */
    Estate getEstate()
    {
        return estate;
    }

    /**
     * Get the neighbor of a panel.
     * 
     * @param panel The number of the panel, 0 for the one of the player.
     * @return The neighbor, <code>null</code> without one.
     */
    Neighbor getNeighbor(int panel)
    {
        for (int i = 0; i < neighbors.size(); i++)
        {
            if (neighbors.get(i).side() == panel)
            {
                return neighbors.get(i);
            }
        }
        return null;
    }

    /**
     * Unfold the panel of a neighbor, unless one is already being prepared.
     * 
     * @param panel The number of the panel.
     * @param snow The snow of the day.
     */
    void unfold(int panel, SnowDepths snow)
    {
        final Neighbor neighbor = getNeighbor(panel);
        if (neighbor != null && !isPending())
        {
            asked = panel;
            final PisteMap home = map;
            final Partner known = estate.get(panel);
            final Season first = estate.getFirst().season();
            final MapOverlay pen = estate.isOwned(panel) ? overlay : pale;
            final PictureFrame place = viewer.getCamera().getFrame();
            next = workers.submit(() ->
            {
                final Partner partner = known == null ? Partner.create(neighbor, source.create(home, neighbor), first)
                                                      : known;
                final MapView view = source.open(partner.map(), place.width(), place.height());
                return new Panel(partner,
                                 view,
                                 view.createElevations(),
                                 new Opening(view,
                                             partner.map().getEditor().getResort(),
                                             partner.getLook(snow),
                                             place,
                                             pen));
            }, this::show);
        }
    }

    /**
     * Show a panel that is ready.
     * 
     * @param panel The panel.
     */
    private void show(Panel panel)
    {
        next = null;
        estate.unfold(panel.partner, panel.view);
        viewer.unfold(panel.partner.side(), panel.opening);
        listener.accept(panel.elevations, panel.partner.side());
    }

    /**
     * Forget the panel being prepared, or the one that could not be.
     */
    void clear()
    {
        if (next != null)
        {
            next.cancel();
            next = null;
        }
    }

    /**
     * Tell whether a panel is being prepared.
     * 
     * @return <code>true</code> until it is unfolded or failed.
     */
    boolean isPending()
    {
        return next != null && next.getState() == AsyncState.PENDING;
    }

    /**
     * Tell whether the last panel asked could not be prepared.
     * 
     * @return <code>true</code> if it failed.
     */
    boolean isFailed()
    {
        return next != null && next.getState() == AsyncState.FAILED;
    }

    /**
     * Get the panel being prepared.
     * 
     * @return The number of the panel, 0 for none.
     */
    int getPending()
    {
        return isPending() ? asked : 0;
    }

    /**
     * A panel ready to be shown.
     * 
     * @param partner The resort of the neighbor.
     * @param view Its view.
     * @param elevations How high the ground seen is.
     * @param opening Its view.
     */
    private record Panel(Partner partner, MapView view, Elevations elevations, Opening opening)
    {
        // Values only.
    }
}
