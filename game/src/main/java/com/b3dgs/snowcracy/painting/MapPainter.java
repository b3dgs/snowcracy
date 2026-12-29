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
    /** What is painted under the snow. */
    private final Subject subject;
    /** What is painted without snow. */
    private final Subject bare;

    /**
     * Create the painter.
     * 
     * @param terrain The ground.
     * @param panorama The view, of the size of the picture.
     * @param resort The resort.
     */
    public MapPainter(Terrain terrain, Panorama panorama, Resort resort)
    {
        super();
        subject = new Subject(terrain, panorama, resort, true);
        bare = new Subject(terrain, panorama, resort, false);
    }

    /**
     * Paint the picture. The same subject always gives the same picture.
     * 
     * @return The picture, for any snow.
     */
    public Painting paint()
    {
        final Panorama panorama = subject.panorama();
        final Terrain terrain = subject.terrain();
        final Canvas white = new Canvas(panorama.getWidth(), panorama.getHeight());
        final Canvas green = new Canvas(panorama.getWidth(), panorama.getHeight());
        final SnowCover cover = new SnowCover(white.getPixels().length, terrain.getSettings().exposure());
        final Relief near = Relief.createNear(terrain);
        final Relief far = Relief.createFar(terrain);
        final FallLines lines = new FallLines(panorama, near, far, terrain.getPause());
        final Streaks streaks = new Streaks(terrain.getNoise(), lines);
        final Spot spot = new Spot(subject, near, far, new Brush(lines));
        new GroundPainter(subject, streaks).paint(spot, white.getPixels(), green.getPixels(), cover);
        paint(subject, near, streaks, white);
        paint(bare, near, streaks, green);
        return new Painting(panorama.getWidth(), white.getPixels(), green.getPixels(), cover, terrain.getPause());
    }

    /**
     * Paint what is on the ground.
     * 
     * @param shown What is painted.
     * @param near The relief of the ski area.
     * @param streaks The broad streaks.
     * @param canvas The picture.
     */
    private static void paint(Subject shown, Relief near, Streaks streaks, Canvas canvas)
    {
        final Pause pause = shown.terrain().getPause();
        final WayPainter ways = new WayPainter(shown, canvas);
        ways.paintRiver();
        pause.take();
        ways.paintRoads();
        pause.take();
        new ForestPainter(shown, near, streaks, canvas).paint();
        ways.paintStreets();
        new TownPainter(shown, canvas).paint();
    }
}
