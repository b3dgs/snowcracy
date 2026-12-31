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
package com.b3dgs.snowcracy.audio;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Queue;

import com.b3dgs.lionengine.AsyncHandle;
import com.b3dgs.lionengine.AsyncState;
import com.b3dgs.lionengine.Log;
import com.b3dgs.lionengine.LogLevel;
import com.b3dgs.lionengine.WorkerPool;
import com.b3dgs.lionengine.audio.AudioDecoders;
import com.b3dgs.lionengine.audio.MixerGroup;
import com.b3dgs.lionengine.audio.ShortSound;
import com.b3dgs.lionengine.audio.ShortSoundCache;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.resources.ResourceKey;

/**
 * The short sounds, read one after the other while the game goes on, those of the buttons first. A sound that is not
 * read yet, or that cannot be, is not heard.
 */
final class SoundBank
{
    /** Reads the sounds. */
    private final ShortSoundCache cache;
    /** Reads them beside the game. */
    private final WorkerPool workers;
    /** What the launcher gives the game. */
    private final GameContext context;
    /** Told what fails. */
    private final Log log;
    /** The sounds to read. */
    private final Queue<Enum<?>> asked = new ArrayDeque<>();
    /** The effects read. */
    private final Map<Effect, ShortSound> effects = new EnumMap<>(Effect.class);
    /** The ambiences read. */
    private final Map<Ambience, ShortSound> ambiences = new EnumMap<>(Ambience.class);
    /** The sound being read, <code>null</code> for none. */
    private AsyncHandle<ShortSound> next;

    /**
     * Create the sounds, which are not read yet.
     * 
     * @param context What the launcher gives the game.
     * @param decoders Read the files.
     */
    SoundBank(GameContext context, AudioDecoders decoders)
    {
        super();
        this.context = context;
        cache = new ShortSoundCache(context.getOptions().shaders(), decoders);
        workers = context.getPlatform().getWorkerPool();
        log = context.getOptions().log();
        Collections.addAll(asked, Effect.values());
        Collections.addAll(asked, Ambience.values());
    }

    /**
     * Take the sound that is read, and read the next one.
     */
    void update()
    {
        if (next != null && next.getState() != AsyncState.PENDING)
        {
            final Enum<?> sound = asked.remove();
            if (next.getState() == AsyncState.READY)
            {
                add(sound, next.get());
            }
            else
            {
                log.log(LogLevel.WARNING, "A sound cannot be heard: " + getFile(sound), next.getFailure());
            }
            next = null;
        }
        if (next == null && !asked.isEmpty())
        {
            next = cache.loadAsync(getFile(asked.element()), workers, context.getWiring().getInbox());
        }
    }

    /**
     * Get an effect.
     * 
     * @param effect The effect.
     * @return The sound, <code>null</code> if it cannot be heard yet.
     */
    ShortSound get(Effect effect)
    {
        return effects.get(effect);
    }

    /**
     * Get an ambience.
     * 
     * @param ambience The ambience.
     * @return The sound, <code>null</code> if it cannot be heard yet.
     */
    ShortSound get(Ambience ambience)
    {
        return ambiences.get(ambience);
    }

    /**
     * Release the sounds, which are not heard any more.
     */
    void close()
    {
        asked.clear();
        if (next != null && !next.cancel() && next.getState() == AsyncState.READY)
        {
            next.get().release();
        }
        next = null;
        effects.values().forEach(ShortSound::release);
        effects.clear();
        ambiences.values().forEach(ShortSound::release);
        ambiences.clear();
    }

    /**
     * Take a sound.
     * 
     * @param name Its name.
     * @param sound The sound.
     */
    private void add(Enum<?> name, ShortSound sound)
    {
        if (name instanceof final Effect effect)
        {
            sound.setGroup(effect.isAnswer() ? MixerGroup.UI : MixerGroup.EFFECTS);
            effects.put(effect, sound);
        }
        else
        {
            sound.setLooping(true);
            ambiences.put((Ambience) name, sound);
        }
    }

    /**
     * Get the file of a sound.
     * 
     * @param sound Its name.
     * @return The file.
     */
    private static ResourceKey getFile(Enum<?> sound)
    {
        return sound instanceof final Effect effect ? effect.getFile() : ((Ambience) sound).getFile();
    }
}
