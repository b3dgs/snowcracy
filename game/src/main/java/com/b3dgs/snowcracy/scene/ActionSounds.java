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

import com.b3dgs.snowcracy.audio.Channel;
import com.b3dgs.snowcracy.audio.Effect;
import com.b3dgs.snowcracy.audio.Soundscape;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * Answers with a sound to what the player does, and changes how loud everything is.
 */
final class ActionSounds
{
    /** Plays the sounds. */
    private final Soundscape sounds;
    /** The lifts before a click. */
    private int lifts;
    /** The runs before a click. */
    private int runs;
    /** The lines of snow cannons before a click. */
    private int cannons;
    /** The cross-country ski trails before a click. */
    private int trails;
    /** The blasting lines before a click. */
    private int blasts;
    /** The points drawn before a click. */
    private int points;
    /** The changes before a click or a command. */
    private int changes;

    /**
     * Create the answers.
     * 
     * @param sounds Plays the sounds.
     */
    ActionSounds(Soundscape sounds)
    {
        super();
        this.sounds = sounds;
    }

    /**
     * Get what is heard.
     * 
     * @return What plays the sounds.
     */
    Soundscape getSounds()
    {
        return sounds;
    }

    /**
     * Click on the map.
     * 
     * @param planning What the player does there.
     */
    void click(Planning planning)
    {
        final Resort before = planning.getEditor().getResort();
        lifts = before.lifts().size();
        runs = before.runs().size();
        cannons = before.cannons().size();
        trails = before.trails().size();
        blasts = before.blasts().size();
        points = planning.getPoints().size();
        planning.click();
        sounds.play(findEffect(planning));
    }

    /**
     * Click on the town.
     * 
     * @param planning What the player does there.
     */
    void click(TownPlanning planning)
    {
        remember(planning.getTown().getChanges());
        final boolean started = planning.isRoadStarted();
        planning.click();
        final Effect effect;
        if (planning.getTown().getChanges() != changes)
        {
            effect = Effect.BUILD;
        }
        else if (planning.isPlacing())
        {
            effect = !started && planning.isRoadStarted() ? Effect.POINT : Effect.REFUSE;
        }
        else
        {
            effect = planning.getSelected() == null ? null : Effect.TICK;
        }
        sounds.play(effect);
    }

    /**
     * Remember the map before a command.
     * 
     * @param planning What the player does there.
     */
    void remember(Planning planning)
    {
        changes = planning.getChanges();
    }

    /**
     * Remember the town or the snowpark before a command.
     * 
     * @param before Its changes.
     */
    void remember(int before)
    {
        changes = before;
    }

    /**
     * Click on the snowpark.
     * 
     * @param planning What the player does there.
     */
    void click(ParkPlanning planning)
    {
        remember(planning.getPark().getChanges());
        planning.click();
        final Effect effect;
        if (planning.getPark().getChanges() != changes)
        {
            effect = Effect.BUILD;
        }
        else if (planning.isPlacing())
        {
            effect = Effect.REFUSE;
        }
        else
        {
            effect = planning.getSelected() == null ? null : Effect.TICK;
        }
        sounds.play(effect);
    }

    /**
     * Answer to a command once it is done.
     * 
     * @param command The command.
     * @param after The changes of the map or of the town since.
     */
    void answer(Command command, int after)
    {
        final Effect effect = switch (command)
        {
            case REMOVE, UNDO -> after == changes ? Effect.REFUSE : Effect.ERASE;
            case TOWN, SNOWPARK, PARK_MOVE, NEW, SETUP_START, LEFTWARD, RIGHTWARD, ACROSS -> Effect.UNFOLD;
            case GROOMER_BUY, GROOMER_SELL -> after == changes ? Effect.REFUSE : Effect.COINS;
            case BORROW, REPAY, EVENT_ACT -> Effect.COINS;
            // The wheel would repeat it.
            case CLOSER, FARTHER -> null;
            default -> command.isChoice() ? Effect.TICK : Effect.PRESS;
        };
        sounds.play(effect);
    }

    /**
     * Tell that something is bought.
     */
    void pay()
    {
        sounds.play(Effect.COINS);
    }

    /**
     * Change a volume, if a command asks it.
     * 
     * @param command The command.
     * @return <code>false</code> if it is about something else.
     */
    boolean execute(Command command)
    {
        final Volumes volumes = sounds.getVolumes();
        switch (command)
        {
            case MUSIC -> volumes.toggle(Channel.MUSIC);
            case MUSIC_LOWER -> volumes.change(Channel.MUSIC, -1);
            case MUSIC_HIGHER -> volumes.change(Channel.MUSIC, 1);
            case SOUNDS -> volumes.toggle(Channel.SOUNDS);
            case SOUNDS_LOWER -> volumes.change(Channel.SOUNDS, -1);
            case SOUNDS_HIGHER -> volumes.change(Channel.SOUNDS, 1);
            default ->
            {
                return false;
            }
        }
        sounds.save();
        return true;
    }

    /**
     * Find what a click on the map did.
     * 
     * @param planning What the player does there.
     * @return The effect, <code>null</code> for nothing.
     */
    private Effect findEffect(Planning planning)
    {
        final Resort after = planning.getEditor().getResort();
        final Effect effect;
        if (after.lifts().size() > lifts || after.blasts().size() > blasts)
        {
            effect = Effect.LIFT;
        }
        else if (after.runs().size() > runs || after.trails().size() > trails)
        {
            effect = Effect.RUN;
        }
        else if (after.cannons().size() > cannons)
        {
            effect = Effect.BUILD;
        }
        else if (planning.getTool() == Tool.SELECT)
        {
            effect = planning.getSelection() == null ? null : Effect.TICK;
        }
        else
        {
            effect = planning.getPoints().size() > points ? Effect.POINT : Effect.REFUSE;
        }
        return effect;
    }
}
