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
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Terrain;

/**
 * Paints the picture behind the map, as a painter would: snow in calm tones with clean shadows, strokes of the brush on
 * the cliffs, haze in the distance, then water, roads, forest and town.
 */
public final class MapPainter // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** What is painted. */
    private final Subject subject;

    /**
     * Create the painter.
     * 
     * @param terrain The ground.
     * @param panorama The view, of the size of the picture.
     * @param resort The resort.
     * @param snowLine The altitude under which the ground is bare, in meters, 0 for snow everywhere.
     */
    public MapPainter(Terrain terrain, Panorama panorama, Resort resort, double snowLine)
    {
        super();
        subject = new Subject(terrain, panorama, resort, snowLine);
    }

    /**
     * Paint the picture. The same subject always gives the same picture.
     * 
     * @return The pixels, row by row, opaque.
     */
    public int[] paint()
    {
        final Panorama panorama = subject.panorama();
        final Canvas canvas = new Canvas(panorama.getWidth(), panorama.getHeight());
        final Pause pause = subject.terrain().getPause();
        final Relief near = Relief.createNear(subject.terrain());
        final Relief far = Relief.createFar(subject.terrain());
        final FallLines lines = new FallLines(panorama, near, far, pause);
        final Streaks streaks = new Streaks(subject.terrain().getNoise(), lines);
        final Spot spot = new Spot(subject, near, far, new Brush(lines));
        new GroundPainter(subject, streaks).paint(spot, canvas.getPixels());
        final WayPainter ways = new WayPainter(subject, canvas);
        ways.paintRiver();
        pause.take();
        ways.paintRoads();
        pause.take();
        new ForestPainter(subject, near, streaks, canvas).paint();
        ways.paintStreets();
        new TownPainter(subject, canvas).paint();
        return canvas.getPixels();
    }
}
