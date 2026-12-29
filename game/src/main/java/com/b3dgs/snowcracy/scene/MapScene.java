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

import java.util.Locale;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * The initial scene: the piste map of a random ski area, painted on a loading worker behind a notice. A press asks for
 * the map of another area, and the one shown stays until it is ready.
 */
public final class MapScene implements Scene // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The first area shown. */
    static final long FIRST_SEED = 38;
    /** Asks for another area. */
    static final Action NEXT_MAP = Action.digital(0, "next");
    /** The color of the frame around the map and before it, near the top of its sky. */
    static final int GROUND = 0xFF0F68A8;
    /** The step that starts the first loading: the notice is on the display before, where the only thread is busy. */
    private static final int START_STEP = 3;
    /** The smallest size of the letters of a notice, in pixels. */
    private static final int MIN_LETTER = 14;
    /** The height of the frame for a letter of a notice. */
    private static final int LETTERS = 40;

    /** What the launcher gives the game. */
    private final GameContext context;
    /** Paints the maps. */
    private final MapSource source;
    /** The texts. */
    private final StringTable strings;
    /** The fonts. */
    private final Fonts fonts;
    /** What the player asks. */
    private final InputState input = new InputState(new BindingsBuilder().bind(NEXT_MAP,
                                                                               Key.SPACE,
                                                                               Key.ENTER,
                                                                               PointerButton.LEFT,
                                                                               GamepadButton.A)
                                                                         .build());
    /** Draws the dots of the notices. */
    private Shapes shapes;
    /** Shown while a map is painted. */
    private Notice drawing;
    /** Shown when a map could not be painted. */
    private Notice failed;
    /** Tells when the display has another size. */
    private SurfaceWatch surface;
    /** The place of the map. */
    private PictureFrame frame;
    /** The map being painted, <code>null</code> before the first one. */
    private AsyncHandle<Integer> next;
    /** The texture of the map shown, <code>null</code> before the first one. */
    private Integer picture;
    /** The area of the last map asked. */
    private long seed = FIRST_SEED;
    /** Number of update steps since the start. */
    private long steps;
    /** Simulated time since the start, in seconds. */
    private double time;

    /**
     * Create the scene in its initial state.
     * 
     * @param context What the launcher gives the game.
     */
    public MapScene(GameContext context)
    {
        this(context, null);
    }

    /**
     * Create the scene in its initial state with other maps.
     * 
     * @param context What the launcher gives the game.
     * @param source Paints the maps, <code>null</code> for those of the game.
     */
    MapScene(GameContext context, MapSource source)
    {
        super();
        this.context = context;
        final Resources resources = context.getOptions().shaders();
        strings = Strings.load(resources, Locale.getDefault().getLanguage());
        fonts = Fonts.load(resources);
        if (source == null)
        {
            final MapOverlay overlay = new MapOverlay(fonts, strings);
            this.source = (area, width, height) -> new PisteMap(MapSettings.of(area)).paint(width, height, overlay);
        }
        else
        {
            this.source = source;
        }
    }

    /**
     * Enter the scene: the frame takes the size of the surface, one pixel of the frame per pixel of the display.
     */
    @Override
    public void enter()
    {
        surface = new SurfaceWatch(context.getPlatform());
        shapes = new Shapes(getTextures());
        open();
        context.addInput(input);
    }

    /**
     * Advance the state by one fixed step.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    @Override
    public void update(double stepSeconds)
    {
        steps++;
        time += stepSeconds;
        if (steps == START_STEP)
        {
            load();
        }
        else if (surface.update(stepSeconds))
        {
            close();
            open();
            load();
        }
        else if (input.wasPressed(NEXT_MAP) && next != null && next.getState() != AsyncState.PENDING)
        {
            seed++;
            load();
        }
    }

    /**
     * Draw the map, with a notice while another one is painted or when it could not be.
     * 
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param unscaledDeltaSeconds The real time since the previous frame, in seconds.
     */
    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        final CommandBuffer commands = context.getWiring().getCommands();
        shapes.color(GROUND)
              .fillRectangle(commands, 0F, 0F, (float) commands.getLogicalWidth(), (float) commands.getLogicalHeight());
        if (picture != null)
        {
            commands.add(picture.intValue(), 0, 0, frame.width(), frame.height())
                    .position(frame.x(), frame.y())
                    .scale(frame.scale(), frame.scale());
        }
        if (next == null || next.getState() == AsyncState.PENDING)
        {
            drawing.draw(commands, shapes, time);
        }
        else if (next.getState() == AsyncState.FAILED)
        {
            failed.draw(commands, shapes, -1);
        }
    }

    /**
     * Leave the scene: a map still being painted is forgotten.
     */
    @Override
    public void exit()
    {
        context.getWiring().removeInput(input);
        close();
        shapes.close();
    }

    /**
     * Get the number of update steps since the start.
     * 
     * @return The step count.
     */
    public long getSteps()
    {
        return steps;
    }

    /**
     * Get the simulated time since the start.
     * 
     * @return The time in seconds.
     */
    public double getTime()
    {
        return time;
    }

    /**
     * Tell whether a map is shown.
     * 
     * @return <code>true</code> if one is.
     */
    public boolean isMapShown()
    {
        return picture != null;
    }

    /**
     * Get what the player asks.
     * 
     * @return The input.
     */
    InputState getInput()
    {
        return input;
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
     * Give the frame the size of the surface and create what depends on it.
     */
    private void open()
    {
        final Platform platform = context.getPlatform();
        platform.setLogicalSize(new LogicalSize(platform.getSurfaceWidth(), platform.getSurfaceHeight()));
        frame = PictureFrame.of(platform.getLogicalWidth(), platform.getLogicalHeight());
        drawing = createNotice("map.drawing");
        failed = createNotice("map.failed");
    }

    /**
     * Release what depends on the size of the frame, and forget the map being painted.
     */
    private void close()
    {
        if (next != null)
        {
            next.cancel();
            next = null;
        }
        if (picture != null)
        {
            getTextures().release(picture.intValue());
            picture = null;
        }
        failed.close();
        drawing.close();
    }

    /**
     * Create a notice.
     * 
     * @param key The key of its text.
     * @return The notice.
     */
    private Notice createNotice(String key)
    {
        final int size = Math.max(MIN_LETTER, context.getPlatform().getLogicalHeight() / LETTERS);
        return new Notice(getTextures(), new Caption(fonts.bold(), strings.get(key), size, GROUND));
    }

    /**
     * Start to paint the map of the current area.
     */
    private void load()
    {
        final long area = seed;
        final PictureFrame place = frame;
        next = AsyncLoading.submit(context.getPlatform().getWorkerPool(),
                                   context.getWiring().getInbox(),
                                   () -> paint(area, place),
                                   this::show);
    }

    /**
     * Paint a map, on a loading worker.
     * 
     * @param area The seed of its area.
     * @param place Its place.
     * @return The pixels.
     */
    private int[] paint(long area, PictureFrame place)
    {
        try
        {
            return source.paint(area, place.width(), place.height());
        }
        // CHECKSTYLE IGNORE LINE: IllegalCatch
        catch (final RuntimeException exception)
        {
            context.getOptions().log().log(LogLevel.ERROR, "The map could not be painted", exception);
            throw exception;
        }
    }

    /**
     * Show a map instead of the one before.
     * 
     * @param pixels Its pixels.
     * @return Its texture.
     */
    private Integer show(int[] pixels)
    {
        final int texture = getTextures().create(frame.width(), frame.height(), pixels);
        if (picture != null)
        {
            getTextures().release(picture.intValue());
        }
        picture = Integer.valueOf(texture);
        return picture;
    }
}
