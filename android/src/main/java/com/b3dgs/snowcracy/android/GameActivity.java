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
package com.b3dgs.snowcracy.android;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.LaunchOptions;
import com.b3dgs.lionengine.platform.ThreadWorkerPool;
import com.b3dgs.lionengine.platform.android.AndroidLogSink;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.snowcracy.Game;

/**
 * Android launcher. The activity of the engine creates the GL view, the devices, the sound output and the saves,
 * follows the lifecycle and releases everything when it is destroyed.
 */
public final class GameActivity extends com.b3dgs.lionengine.launcher.android.GameActivity
{
    /**
     * The workers that paint the map, for the life of the process: half of the processors, as the others are the slow
     * ones or cool the device.
     */
    private static final WorkerPool PAINTERS =
                                             new ThreadWorkerPool(Game.getPainters(Runtime.getRuntime()
                                                                                          .availableProcessors()
                                                                                   / 2));

    /**
     * Create the activity.
     */
    public GameActivity()
    {
        super();
    }

    @Override
    protected LaunchOptions createOptions()
    {
        return Game.createOptions().withLog(new Log(new AndroidLogSink()));
    }

    @Override
    public Scene create(GameContext context)
    {
        return Game.create(context, PAINTERS, true);
    }
}
