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
package com.b3dgs.snowcracy.painting;

import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Building;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Paints the picture behind the map, as a painter would: snow in calm tones with clean shadows, strokes of the brush on
 * the cliffs, haze in the distance, then water, roads, forest and streets. The town goes over it, in {@link Painting}.
 */
public final class MapPainter // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The pixels painted around a part of the picture, so that a stroke or a crest goes on from a part to the next. */
    private static final int MARGIN = 24;

    /** The ground. */
    private final Terrain terrain;
    /** The whole picture. */
    private final Panorama whole;
    /** The resort. */
    private final Resort resort;
    /** The relief of the ski area. */
    private final Relief near;
    /** The relief of the far ranges. */
    private final Relief far;
    /** The strokes of the brush on the whole picture. */
    private final Brush brush;
    /** The broad streaks of the whole picture. */
    private final Streaks streaks;
    /** The trees. */
    private final Forest forest;

    /**
     * Create the painter: it prepares what the whole picture and its parts share.
     * 
     * @param terrain The ground.
     * @param panorama The view, of the size of the whole picture.
     * @param resort The resort.
     */
    public MapPainter(Terrain terrain, Panorama panorama, Resort resort)
    {
        this(terrain, panorama, resort, null);
    }

    /**
     * Create the painter of a panel that goes on from another one.
     * 
     * @param terrain The ground.
     * @param panorama The view, of the size of the whole picture.
     * @param resort The resort.
     * @param beside The painter of the first panel of the map, at the same size, <code>null</code> to create it.
     */
    public MapPainter(Terrain terrain, Panorama panorama, Resort resort, MapPainter beside)
    {
        super();
        this.terrain = terrain;
        this.resort = resort;
        whole = panorama;
        near = Relief.createNear(terrain);
        far = Relief.createFar(terrain);
        final FallLines lines = new FallLines(panorama, near, far, terrain.getPause());
        brush = new Brush(lines);
        streaks = new Streaks(terrain.getNoise(), lines);
        forest = new Forest(new Subject(terrain, panorama, resort, true),
                            near,
                            streaks,
                            beside == null ? null : beside.forest);
    }

    /**
     * Paint the whole picture. The same subject always gives the same picture.
     * 
     * @return The picture, for any snow.
     */
    public Painting paint()
    {
        return paint(whole, brush, 0);
    }

    /**
     * Paint a square part of the picture at another size, with the details seen from there. Two parts side by side meet
     * without a seam. Several threads can do it at the same time.
     * 
     * @param zoom The size of the picture the part is cut from, against the whole one.
     * @param left The first column of the part.
     * @param top The first line of the part.
     * @param side The width and the height of the part, in pixels.
     * @return The part, for any snow.
     */
    public Painting paint(double zoom, int left, int top, int side)
    {
        final int size = side + 2 * MARGIN;
        final Panorama part = whole.cut(zoom, left - MARGIN, top - MARGIN, size, size);
        final Brush fine = new Brush(new FallLines(part, near, far, terrain.getPause()), brush);
        return paint(part, fine, MARGIN).crop(MARGIN, side);
    }

    /**
     * Paint a view.
     * 
     * @param view The view.
     * @param strokes The strokes of the brush on it.
     * @param margin The pixels on each side that are cut off later: their ground is not painted.
     * @return The picture.
     */
    private Painting paint(Panorama view, Brush strokes, int margin)
    {
        final int width = view.getWidth();
        final int height = view.getHeight();
        final SnowCover cover = new SnowCover(width * height, terrain.getSettings().exposure());
        final Canvas white = new Canvas(width, height, cover, Ink.DEEP);
        final Canvas green = new Canvas(width, height, cover, Ink.DUSK);
        final Subject subject = new Subject(terrain, view, resort, true);
        final Spot spot = new Spot(subject, near, far, strokes);
        new GroundPainter(subject, streaks).paint(spot, white.getPixels(), green.getPixels(), cover, margin);
        paint(subject, white);
        paint(new Subject(terrain, view, resort, false), green);
        final TownSketch town = TownSketch.of(terrain, view, MapPainter::isGrowing, resort);
        return new Painting(width, white.getPixels(), green.getPixels(), cover, town, terrain.getPause());
    }

    /**
     * Tell whether a building is painted with the town, that grows, and not with the ground as the hamlets are.
     * 
     * @param building The building.
     * @return <code>true</code> if it is.
     */
    private static boolean isGrowing(Building building)
    {
        return building.beds() > 0 || building.kind() != Building.Kind.CHALET;
    }

    /**
     * Paint what is on the ground, without the town.
     * 
     * @param shown What is painted.
     * @param canvas The picture.
     */
    private void paint(Subject shown, Canvas canvas)
    {
        final Pause pause = terrain.getPause();
        final WayPainter ways = new WayPainter(shown, canvas);
        ways.paintRiver();
        pause.take();
        ways.paintRoads();
        pause.take();
        new ForestPainter(shown, forest, canvas).paint(pause);
        ways.paintStreets();
        final TownSketch hamlets = TownSketch.of(terrain, shown.panorama(), building -> !isGrowing(building), resort);
        new TownPainter(hamlets, canvas, shown.snowy()).paint(hamlets.items());
    }
}
