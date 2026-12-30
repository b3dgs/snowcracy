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
package com.b3dgs.snowcracy.viewer;

import java.util.List;
import java.util.Objects;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.numeric.Pause;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.overlay.Plate;
import com.b3dgs.snowcracy.overlay.Sketch;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * What is drawn over the mountain: the runs, the lifts and the names, again for each closeness and after each change of
 * the resort, and the title and the legend of the whole map. The last drawing stays until the next one is
 * ready.
 */
final class ResortLayer
{
    /** How long a drawing takes to replace the one of another closeness, in seconds. */
    private static final double FADE = 0.15;
    /** The tiles kept more than those of the display. */
    private static final int SPARE = 24;
    /** How fast the title and the legend leave when the map comes closer, for a closeness that doubles. */
    private static final double LEAVE = 4;
    /** The textures of the renderer. */
    private final TextureStore textures;
    /** The workers. */
    private final Workers workers;
    /** Draws the runs, the lifts and the names. */
    private MapOverlay overlay;
    /** The tiles on the display and around it. */
    private final TileArea area = new TileArea();
    /** The title. */
    private final PlateView title;
    /** The legend. */
    private final PlateView legend;
    /** The view, <code>null</code> before the first one. */
    private MapView view;
    /** The resort of today. */
    private Resort resort;
    /** Whether the resort is to be drawn another way. */
    private boolean other;
    /** The drawing shown. */
    private Drawing drawing;
    /** The one it replaces, <code>null</code> if there is none. */
    private Drawing previous;
    /** How long the drawing is there, in seconds. */
    private double age;
    /** The work under way, <code>null</code> before the first one. */
    private AsyncHandle<?> work;

    /**
     * Create the layer.
     * 
     * @param textures The textures of the renderer.
     * @param workers The workers.
     */
    ResortLayer(TextureStore textures, Workers workers)
    {
        super();
        this.textures = textures;
        this.workers = workers;
        title = new PlateView(textures);
        legend = new PlateView(textures);
    }

    /**
     * Prepare the drawing of the whole map, on a loading worker.
     * 
     * @param opened The view.
     * @param shown The resort.
     * @param frame The place of the whole map.
     * @param overlay Draws the runs, the lifts and the names.
     * @return The drawing.
     */
    static Drawn prepare(MapView opened, Resort shown, PictureFrame frame, MapOverlay overlay)
    {
        return draw(opened, shown, overlay, 0, new TileArea(frame), frame);
    }

    /**
     * Take a view.
     * 
     * @param opened The view.
     * @param drawn Its first drawing.
     */
    void open(MapView opened, Drawn drawn)
    {
        close();
        view = opened;
        resort = drawn.drawing.getResort();
        overlay = drawn.overlay;
        other = false;
        show(drawn);
        age = FADE;
    }

    /**
     * Forget the view.
     */
    void close()
    {
        if (work != null)
        {
            work.cancel();
            work = null;
        }
        closePrevious();
        if (drawing != null)
        {
            drawing.close(textures);
            drawing = null;
        }
        title.close();
        legend.close();
    }

    /**
     * Draw the resort another way.
     * 
     * @param pen Draws the runs, the lifts and the names.
     */
    void setOverlay(MapOverlay pen)
    {
        overlay = pen;
        other = true;
    }

    /**
     * Take the resort of today.
     * 
     * @param today The resort.
     */
    void setResort(Resort today)
    {
        resort = today;
    }

    /**
     * Prepare what the camera shows.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     * @param camera The camera.
     */
    void update(double stepSeconds, MapCamera camera)
    {
        age += stepSeconds;
        if (previous != null && age >= FADE)
        {
            closePrevious();
        }
        if (!isBusy() && !(camera.isMoving() && workers.isSingle()))
        {
            area.set(camera, camera.getLevel(), true);
            if (other || !Objects.equals(drawing.getResort(), resort) || drawing.getLevel() != camera.getLevel())
            {
                replace(camera);
            }
            else
            {
                complete();
            }
        }
    }

    /**
     * Tell whether something is being drawn.
     * 
     * @return <code>true</code> until it is ready.
     */
    boolean isBusy()
    {
        return work != null && work.getState() == AsyncState.PENDING;
    }

    /**
     * Get the closeness of the drawing shown.
     * 
     * @return The level.
     */
    int getLevel()
    {
        return drawing.getLevel();
    }

