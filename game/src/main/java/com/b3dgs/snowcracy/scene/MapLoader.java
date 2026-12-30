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

import java.util.function.Consumer;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.map.Elevations;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.painting.Look;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.town.Service;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.viewer.Opening;
import com.b3dgs.snowcracy.viewer.PictureFrame;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * Prepares the maps on a loading worker: a whole area, or its view at another size. The map shown stays until the next
 * one is ready.
 */
final class MapLoader
{
    /** The workers. */
    private final Workers workers;
    /** Gives the areas. */
    private final MapSource source;
    /** The game resources. */
    private final Resources resources;
    /** What the days of an area follow. */
    private final SeasonRules rules;
    /** Draws the lifts, runs and names. */
    private final MapOverlay overlay;
    /** Shows the map. */
    private final MapViewer viewer;
    /** Unfolds the map on the neighbors. */
    private final PanelLoader panels;
    /** The ways to the neighbors. */
    private final Ways ways;
    /** Takes the pictures of any area, before the first one. */
    private final Consumer<FirstPictures> starter;
    /** Told when an area or a view is ready. */
    private final Runnable listener;
    /** The area or the view being prepared, <code>null</code> before the first one. */
    private AsyncHandle<?> next;
    /** The area shown, <code>null</code> before the first one. */
    private PisteMap map;
    /** Its days, <code>null</code> before the first one. */
    private Season season;
    /** What was on it at the start. */
    private Start start = Start.EMPTY;
    /** The last area asked. */
    private AreaRequest request = AreaRequest.FIRST;
    /** Its view, <code>null</code> before the first one. */
    private MapView view;
    /** The panel to unfold and to show again after a change of size, 0 for none. */
    private int back;
    /** Whether the pictures of any area are read. */
    private boolean started;
    /** How high the ground seen is, <code>null</code> before the first one. */
    private Elevations elevations;

    /**
     * Create the loader.
     * 
     * @param context What the launcher gives the game.
     * @param workers The workers.
     * @param source Gives the areas.
     * @param strings The text in the language of the player.
     * @param fonts The letters.
     * @param starter Takes the pictures of any area, before the first one.
     * @param listener Told when an area or a view is ready.
     */
    MapLoader(GameContext context,
              Workers workers,
              MapSource source,
              StringTable strings,
              Fonts fonts,
              Consumer<FirstPictures> starter,
              Runnable listener)
    {
        super();
        this.workers = workers;
        this.source = source;
        overlay = new MapOverlay(fonts, strings);
        this.starter = starter;
        this.listener = listener;
        resources = context.getOptions().shaders();
        rules = SeasonRules.load(resources);
        viewer = new MapViewer(context, workers, overlay);
        panels = new PanelLoader(workers, source, viewer, overlay.fade());
        ways = new Ways(this, strings);
    }

    /**
     * Get the ways to the neighbors.
     * 
     * @return The signs at the edges of the map, and where they go.
     */
    Ways getWays()
    {
        return ways;
    }

    /**
     * Get what unfolds the map on the neighbors.
     * 
     * @return The loader of their panels.
     */
    PanelLoader getPanels()
    {
        return panels;
    }

    /**
     * Get what shows the map.
     * 
     * @return The viewer.
     */
    MapViewer getViewer()
    {
        return viewer;
    }

    /**
     * Prepare an area, the first time after the pictures of any area.
     * 
     * @param area The area.
     */
    void load(AreaRequest area)
    {
        request = area;
        back = 0;
        if (started)
        {
            create(area);
        }
        else
        {
            next = workers.submit(() -> FirstPictures.read(resources), pictures ->
            {
                started = true;
                starter.accept(pictures);
                create(area);
            });
        }
    }

    /**
     * Prepare an area on a loading worker.
     * 
     * @param area The area.
     */
    private void create(AreaRequest area)
    {
        final PictureFrame place = viewer.getCamera().getFrame();
        next = workers.submit(() ->
        {
            final PisteMap created = area.createMap(source);
            return prepare(created, area.createSeason(created, rules), area.start(), place);
        }, this::show);
    }

    /**
     * Prepare the last area asked again.
     */
    void reload()
    {
        load(request);
    }

    /**
     * Prepare the area of the next seed.
     */
    void loadNext()
    {
        load(request.next());
    }

    /**
     * Prepare the area of a saved game that does not fit it, without the game.
     */
    void loadFresh()
    {
        load(request.restart());
    }

