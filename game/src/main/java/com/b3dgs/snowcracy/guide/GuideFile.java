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
package com.b3dgs.snowcracy.guide;

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.SavedDocument;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveCodec;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Keeps what the player already knows on the device, beside the resort: a new game does not teach it again.
 */
public final class GuideFile
{
    /** The file. */
    public static final ResourceKey KEY = new ResourceKey("guide.json");

    /** The file on the device. */
    private final SavedDocument<Guide> document;
    /** The guide. */
    private final Guide guide;

    /**
     * Read what the player knows.
     * 
     * @param context The saves and the log.
     */
    public GuideFile(GameContext context)
    {
        super();
        document = new SavedDocument<>(context.getSaves(), KEY, new Codec(), new Guide(), context.getOptions().log());
        guide = document.get();
    }

    /**
     * Get the guide.
     * 
     * @return The guide, as the player left it.
     */
    public Guide getGuide()
    {
        return guide;
    }

    /**
     * Tell whether nothing was ever kept.
     * 
     * @return <code>true</code> for a new player, or for one who played before there was a guide.
     */
    public boolean isNew()
    {
        return document.getLoad() == SavedDocument.Load.MISSING;
    }

    /**
     * Write what the player knows.
     */
    public void save()
    {
        document.set(guide);
        document.save();
    }

    /**
     * Writes and reads the file.
     */
    private static final class Codec implements SaveCodec<Guide>
    {
        /**
         * Create the codec.
         */
        Codec()
        {
            super();
        }

        @Override
        public byte[] encode(Guide value)
        {
            final StateWriter file = new StateWriter();
            value.write(file);
            return file.end();
        }

        @Override
        public Guide decode(ResourceKey key, byte[] data)
        {
            final Guide read = new Guide();
            read.read(new StateReader(new JsonReader().read(data, key.path()).asObject()));
            return read;
        }
    }
}
