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

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.AsyncWork;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.map.MapView;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.resort.Resort;

/**
 * Prepares the maps on a loading worker: a whole area, its view at another size, or only the lifts, runs and names
 * over the painted mountain after a change. The map shown stays until the next one is ready.
 */
final class MapLoader
{
    /** What the launcher gives the game. */
    private final GameContext context;
    /** Gives the areas. */
    private final MapSource source;
    /** Draws the lifts, runs and names. */
    private final MapOverlay overlay;
    /** Told when an area or a view is ready. */
    private final Runnable listener;
    /** The area or the view being prepared, <code>null</code> before the first one. */
    private AsyncHandle<MapView> next;
    /** The lifts, runs and names being drawn, <code>null</code> when there are none. */
    private AsyncHandle<MapView> drawing;
    /** The resort to draw once the drawing under way is done, <code>null</code> if it is the last one. */
    private Resort waiting;
    /** The area shown, <code>null</code> before the first one. */
    private PisteMap map;
    /** Its view, <code>null</code> before the first one. */
    private MapView view;
    /** The texture of the map shown, <code>null</code> before the first one. */
    private Integer texture;

    /**
     * Create the loader.
     * 
     * @param context What the launcher gives the game.
     * @param source Gives the areas.
     * @param overlay Draws the lifts, runs and names.
     * @param listener Told when an area or a view is ready.
     */
    MapLoader(GameContext context, MapSource source, MapOverlay overlay, Runnable listener)
    {
        super();
        this.context = context;
        this.source = source;
        this.overlay = overlay;
        this.listener = listener;
    }

    /**
     * Prepare an area.
     * 
     * @param seed Its seed.
     * @param start What is on it.
     * @param place The place of the picture.
     */
    void load(long seed, Start start, PictureFrame place)
    {
        next = submit(() ->
        {
            final PisteMap area = source.create(seed, start);
            return prepare(area, area.getEditor().getResort(), place);
        }, this::show);
    }

    /**
     * Prepare the view of the same area at another size.
     * 
     * @param place The place of the picture.
     */
    void resize(PictureFrame place)
    {
        final PisteMap area = map;
        final Resort resort = area.getEditor().getResort();
        next = submit(() -> prepare(area, resort, place), this::show);
    }

    /**
     * Draw the lifts, runs and names again, after a change of the resort.
     */
    void redraw()
    {
        waiting = map.getEditor().getResort();
        if (drawing == null)
        {
            draw();
        }
    }

    /**
     * Forget what is being prepared, and the map shown but not its area.
     */
    void clear()
    {
        if (next != null)
        {
            next.cancel();
            next = null;
        }
        if (drawing != null)
        {
            drawing.cancel();
            drawing = null;
        }
        waiting = null;
        if (texture != null)
        {
            getTextures().release(texture.intValue());
            texture = null;
        }
    }

    /**
     * Forget a failure, to go on with the map shown.
     */
    void forgive()
    {
        next = AsyncLoading.ready(view);
    }

    /**
     * Tell whether an area or a view is being prepared.
     * 
     * @return <code>true</code> if one is, or if none was asked yet.
     */
    boolean isPending()
    {
        return next == null || next.getState() == AsyncState.PENDING;
    }

    /**
     * Tell whether the last area or view asked could not be prepared.
     * 
     * @return <code>true</code> if it could not.
     */
    boolean isFailed()
    {
        return next != null && next.getState() == AsyncState.FAILED;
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
     * Get the view of the area shown.
     * 
     * @return The view, <code>null</code> before the first one.
     */
    MapView getView()
    {
        return view;
    }

    /**
     * Get the texture of the map shown.
     * 
     * @return The texture, <code>null</code> if there is none.
     */
    Integer getTexture()
    {
        return texture;
    }

    /**
     * Get the textures of the renderer.
     * 
     * @return The textures.
     */
    private TextureStore getTextures()
    {
        return context.getRenderer().getTextureStore();
    }

    /**
     * Prepare the view of an area, on a loading worker.
     * 
     * @param area The area.
     * @param resort Its resort.
     * @param place The place of the picture.
     * @return What to show.
     */
    private Picture prepare(PisteMap area, Resort resort, PictureFrame place)
    {
        final MapView opened = source.open(area, place.width(), place.height());
        return new Picture(area, opened, opened.draw(resort, overlay));
    }

    /**
     * Draw the resort that waits.
     */
    private void draw()
    {
        final PisteMap area = map;
        final MapView shown = view;
        final Resort resort = waiting;
        waiting = null;
        drawing = submit(() -> new Picture(area, shown, shown.draw(resort, overlay)), this::replace);
    }

    /**
     * Show an area or a view that is ready.
     * 
     * @param picture What to show.
     */
    private void show(Picture picture)
    {
        map = picture.map;
        view = picture.view;
        setTexture(picture);
        listener.run();
    }

    /**
     * Show the lifts, runs and names that were drawn, unless another area or view came meanwhile.
     * 
     * @param picture What to show.
     */
    private void replace(Picture picture)
    {
        drawing = null;
        if (picture.view == view)
        {
            setTexture(picture);
        }
        if (waiting != null)
        {
            draw();
        }
    }

    /**
     * Take the pixels of a picture.
     * 
     * @param picture The picture.
     */
    private void setTexture(Picture picture)
    {
        final int created = getTextures().create(picture.view.getWidth(), picture.view.getHeight(), picture.pixels);
        if (texture != null)
        {
            getTextures().release(texture.intValue());
        }
        texture = Integer.valueOf(created);
    }

    /**
     * Start a work on a loading worker. Its failure is logged.
     * 
     * @param work The work.
     * @param completion What is done with its result, on the thread of the game.
     * @return Its handle.
     */
    private AsyncHandle<MapView> submit(AsyncWork<Picture> work, Completion completion)
    {
        return AsyncLoading.submit(context.getPlatform().getWorkerPool(),
                                   context.getWiring().getInbox(),
                                   () -> execute(work),
                                   picture ->
                                   {
                                       completion.accept(picture);
                                       return picture.view;
                                   });
    }

    /**
     * Do a work and log its failure.
     * 
     * @param work The work.
     * @return Its result.
     */
    private Picture execute(AsyncWork<Picture> work)
    {
        try
        {
            return work.execute();
        }
        // CHECKSTYLE IGNORE LINE: IllegalCatch
        catch (final RuntimeException exception)
        {
            context.getOptions().log().log(LogLevel.ERROR, "The map could not be painted", exception);
            throw exception;
        }
    }

    /**
     * What is done with a picture.
     */
    @FunctionalInterface
    private interface Completion
    {
        /**
         * Take the picture.
         * 
         * @param picture The picture.
         */
        void accept(Picture picture);
    }

    /**
     * A map ready to be shown.
     */
    private static final class Picture
    {
        /** The area. */
        private final PisteMap map;
        /** Its view. */
        private final MapView view;
        /** The pixels, row by row. */
        private final int[] pixels;

        /**
         * Create the picture.
         * 
         * @param map The area.
         * @param view Its view.
         * @param pixels The pixels, row by row.
         */
        private Picture(PisteMap map, MapView view, int[] pixels)
        {
            super();
            this.map = map;
            this.view = view;
            this.pixels = pixels;
        }
    }
}
