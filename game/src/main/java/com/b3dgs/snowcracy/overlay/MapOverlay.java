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
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.panorama.Panorama;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.terrain.Exposure;

/**
 * Draws the runs, the lifts, the snow cannons, the names, the symbols and the legend over the picture of the map.
 */
public final class MapOverlay // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The place of the gauge of a lift, kept free on its line, from 0 at its bottom to 1 at its top. */
    public static final double GAUGE = 0.86;
    /** The smallest unit, so that the names can be read on a small picture. */
    private static final double MIN_UNIT = 0.8;
    /** The width kept free of names for the buttons of the tools, in units of the marks. */
    private static final double TOOLS_WIDTH = 200;
    /** The height kept free of names for the buttons of the tools, in units of the marks. */
    private static final double TOOLS_HEIGHT = 357;

    /** How fast the marks grow when the map is seen closer: as a power of the closeness, 1 as fast as the ground. */
    private static final double GROWTH = 0.4;
    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final Words words;
    /** Whether the resort is drawn pale: it is not the one of the player. */
    private final boolean faded;

    /**
     * Create the overlay.
     * 
     * @param fonts The fonts.
     * @param strings The texts of the game.
     */
    public MapOverlay(Fonts fonts, StringTable strings)
    {
        this(fonts, new Words(strings), false);
    }

    /**
     * Create the overlay.
     * 
     * @param fonts The fonts.
     * @param words The texts.
     * @param faded Whether the resort is drawn pale.
     */
    private MapOverlay(Fonts fonts, Words words, boolean faded)
    {
        super();
        this.fonts = fonts;
        this.words = words;
        this.faded = faded;
    }

    /**
     * Get what draws a resort that is not the one of the player: the same drawing, pale.
     * 
     * @return The overlay.
     */
    public MapOverlay fade()
    {
        return new MapOverlay(fonts, words, true);
    }

    /**
     * Draw the runs, the lifts, the snow cannons, the names and the symbols. What is drawn first takes the
     * best places: the longest runs and lifts have their name first.
     * 
     * @param view The view at the size to draw, any part of it.
     * @param closeness How much closer than the whole map it is seen, 1 for the whole map: the marks grow much less
     *            than the ground, which leaves room for more of them.
     * @param resort The resort.
     * @return What is drawn, of the size of the whole view.
     */
    public Sketch draw(Panorama view, double closeness, Resort resort)
    {
        final Sheet sheet = createSheet(view, closeness, resort);
        sheet.pen().setFaded(faded);
        if (closeness <= 1)
        {
            keepRoom(sheet);
        }
        final RunLayer runs = new RunLayer(sheet);
        final LiftLayer lifts = new LiftLayer(sheet);
        final NordicLayer trails = new NordicLayer(sheet);
        final BlastLayer blasts = new BlastLayer(sheet);
        final TownLayer town = new TownLayer(sheet);
        trails.drawLines();
        runs.drawLines();
        blasts.drawLines();
        lifts.drawLines();
        runs.drawArrows();
        lifts.drawStations();
        runs.keepBadges();
        runs.drawSigns();
        trails.drawSigns();
        blasts.drawSigns();
        new CannonLayer(sheet).draw();
        town.drawTown();
        town.drawServices();
        // The summits are those of the whole landscape.
        sheet.pen().setFaded(false);
        new PeakLayer(sheet).draw();
        sheet.pen().setFaded(faded);
        lifts.drawNames();
        runs.drawNames();
        trails.drawNames();
        return sheet.pen();
    }

    /**
     * Write the title, for the whole map.
     * 
     * @param view The view at the size to draw, any part of it.
     * @param resort The resort.
     * @param pause The pauses of the painting.
     * @return The title.
     */
    public Plate drawTitle(Panorama view, Resort resort, Pause pause)
    {
        final Sheet sheet = createSheet(view, 1, resort);
        final Title title = new Title(sheet);
        title.draw();
        return new Plate(sheet.pen(), title.getBox(), pause);
    }

    /**
     * Draw the legend, for the whole map.
     * 
     * @param view The view at the size to draw, any part of it.
     * @param resort The resort.
     * @param exposure The exposure of the ground that faces the viewer.
     * @param pause The pauses of the painting.
     * @return The legend.
     */
    public Plate drawLegend(Panorama view, Resort resort, Exposure exposure, Pause pause)
    {
        final Sheet sheet = createSheet(view, 1, resort);
        final Legend legend = new Legend(sheet);
        legend.draw(exposure);
        return new Plate(sheet.pen(), legend.getBox(), pause);
    }

    /**
     * Get the size of the marks.
     * 
     * @param view The view at the size to draw, any part of it.
     * @param closeness How much closer than the whole map it is seen, 1 for the whole map.
     * @return The pixels for one of the picture they are drawn for.
     */
    public static double getUnit(Panorama view, double closeness)
    {
        final double first = Math.max(MIN_UNIT, view.getWhole().getSize()) * view.getZoom() / closeness;
        return first * getGrowth(closeness);
    }

    /**
     * Get the size of the marks against the one on the whole map.
     * 
     * @param closeness How much closer than the whole map it is seen, 1 for the whole map.
     * @return The size.
     */
    public static double getGrowth(double closeness)
    {
        return Maths.pow(closeness, GROWTH);
    }

    /**
     * Create an empty sheet.
     * 
     * @param view The view.
     * @param closeness How much closer than the whole map it is seen.
     * @param resort The resort.
     * @return The sheet.
     */
    private Sheet createSheet(Panorama view, double closeness, Resort resort)
    {
        final int width = (int) Math.round(view.getFullWidth());
        final int height = (int) Math.round(view.getFullHeight());
        return new Sheet(new Sketch(width, height),
                         fonts,
                         words,
                         new Room(width, height),
                         getUnit(view, closeness),
                         closeness,
                         view,
                         resort);
    }

    /**
     * Keep the names away from what stays over the whole map.
     * 
     * @param sheet The sheet.
     */
    private static void keepRoom(Sheet sheet)
    {
        final Room room = sheet.room();
        final double unit = sheet.unit();
        final Legend legend = new Legend(sheet);
        final Title title = new Title(sheet);
        room.take(legend.getBox());
        room.take(legend.getDay());
        room.take(title.getBox());
        room.take(title.getPanel());
        // The buttons of the tools are over the top right corner.
        room.take(new Box(sheet.pen().getWidth() - TOOLS_WIDTH * unit, 0, TOOLS_WIDTH * unit, TOOLS_HEIGHT * unit));
    }
}
