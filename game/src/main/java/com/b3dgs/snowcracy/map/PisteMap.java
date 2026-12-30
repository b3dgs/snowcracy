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
package com.b3dgs.snowcracy.map;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.b3dgs.snowcracy.painting.MapPainter;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.resort.ResortPlanner;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * A ski area with the resort the player plans on it, which gives its view at any size. It takes seconds to create and
 * to paint, and touches nothing of the engine: a loading worker does both.
 */
public final class PisteMap
{
    /** The width of the view the resort is planned with, in pixels: the resort is the same on every display. */
    private static final int PLAN_WIDTH = 1920;
    /** The height of the view the resort is planned with, in pixels. */
    private static final int PLAN_HEIGHT = 1200;

    /** The ground. */
    private final Terrain terrain;
    /** The resort at the start: the forest was cut for its runs, and is not for the ones the player only plans. */
    private final Resort built;
    /** The resort the player plans. */
    private final ResortEditor editor;
    /** The area this one goes on from, <code>null</code> for the one of the player. */
    private final PisteMap first;
    /** The painter of the last view, which the views of the neighbors go on from. */
    private final AtomicReference<MapPainter> last = new AtomicReference<>();

    /**
     * Create a ski area. The same ground and start always give the same one.
     * 
     * @param terrain The ground.
     * @param start What is on it.
     */
    public PisteMap(Terrain terrain, Start start)
    {
        super();
        this.terrain = terrain;
        first = null;
        final ResortPlanner planner = new ResortPlanner(terrain, new Panorama(terrain, PLAN_WIDTH, PLAN_HEIGHT));
        built = start.development() == 0 ? planner.planTown() : planner.plan(start.getShare());
        editor = planner.createEditor(built);
    }

    /**
     * Create the area of a neighbor.
     * 
     * @param first The area of the player.
     * @param neighbor The neighbor.
     */
    private PisteMap(PisteMap first, Neighbor neighbor)
    {
        super();
        this.first = first;
        terrain = neighbor.createTerrain(first.terrain);
        final ResortPlanner planner = new ResortPlanner(terrain,
                                                        new Panorama(terrain, PLAN_WIDTH, PLAN_HEIGHT),
                                                        first.built,
                                                        neighbor.name());
        built = neighbor.isFree() ? planner.planTown() : planner.plan(neighbor.share());
        editor = planner.createEditor(built);
    }

    /**
     * Create the area of a neighbor, whose landscape goes on from this one, or is behind its ridge. It
     * takes as long as this one.
     * 
     * @param neighbor The neighbor.
     * @return The area.
     */
    public PisteMap createNeighbor(Neighbor neighbor)
    {
        return new PisteMap(this, neighbor);
    }

    /**
     * Get the neighbors of this area.
     * 
     * @return The neighbors, one on a side at most, and the one of the opposite valley.
     */
    public List<Neighbor> getNeighbors()
    {
        return Neighbor.createAll(terrain.getSettings(), built.name());
    }

    /**
     * Get the resort the player plans.
     * 
     * @return The editor of the resort.
     */
    public ResortEditor getEditor()
    {
        return editor;
    }

    /**
     * Get the ground.
     * 
     * @return The ground.
     */
    public Terrain getTerrain()
    {
        return terrain;
    }

    /**
     * Paint the view of the area. The one of a neighbor goes on from the last view of the area of the player.
     * 
     * @param width The width of the picture, in pixels.
     * @param height The height of the picture, in pixels.
     * @return The view.
     */
    public MapView createView(int width, int height)
    {
        final Panorama panorama = new Panorama(terrain, width, height);
        final MapPainter beside = first == null || terrain.isOpposite() ? null : first.last.get();
        final MapPainter painter = new MapPainter(terrain, panorama, built, beside);
        last.set(painter);
        return new MapView(panorama, terrain.getSettings().exposure(), painter.paint(), painter::paint);
    }
}
