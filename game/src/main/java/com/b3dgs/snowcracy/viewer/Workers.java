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

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncLoading;
import com.b3dgs.lionengine.AsyncWork;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.WorkerTask;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.snowcracy.numeric.Maths;

/**
 * Starts the works of the map on the loading workers, and logs their failures.
 */
public final class Workers
{
    /** The tiles kept more than those of the display by the workers of the platform. */
    private static final int SPARE = 24;
    /** The most tiles kept more than those of the display. */
    private static final int MOST = 144;
    /** The fewest ones, on a device with little memory. */
    private static final int FEWEST = 8;
    /** The share of the memory they take, as a divisor. */
    private static final long SHARE = 4;
    /** The bytes that give the picture of a pixel under any snow. */
    private static final long PIXEL = 16;
    /** The share of the workers for what nobody waits for, as a divisor. */
    private static final int QUIET = 3;
    /** What the launcher gives the game. */
    private final GameContext context;
    /** The workers. */
    private final WorkerPool pool;
    /** The tiles they keep more than those of the display. */
    private final int kept;
    /** The works submitted and not done yet. */
    private final AtomicInteger busy = new AtomicInteger();

    /**
     * Create the access to the workers.
     * 
     * @param context What the launcher gives the game.
     */
    public Workers(GameContext context)
    {
        this(context, context.getPlatform().getWorkerPool(), SPARE);
    }

    /**
     * Create the access to some workers.
     * 
     * @param context What the launcher gives the game.
     * @param pool The workers.
     * @param kept The tiles they keep more than those of the display, from {@link #getSpare(long)}.
     */
    public Workers(GameContext context, WorkerPool pool, int kept)
    {
        super();
        this.context = context;
        this.pool = new Counted(pool, busy);
        this.kept = kept;
    }

    /**
     * Get the tiles kept more than those of the display, with what gives their pictures under any snow.
     * 
     * @param memory The most memory the game may use, in bytes.
     * @return The count.
     */
    public static int getSpare(long memory)
    {
        final double tiles = (double) memory / (SHARE * PIXEL * TileArea.SIDE * TileArea.SIDE);
        return (int) Maths.clamp(tiles, FEWEST, MOST);
    }

    /**
     * Get the tiles kept more than those of the display.
     * 
     * @return The count.
     */
    int getSpare()
    {
        return kept;
    }

    /**
     * Get how many works can be done at the same time.
     * 
     * @return The count, 1 at least.
     */
    int getCount()
    {
        return Math.max(1, pool.getWorkerCount());
    }

    /**
     * Tell whether only one work can be done at a time, in turn with the game itself in a web page: then nothing is
     * painted before it is needed.
     * 
     * @return <code>true</code> if the works wait for each other.
     */
    boolean isSingle()
    {
        return getCount() == 1;
    }

    /**
     * Get how many works can start now.
     * 
     * @return The count, 0 or less if there are more works than workers.
     */
    int getFree()
    {
        return getCount() - busy.get();
    }

    /**
     * Get how many works can start now for what nobody waits for: few at the same time, to leave the processor to the
     * rest.
     * 
     * @return The count, 0 or less while enough works are under way.
     */
    int getQuiet()
    {
        return Math.max(1, (getCount() + 1) / QUIET) - busy.get();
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
        return AsyncLoading.submit(pool, context.getWiring().getInbox(), () -> execute(work), result ->
        {
            completion.accept(result);
            return result;
        });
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

    /**
     * Workers that count what they have to do.
     * 
     * @param pool The workers.
     * @param busy The works submitted and not done yet.
     */
    private record Counted(WorkerPool pool, AtomicInteger busy) implements WorkerPool
    {
        @Override
        public void submit(WorkerTask task)
        {
            busy.incrementAndGet();
            pool.submit(() ->
            {
                try
                {
                    task.execute();
                }
                finally
                {
                    busy.decrementAndGet();
                }
            });
        }

        @Override
        public int getWorkerCount()
        {
            return pool.getWorkerCount();
        }
    }
}
