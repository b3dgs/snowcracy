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

import java.util.Collection;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveCodec;
import com.b3dgs.snowcracy.difficulty.Difficulty;
import com.b3dgs.snowcracy.map.PisteMap;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.terrain.Area;
import com.b3dgs.snowcracy.terrain.MapSettings;

/**
 * The content of a saved game: the settings of the area, which is made again from them, and what happened on it.
 */
final class SavedGame
{
    /** No saved game. */
    static final SavedGame NONE = new SavedGame(new byte[0], AreaRequest.FIRST);
    /** The name of what the player placed. */
    static final String RESORT = "resort";
    /** The name of the days. */
    static final String SEASON = "season";
    /** The newest version this game reads: a new one is needed only when an older game would read the file wrong. */
    static final int VERSION = 4;
    /** The version that added the resorts the player bought. */
    private static final int PARTNERS_VERSION = 3;
    /** The version of the other games. */
    private static final int USUAL_VERSION = 2;
    /** The kind of the file. */
    private static final String KIND = "game.save";
    /** The name of the kind of the file. */
    private static final String FORMAT_KEY = "format";
    /** The name of the version. */
    private static final String VERSION_KEY = "version";
    /** The name of the resorts the player bought. */
    static final String PARTNERS = "partners";
    /** The name of the settings of the area. */
    private static final String SETTINGS_KEY = "settings";
    /** The name of the difficulty. */
    private static final String DIFFICULTY_KEY = "difficulty";

    /**
     * Take the state of a game.
     * 
     * @param map The area.
     * @param start What was on it at the start.
     * @param season Its days.
     * @param partners The resorts the player bought.
     * @return The saved game.
     */
    static SavedGame of(PisteMap map, Start start, Season season, Collection<Partner> partners)
    {
        final MapSettings settings = map.getTerrain().getSettings();
        final StateWriter file = new StateWriter();
        file.put(FORMAT_KEY, KIND);
        file.put(VERSION_KEY, getVersion(settings, partners));
        file.putPart(SETTINGS_KEY, settings::write);
        start.write(file);
        file.putPart(DIFFICULTY_KEY, season.getRules().difficulty()::write);
        file.putPart(RESORT, map.getEditor()::write);
        file.putPart(SEASON, season::write);
        if (!partners.isEmpty())
        {
            file.putList(PARTNERS, partners, Partner::write);
        }
        return new SavedGame(file.end(), new AreaRequest(settings, start, season.getRules().difficulty(), null));
    }

    /**
     * Get the oldest version that reads a game: an older one must refuse what it would lose.
     * 
     * @param settings What the area is made from.
     * @param partners The resorts the player bought.
     * @return The version.
     */
    private static int getVersion(MapSettings settings, Collection<Partner> partners)
    {
        if (settings.area() != Area.RANDOM)
        {
            return VERSION;
        }
        return partners.isEmpty() ? USUAL_VERSION : PARTNERS_VERSION;
    }

    /** The content of the file. */
    private final byte[] data;
    /** The area to prepare to go on. */
    private final AreaRequest request;

    /**
     * Create a saved game.
     * 
     * @param data The content of the file.
     * @param request The area to prepare to go on.
     */
    private SavedGame(byte[] data, AreaRequest request)
    {
        super();
        this.data = data;
        this.request = request;
    }

    /**
     * Get the content of the file.
     * 
     * @return The content, not a copy.
     */
    byte[] getData()
    {
        return data;
    }

    /**
     * Get the area to prepare to go on.
     * 
     * @return The area to prepare.
     */
    AreaRequest getRequest()
    {
        return request;
    }

    /**
     * Reads and writes the file.
     */
    static final class Codec implements SaveCodec<SavedGame>
    {
        /**
         * Create the codec.
         */
        Codec()
        {
            super();
        }

        @Override
        public byte[] encode(SavedGame value)
        {
            return value.data;
        }

        @Override
        public SavedGame decode(ResourceKey key, byte[] data)
        {
            final StateReader file = new StateReader(new JsonReader().read(data, key.path()).asObject());
            final int version = file.getInt(VERSION_KEY, 0);
            if (!KIND.equals(file.getText(FORMAT_KEY, "")) || version < 1 || version > VERSION)
            {
                throw new IllegalArgumentException("Not a saved game of this version: " + version);
            }
            return new SavedGame(data,
                                 new AreaRequest(MapSettings.read(file.getPart(SETTINGS_KEY)),
                                                 Start.read(file),
                                                 Difficulty.read(file.getPart(DIFFICULTY_KEY)),
                                                 file));
        }
    }
}