    /**
     * Draw the runs, the lifts and the names.
     * 
     * @param pen Draws the pictures.
     * @param camera The camera.
     */
    void draw(TilePen pen, MapCamera camera)
    {
        final double alpha = Math.min(1, age / FADE);
        if (previous == null)
        {
            drawing.draw(pen, camera, 1);
        }
        else
        {
            previous.draw(pen, camera, 1 - alpha);
            drawing.draw(pen, camera, alpha);
        }
    }

    /**
     * Draw the title while the whole map is shown.
     * 
     * @param pen Draws the pictures.
     * @param camera The camera.
     */
    void drawTitle(TilePen pen, MapCamera camera)
    {
        final PictureFrame frame = camera.getFrame();
        title.draw(pen, frame.x(), frame.y(), getPlateAlpha(camera));
    }

    /**
     * Draw the legend, which leaves when the map comes closer.
     * 
     * @param pen Draws the pictures.
     * @param camera Where the map is.
     */
    void drawLegend(TilePen pen, MapCamera camera)
    {
        final PictureFrame frame = camera.getFrame();
        legend.draw(pen, frame.x(), frame.y(), getPlateAlpha(camera));
    }

    /**
     * Get the opacity of the title and of the legend.
     * 
     * @param camera Where the map is.
     * @return The opacity, 0 or less once the map is close.
     */
    private static double getPlateAlpha(MapCamera camera)
    {
        return 1 - LEAVE * (camera.getCloseness() - 1);
    }

    /**
     * Draw the resort again, for the closeness of the camera.
     * 
     * @param camera The camera.
     */
    private void replace(MapCamera camera)
    {
        final MapView shown = view;
        final Resort today = resort;
        final int level = camera.getLevel();
        final TileArea place = new TileArea(area);
        final PictureFrame plates = drawing.getResort() == today && !other ? null : camera.getFrame();
        final MapOverlay pen = overlay;
        other = false;
        work = workers.submit(() -> draw(shown, today, pen, level, place, plates), this::show);
    }

    /**
     * Draw the tiles that miss since the map moved.
     */
    private void complete()
    {
        final List<Drawing.Tile> missing = drawing.getMissing(area);
        if (!missing.isEmpty())
        {
            final Drawing shown = drawing;
            final Pause pause = view.getPause();
            work = workers.submit(() ->
            {
                shown.paint(missing, pause);
                return missing;
            }, painted -> shown.add(painted, textures));
            shown.trim(area, area.getCount() + SPARE, textures);
        }
    }

    /**
     * Draw a resort, on a loading worker.
     * 
     * @param view The view.
     * @param resort The resort.
     * @param overlay Draws the runs, the lifts and the names.
     * @param level The closeness.
     * @param area The tiles to paint.
     * @param plates The place of the whole map to draw the title and the legend, <code>null</code> without them.
     * @return The drawing.
     */
    private static Drawn draw(MapView view,
                              Resort resort,
                              MapOverlay overlay,
                              int level,
                              TileArea area,
                              PictureFrame plates)
    {
        final double closeness = MapCamera.getCloseness(level);
        final Sketch sketch = view.drawResort(resort, overlay, area.getScale(), closeness);
        final Drawing drawing = new Drawing(resort, level, sketch);
        final List<Drawing.Tile> tiles = drawing.getMissing(area);
        drawing.paint(tiles, view.getPause());
        return new Drawn(overlay,
                         drawing,
                         tiles,
                         plates == null ? null : view.drawTitle(resort, overlay, plates.scale()),
                         plates == null ? null : view.drawLegend(resort, overlay, plates.scale()));
    }

    /**
     * Show a drawing that is ready.
     * 
     * @param drawn The drawing.
     */
    private void show(Drawn drawn)
    {
        closePrevious();
        drawn.drawing.add(drawn.tiles, textures);
        if (drawing != null)
        {
            if (drawing.getLevel() == drawn.drawing.getLevel())
            {
                drawing.close(textures);
            }
            else
            {
                previous = drawing;
                age = 0;
            }
        }
        drawing = drawn.drawing;
        if (drawn.title != null)
        {
            title.show(drawn.title);
            legend.show(drawn.legend);
        }
    }

    /**
     * Forget the drawing that was replaced.
     */
    private void closePrevious()
    {
        if (previous != null)
        {
            previous.close(textures);
            previous = null;
        }
    }

    /**
     * A resort just drawn.
     * 
     * @param overlay Drew the runs, the lifts and the names.
     * @param drawing The drawing.
     * @param tiles Its tiles.
     * @param title The title, <code>null</code> if it did not change.
     * @param legend The legend, <code>null</code> if it did not change.
     */
    record Drawn(MapOverlay overlay, Drawing drawing, List<Drawing.Tile> tiles, Plate title, Plate legend)
    {
        // Values only.
    }
}
