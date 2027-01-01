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
package com.b3dgs.snowcracy;

import java.util.Locale;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.platform.DisplayRequest;
import com.b3dgs.lionengine.platform.ScreenMode;
import com.b3dgs.lionengine.resources.ClassPathProvider;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.scene.MapScene;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * What the launchers start: the options of the game and its first scene. The launcher of the engine owns the window,
 * the renderer, the devices, the sound output and the saves, and gives them to the game in its {@link GameContext}.
 */
public final class Game
{
    /** Update rate: the fixed steps of the game state per second, the one place that sets it. */
    public static final int RATE = 60;
    /**
     * Folder of the game resources in the class path: the folder of this package, the root the editor registers. Cut
     * from the class name, since {@code Class.getPackageName()} is missing before Android API 31.
     */
    public static final String RESOURCES = Game.class.getName()
                                                     .substring(0, Game.class.getName().lastIndexOf('.'))
                                                     .replace('.', '/');
    /** Width of the frame until {@link MapScene} gives it the size of the display, in pixels. */
    private static final int WIDTH = 320;
    /** Height of the frame until {@link MapScene} gives it the size of the display, in pixels. */
    private static final int HEIGHT = 180;
    /** The name of the saves, for the system. */
    private static final String STORAGE = "snowcracy";
    /** The largest size of a saved game, in bytes. */
    private static final int MOST_SAVED = 4 * 1024 * 1024;
    /** The fewest workers that paint the map: one paints ahead while another one paints what is asked. */
    private static final int FEWEST_PAINTERS = 2;
    /** The most workers that paint the map: more would be seen as a peak of the processor. */
    private static final int MOST_PAINTERS = 6;

    /**
     * Create the resources of the game, read from the class path under {@link #RESOURCES} on every platform
     * but a web page.
     * 
     * @return The resources.
     */
    public static Resources createResources()
    {
        return new Resources(new ClassPathProvider(Game.class.getClassLoader(), RESOURCES));
    }

    /**
     * Create the options of the launch over the resources of the class path.
     * 
     * @return The options, the same on every platform.
     * @see #createOptions(Resources)
     */
    public static LaunchOptions createOptions()
    {
        return createOptions(createResources());
    }

    /**
     * Create the options of the launch: the title in the language of the system, a window covering the display without
     * changing its video mode, the update rate {@link #RATE}, the engine defaults otherwise, and the resources of the
     * game, which it reads from there.
     * 
     * @param resources The resources of the game, {@link #createResources()} but in a web page (no class path).
     * @return The options, the same on every platform.
     */
    public static LaunchOptions createOptions(Resources resources)
    {
        final StringTable strings = Strings.load(resources, Locale.getDefault().getLanguage());
        return LaunchOptions.of(strings.get(Strings.TITLE), WIDTH, HEIGHT)
                            .withDisplay(DisplayRequest.of(ScreenMode.FULL_WINDOW))
                            .withUpdateRate(RATE)
                            .withStorage(STORAGE, MOST_SAVED)
                            .withShaders(resources);
    }

    /**
     * Create the first scene: the {@link com.b3dgs.lionengine.composition.GameFactory} of the launchers.
     * 
     * @param context What the launcher gives the game.
     * @return The first scene.
     */
    public static Scene create(GameContext context)
    {
        return new MapScene(context);
    }

    /**
     * Create the first scene, with the map painted by workers of its own: the few of a platform are made to load files.
     * 
     * @param context What the launcher gives the game.
     * @param painters The workers, as many as {@link #getPainters(int)} tells.
     * @param exit Whether a button ends the game: not where an application never ends by itself.
     * @return The first scene.
     */
    public static Scene create(GameContext context, WorkerPool painters, boolean exit)
    {
        // A web page does not tell its memory, and has no workers of its own.
        final int spare = Workers.getSpare(Runtime.getRuntime().maxMemory());
        return new MapScene(context, new Workers(context, painters, spare), exit);
    }

    /**
     * Get how many workers paint the map: about half of the processors, the others stay free for the game and for what
     * else runs on the computer.
     * 
     * @param processors The processors for the map, all of them on a computer.
     * @return The number of workers.
     */
    public static int getPainters(int processors)
    {
        return Maths.clamp((processors + 2) / 2, FEWEST_PAINTERS, MOST_PAINTERS);
    }

    /**
     * Private constructor.
     */
    private Game()
    {
        throw new UnsupportedOperationException();
    }
}
