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
package com.b3dgs.snowcracy.overlay;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Draws the runs, the lifts, the names, the symbols and the legend over the picture of the map.
 */
public final class MapOverlay // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The smallest unit, so that the names can be read on a small picture. */
    private static final double MIN_UNIT = 0.8;
    /** The width kept free of names for the buttons of the tools, in units of the marks. */
    private static final double TOOLS_WIDTH = 200;
    /** The height kept free of names for the buttons of the tools, in units of the marks. */
    private static final double TOOLS_HEIGHT = 300;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final Words words;

    /**
     * Create the overlay.
     * 
     * @param fonts The fonts.
     * @param strings The texts of the game.
     */
    public MapOverlay(Fonts fonts, StringTable strings)
    {
        super();
        this.fonts = fonts;
        words = new Words(strings);
    }

    /**
     * Draw the map. What is drawn first takes the best places: the longest runs and lifts have their name first.
     * 
     * @param panorama The view, of the size of the picture.
     * @param resort The resort.
     * @param exposure The exposure of the ground that faces the viewer.
     * @param pixels The pixels to draw on, row by row, opaque.
     */
    public void draw(Panorama panorama, Resort resort, Exposure exposure, int[] pixels)
    {
        final int width = panorama.getWidth();
        final int height = panorama.getHeight();
        final Room room = new Room(width, height);
        final double unit = Math.max(MIN_UNIT, panorama.getSize());
        final Sheet sheet = new Sheet(new Pen(width, height, pixels), fonts, words, room, unit, panorama, resort);
        final Legend legend = new Legend(sheet);
        final Title title = new Title(sheet);
        room.take(legend.getBox());
        room.take(legend.getDay());
        room.take(title.getBox());
        room.take(title.getPanel());
        // The buttons of the tools are over the top right corner.
        room.take(new Box(width - TOOLS_WIDTH * unit, 0, TOOLS_WIDTH * unit, TOOLS_HEIGHT * unit));
        final RunLayer runs = new RunLayer(sheet);
        final LiftLayer lifts = new LiftLayer(sheet);
        final TownLayer town = new TownLayer(sheet);
        runs.drawLines();
        lifts.drawLines();
        runs.drawArrows();
        lifts.drawStations();
        town.drawTown();
        town.drawServices();
        new PeakLayer(sheet).draw();
        lifts.drawNames();
        runs.drawNames();
        legend.draw(exposure);
        title.draw();
    }
}
