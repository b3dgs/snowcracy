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

import java.util.function.Consumer;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncWork;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.composition.GameContext;

/**
 * Starts the works of the map on the loading workers, and logs their failures.
 */
public final class Workers
{
    /** What the launcher gives the game. */
    private final GameContext context;

    /**
     * Create the access to the workers.
     * 
     * @param context What the launcher gives the game.
     */
    public Workers(GameContext context)
    {
        super();
        this.context = context;
    }

    /**
     * Get how many works can be done at the same time.
     * 
     * @return The count, 1 at least.
     */
    int getCount()
    {
        return Math.max(1, getPool().getWorkerCount());
    }

    /**
     * Start a work.
     * 
     * @param <T> The type of its result.
     * @param work The work, done on a worker.
     * @param completion Takes the result in an update step, unless the work was cancelled.
     * @return The work under way.
     */
    public <T> AsyncHandle<T> submit(AsyncWork<T> work, Consumer<T> completion)
    {
        return AsyncLoading.submit(getPool(), context.getWiring().getInbox(), () -> execute(work), result ->
        {
            completion.accept(result);
            return result;
        });
    }

    /**
     * Get the workers.
     * 
     * @return The workers.
     */
    private WorkerPool getPool()
    {
        return context.getPlatform().getWorkerPool();
    }

    /**
     * Do a work and log its failure.
     * 
     * @param <T> The type of its result.
     * @param work The work.
     * @return The result.
     */
    private <T> T execute(AsyncWork<T> work)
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
}
