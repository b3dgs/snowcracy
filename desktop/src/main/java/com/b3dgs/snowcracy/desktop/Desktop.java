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
package com.b3dgs.snowcracy.desktop;

import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.composition.GameFactory;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.composition.WindowIcons;
import com.b3dgs.lionengine.launcher.desktop.DesktopLauncher;
import com.b3dgs.lionengine.platform.ThreadWorkerPool;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.snowcracy.Game;

/**
 * Borderless desktop launcher: the {@link DesktopLauncher} of the engine draws the window with OpenGL, or with AWT
 * where OpenGL cannot start, the reason logged. Close with the button of the game or with the
 * system window shortcut.
 */
public final class Desktop
{
    /** The icon of the window, in the resources of the game. */
    private static final ResourceKey ICON = new ResourceKey("images/icon.png");

    /**
     * Main function.
     * 
     * @param args The arguments: {@link DesktopLauncher#AWT_ARGUMENT} takes AWT, the others are ignored.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        final WorkerPool painters = new ThreadWorkerPool(Game.getPainters(Runtime.getRuntime().availableProcessors()));
        launch(context -> Game.create(context, painters, true), args);
    }

    /**
     * Launch the game in its window until it ends.
     * 
     * @param factory The factory of its first scene.
     * @param arguments The arguments of {@link #main(String[])}.
     */
    static void launch(GameFactory factory, String... arguments)
    {
        DesktopLauncher.launch(createOptions(), factory, arguments);
    }

    /**
     * Create the options of the launch: those of the game, with the icon of its window.
     * 
     * @return The options.
     */
    static LaunchOptions createOptions()
    {
        final LaunchOptions options = Game.createOptions();
        return options.withIcon(WindowIcons.load(options.shaders(), ICON));
    }

    /**
     * Private constructor.
     */
    private Desktop()
    {
        throw new UnsupportedOperationException();
    }
}