    /**
     * Prepare the view of the same area at another size.
     */
    void resize()
    {
        final PictureFrame place = viewer.getCamera().getFrame();
        final PisteMap area = map;
        final Season days = season;
        final Start first = start;
        back = viewer.getCamera().getPanel();
        next = workers.submit(() -> prepare(area, days, first, place), this::show);
    }

    /**
     * Forget what is being prepared, and the map shown but not its area.
     */
    void clear()
    {
        panels.clear();
        if (next != null)
        {
            next.cancel();
            next = null;
        }
        viewer.close();
    }

    /**
     * Forget a failure, to go on with the map shown.
     */
    void forgive()
    {
        panels.clear();
        next = AsyncLoading.ready(view);
    }

    /**
     * Tell whether an area or a view is being prepared.
     * 
     * @return <code>true</code> until it is ready or failed.
     */
    boolean isPending()
    {
        return next == null || next.getState() == AsyncState.PENDING;
    }

    /**
     * Check if a saved game does not fit its area.
     * 
     * @return <code>true</code> if it does not.
     */
    boolean isRefused()
    {
        return isFailed() && map == null && request.saved() != null;
    }

    /**
     * Tell whether the last area or view asked could not be prepared.
     * 
     * @return <code>true</code> if it failed.
     */
    boolean isFailed()
    {
        return next != null && next.getState() == AsyncState.FAILED || panels.isFailed();
    }

    /**
     * Get the last area asked.
     * 
     * @return What it is made from.
     */
    AreaRequest getRequest()
    {
        return request;
    }

    /**
     * Get the area shown.
     * 
     * @return The area, <code>null</code> before the first one.
     */
    PisteMap getMap()
    {
        return map;
    }

    /**
     * Get the days of the area shown.
     * 
     * @return The days, <code>null</code> before the first area.
     */
    Season getSeason()
    {
        return season;
    }

    /**
     * Get what was on the area shown at the start.
     * 
     * @return What was on it, on an empty area before the first one.
     */
    Start getStart()
    {
        return start;
    }

    /**
     * Get the view of the area shown.
     * 
     * @return The view, <code>null</code> before the first area.
     */
    MapView getView()
    {
        return view;
    }

    /**
     * Get how high the ground seen is.
     * 
     * @return The ground, <code>null</code> before the first area.
     */
    Elevations getElevations()
    {
        return elevations;
    }

    /**
     * Tell on which side of the view the town is.
     * 
     * @return <code>true</code> if it is in the right half.
     */
    boolean isTownRight()
    {
        return view.getX(map.getEditor().getResort().stations().get(0).getPoint()) > view.getWidth() / 2.0;
    }

    /**
     * Get what the mountain looks like today.
     * 
     * @param days The days.
     * @return The snow and the size of the town.
     */
    static Look getLook(Season days)
    {
        return new Look(days.getSnowpack().getDepths(), days.getTownEditor().getAmenities().getCapacity(Service.BEDS));
    }

    /**
     * Prepare the view of an area, on a loading worker.
     * 
     * @param area The area.
     * @param days Its days.
     * @param first What was on it at the start.
     * @param place The place of the picture.
     * @return The view with its first pictures.
     */
    private Picture prepare(PisteMap area, Season days, Start first, PictureFrame place)
    {
        final MapView opened = source.open(area, place.width(), place.height());
        return new Picture(area,
                           days,
                           first,
                           opened.createElevations(),
                           new Opening(opened, area.getEditor().getResort(), getLook(days), place, overlay));
    }

    /**
     * Show an area or a view that is ready.
     * 
     * @param picture The area and its view.
     */
    private void show(Picture picture)
    {
        map = picture.map;
        season = picture.season;
        start = picture.start;
        request = request.restart();
        elevations = picture.elevations;
        view = picture.opening.getView();
        viewer.open(picture.opening);
        panels.open(map);
        listener.run();
        if (back != 0)
        {
            panels.unfold(back, season.getSnowpack().getDepths());
            back = 0;
        }
    }

    /**
     * An area ready to be shown.
     * 
     * @param map The area.
     * @param season Its days.
     * @param start What was on it at the start.
     * @param elevations How high the ground seen is.
     * @param opening Its view.
     */
    private record Picture(PisteMap map,
                           Season season,
                           Start start,
                           Elevations elevations,
                           Opening opening)
    {
        // Values only.
    }
}
