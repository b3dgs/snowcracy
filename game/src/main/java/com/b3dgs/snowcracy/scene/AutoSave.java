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

import java.util.Objects;

import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.SavedDocument;
import com.b3dgs.lionengine.platform.LifecycleListener;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.resources.ResourceException;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveStore;
import com.b3dgs.snowcracy.season.Season;

/**
 * Saves the game by itself: when an area opens, from time to time while something happens, when the application goes to
 * the background and when the game ends. There is one saved game, the one of the area shown.
 */
final class AutoSave implements LifecycleListener
{
    /** The time between two saves, in seconds. */
    static final double PERIOD = 30;
    /** The file of the game. */
    static final ResourceKey KEY = new ResourceKey("resort.json");
    /** The file of the last game that could not be read, that a person or a newer game may still read. */
    static final ResourceKey REFUSED_KEY = new ResourceKey("resort-refused.json");
    /** The text shown when nothing is saved. */
    static final String OFF_TEXT = "save.off";
    /** The text shown when the saved game could not be read. */
    static final String REFUSED_TEXT = "save.refused";

    /** Gives the area shown and its days. */
    private final MapLoader loader;
    /** Tells when the application goes to the background. */
    private final Platform platform;
    /** Where the games are saved. */
    private final SaveStore store;
    /** Told what fails. */
    private final Log log;
    /** The file. */
    private final SavedDocument<SavedGame> document;
    /** Keeps the parts of the interface that are hidden, apart from the game. */
    private final FoldMemory folds;
    /** Whether the saved game could not be read. */
    private boolean refused;
    /** Whether a save would lose the only copy of a game that could not be read. */
    private boolean risky;
    /** Whether the last save failed. */
    private boolean failed;
    /** The time since the last save, in seconds. */
    private double elapsed;
    /** The state of the days at the last save. */
    private int saved;
    /** The text shown, <code>null</code> when there is none. */
    private String warning;

    /**
     * Create the saves, and read the saved game.
     * 
     * @param context What the launcher gives the game.
     * @param loader Gives the area shown and its days.
     */
    AutoSave(GameContext context, MapLoader loader)
    {
        super();
        this.loader = loader;
        platform = context.getPlatform();
        store = context.getSaves();
        log = context.getOptions().log();
        document = new SavedDocument<>(store,
                                       KEY,
                                       new SavedGame.Codec(),
                                       SavedGame.NONE,
                                       log,
                                       REFUSED_KEY,
                                       SavedDocument.Keep.LATEST);
        folds = new FoldMemory(context);
        refused = document.getLoad() == SavedDocument.Load.REFUSED;
        risky = refused && !document.isRefusedKept() || document.getLoad() == SavedDocument.Load.UNREADABLE;
    }

    /**
     * Get what keeps the parts of the interface that are hidden.
     * 
     * @return The parts, in their own file.
     */
    FoldMemory getFolds()
    {
        return folds;
    }

    /**
     * Start to save when the application goes to the background.
     */
    void attach()
    {
        platform.addLifecycleListener(this);
    }

    /**
     * Save the game, which ends.
     */
    void close()
    {
        platform.removeLifecycleListener(this);
        save();
    }

    /**
     * Get the area to start with: the one of the saved game, or the first one.
     * 
     * @return The area to prepare.
     */
    AreaRequest getRequest()
    {
        return document.get().getRequest();
    }

    /**
     * Keep a copy of the saved game, which does not fit its area: the next save replaces it.
     */
    void refuse()
    {
        refused = true;
        try
        {
            store.write(REFUSED_KEY, document.get().getData());
        }
        catch (final ResourceException exception)
        {
            risky = true;
            log.log(LogLevel.WARNING, "The saved game that could not be read has no copy", exception);
        }
    }

    /**
     * Save from time to time while something happens.
     * 
     * @param seconds The time since the last call, in seconds.
     * @return <code>true</code> if there is another text to show.
     */
    boolean update(double seconds)
    {
        elapsed += seconds;
        if (elapsed >= PERIOD)
        {
            elapsed = 0;
            if (loader.getSeason().getRevision() != saved)
            {
                save();
            }
        }
        return !Objects.equals(warning, findWarning());
    }

    /**
     * Save the game shown.
     * 
     * @return <code>true</code> if the player finds it again the next time.
     */
    boolean save()
    {
        if (loader.getMap() != null && !risky)
        {
            document.set(SavedGame.of(loader.getMap(),
                                      loader.getStart(),
                                      loader.getSeason(),
                                      loader.getEstate().getBought()));
            failed = !document.save();
            saved = loader.getSeason().getRevision();
            elapsed = 0;
        }
        return !isOff();
    }

    /**
     * Get the text to show.
     * 
     * @return The key of the text, <code>null</code> when there is none.
     */
    String getWarning()
    {
        warning = findWarning();
        return warning;
    }

    @Override
    public void onForegroundChanged(boolean foreground)
    {
        if (!foreground)
        {
            save();
        }
    }

    /**
     * Check if the game is lost when it ends.
     * 
     * @return <code>true</code> if it is.
     */
    private boolean isOff()
    {
        return store.isOff() || risky || failed;
    }

    /**
     * Find the text to show.
     * 
     * @return The key of the text, <code>null</code> when there is none.
     */
    private String findWarning()
    {
        final String text;
        if (isOff())
        {
            text = OFF_TEXT;
        }
        else
        {
            text = refused && !isStarted() ? REFUSED_TEXT : null;
        }
        return text;
    }

    /**
     * Check if the time of the resort went on since the first day.
     * 
     * @return <code>true</code> if it did.
     */
    private boolean isStarted()
    {
        final Season season = loader.getSeason();
        return season.getRules().calendar().isStarted(season.getTime());
    }
}
