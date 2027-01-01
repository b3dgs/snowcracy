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

import com.b3dgs.lionengine.JsonReader;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.composition.SavedDocument;
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.SaveCodec;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Folds;
import com.b3dgs.snowcracy.save.StateReader;
import com.b3dgs.snowcracy.save.StateWriter;

/**
 * Keeps the parts of the interface the player hides for the next time, apart from the resort.
 */
final class FoldMemory
{
    /** The file. */
    static final ResourceKey KEY = new ResourceKey("hud.json");

    /** The parts. */
    private final Folds folds;
    /** Saves the parts. */
    private final SavedDocument<Folds> document;

    /**
     * Read the parts.
     * 
     * @param context What the launcher gives the game.
     */
    FoldMemory(GameContext context)
    {
        super();
        document = new SavedDocument<>(context.getSaves(), KEY, new Codec(), new Folds(), context.getOptions().log());
        folds = document.get();
    }

    /**
     * Get the parts.
     * 
     * @return The parts.
     */
    Folds get()
    {
        return folds;
    }

    /**
     * Hide a part or show it again, and keep it.
     * 
     * @param command The command of its button.
     * @return <code>true</code> if it is the button of a part.
     */
    boolean execute(Command command)
    {
        final boolean part = folds.toggle(command);
        if (part)
        {
            document.set(folds);
            document.save();
        }
        return part;
    }

    /**
     * Reads and writes the parts.
     */
    private static final class Codec implements SaveCodec<Folds>
    {
        /**
         * Create the codec.
         */
        Codec()
        {
            super();
        }

        @Override
        public byte[] encode(Folds value)
        {
            final StateWriter file = new StateWriter();
            value.write(file);
            return file.end();
        }

        @Override
        public Folds decode(ResourceKey key, byte[] data)
        {
            final Folds read = new Folds();
            read.read(new StateReader(new JsonReader().read(data, key.path()).asObject()));
            return read;
        }
    }
}
