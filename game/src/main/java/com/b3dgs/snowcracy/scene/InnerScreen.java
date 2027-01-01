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

import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.audio.Soundscape;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Folds;
import com.b3dgs.snowcracy.hud.InnerHud;
import com.b3dgs.snowcracy.isometric.IsometricCamera;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * A place of the resort seen from close, in place of the map while the player develops it. The days go on.
 */
abstract class InnerScreen
{
    /** The revision of something to show again. */
    private static final int STALE = -1;

    /** What the launcher gives the game. */
    private final GameContext context;
    /** What the player asks. */
    private final InputState input;
    /** How the place is seen. */
    private final IsometricCamera camera;
    /** The buttons and the panels. */
    private final InnerHud hud;
    /** Moves the place. */
    private final MapHand hand;
    /** Answers with sounds. */
    private final ActionSounds sounds;
    /** The days, <code>null</code> while the map is shown. */
    private Season season;
    /** The state of the planning the buttons show. */
    private int shown = STALE;
    /** The state of the days they show. */
    private int seen = STALE;
    /** The changes of the place the days know. */
    private int changes;

    /**
     * Create the screen, which is not shown.
     * 
     * @param context What the launcher gives the game.
     * @param input What the player asks.
     * @param sounds Plays what is heard.
     * @param camera How the place is seen.
     * @param hud The buttons and the panels.
     */
    InnerScreen(GameContext context, InputState input, Soundscape sounds, IsometricCamera camera, InnerHud hud)
    {
        super();
        this.context = context;
        this.input = input;
        this.sounds = new ActionSounds(sounds);
        this.camera = camera;
        this.hud = hud;
        hand = new MapHand(camera, this::isFree);
    }

    /**
     * Take the place of an area.
     * 
     * @param days The days of the area.
     * @return <code>true</code> if it is another place than the one seen before.
     */
    abstract boolean enter(Season days);

    /**
     * Let what lives there move.
     * 
     * @param days The days.
     * @param stepSeconds The duration of the step, in seconds.
     */
    abstract void live(Season days, double stepSeconds);

    /**
     * Point at the place.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    abstract void aim(double x, double y);

    /**
     * Point at nothing.
     */
    abstract void release();

    /**
     * Click on what is pointed.
     * 
     * @param answers Answers with sounds.
     */
    abstract void click(ActionSounds answers);

    /**
     * Go one step back.
     */
    abstract void cancel();

    /**
     * Do a command that only this place has.
     * 
     * @param command The command.
     * @param days The days.
     * @return <code>false</code> if it is about something else.
     */
    abstract boolean perform(Command command, Season days);

    /**
     * Tell whether a command is one of the place.
     * 
     * @param command The command.
     * @return <code>true</code> if it is answered here.
     */
    abstract boolean isOwn(Command command);

    /**
     * Get how often the place changed.
     * 
     * @return The changes.
     */
    abstract int getChanges();

    /**
     * Get the state of what the player does.
     * 
     * @return The revision.
     */
    abstract int getRevision();

    /**
     * Show the place.
     * 
     * @param days The days.
     * @param light The light of the hour.
     */
    abstract void show(Season days, Light light);

    /**
     * Show what the player does.
     * 
     * @param days The days.
     * @param resort The resort.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning, <code>null</code> for none.
     */
    abstract void showHud(Season days, Resort resort, Command confirmed, String warning);

    /**
     * Tell whether the player places something.
     * 
     * @return <code>true</code> with something in hand.
     */
    abstract boolean isPlacing();

    /**
     * Tell whether the place still exists.
     * 
     * @return <code>false</code> once the player took it away.
     */
    abstract boolean isStanding();

    /**
     * Tell whether there is something to draw.
     * 
     * @return <code>false</code> before the first pictures.
     */
    abstract boolean isReady();

    /**
     * Draw the place.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks and the plates.
     */
    abstract void draw(CommandBuffer commands, Shapes shapes);

    /**
     * Tell whether a pointer is on the place.
     * 
     * @param pointer The index of the pointer.
     * @return <code>false</code> if it is on a button or on a panel.
     */
    private boolean isFree(int pointer)
    {
        return !hud.contains(input.getPointerX(pointer), input.getPointerY(pointer));
    }

    /**
     * Set the keys told by the explanations of the buttons.
     * 
     * @param keys Gives the name of the key of a button, <code>null</code> for none.
     */
    final void setKeys(KeyNames keys)
    {
        hud.setKeys(keys);
    }

    /**
     * Set the parts of the interface that the player hides.
     * 
     * @param folds The parts.
     */
    final void setFolds(Folds folds)
    {
        hud.setFolds(folds);
    }

    /**
     * Get the buttons and the panels.
     * 
     * @return What is over the place.
     */
    final InnerHud getHud()
    {
        return hud;
    }

    /**
     * Give the screen the size of the frame.
     */
    final void fit()
    {
        final Platform platform = context.getPlatform();
        camera.setFrame(platform.getLogicalWidth(), platform.getLogicalHeight());
        hud.setFrame(platform.getLogicalWidth(), platform.getLogicalHeight());
        shown = STALE;
    }

    /**
     * Show the place.
     * 
     * @param days The days of its area.
     */
    final void open(Season days)
    {
        season = days;
        if (enter(days))
        {
            camera.reset();
        }
        changes = getChanges();
        shown = STALE;
    }

    /**
     * Go back to the map.
     */
    final void leave()
    {
        season = null;
    }

    /**
     * Tell whether the place is shown.
     * 
     * @return <code>true</code> if it is, <code>false</code> for the map.
     */
    final boolean isOpen()
    {
        return season != null;
    }

    /**
     * Follow the player.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     * @param pressed The command of a key, <code>null</code> for none.
     * @return What the player asks that is not of the place, <code>null</code> for nothing.
     */
    final Command update(double stepSeconds, Command pressed)
    {
        live(season, stepSeconds);
        hand.update(input, stepSeconds, context.getPlatform().getLogicalHeight());
        hand.look(input, context.getPlatform());
        final double x = input.getPointerX(0);
        final double y = input.getPointerY(0);
        if (input.isPointerInside(0) && !hand.isMoving())
        {
            hud.light(x, y, stepSeconds);
        }
        else
        {
            hud.unlight();
        }
        final Command pointed = point(x, y);
        if (input.wasPressed(Controls.CANCEL) && !dismiss())
        {
            cancel();
        }
        return execute(pointed == null ? pressed : pointed);
    }

    /**
     * Follow the pointer, on the place or over the buttons.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The command of the button pressed, <code>null</code> for none.
     */
    private Command point(double x, double y)
    {
        if (hand.wasClicked() && hud.hasPopup())
        {
            press(hand.getX(), hand.getY());
        }
        else if (hand.wasClicked())
        {
            aim(hand.getX(), hand.getY());
            click(sounds);
        }
        else if (hud.contains(x, y))
        {
            release();
            return input.wasPressed(Controls.CLICK) ? press(x, y) : null;
        }
        else if (!hand.isMoving())
        {
            aim(x, y);
        }
        return null;
    }

    /**
     * Press the interface: a button, or beside what is open, which closes it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The command of the button, <code>null</code> for none.
     */
    private Command press(double x, double y)
    {
        final Command found = hud.find(x, y);
        if (found == null && !hud.isOnPopup(x, y))
        {
            dismiss();
        }
        return found;
    }

    /**
     * Close what is open over the place.
     * 
     * @return <code>true</code> if something was.
     */
    private boolean dismiss()
    {
        final boolean open = hud.hasPopup();
        if (open)
        {
            hud.closePopup();
            shown = STALE;
        }
        return open;
    }

    /**
     * Do a command of the place.
     * 
     * @param command The command, <code>null</code> for none.
     * @return The command if it is not of the place, <code>null</code> once done.
     */
    private Command execute(Command command)
    {
        if (command == null)
        {
            return null;
        }
        sounds.remember(getChanges());
        final Command left = perform(command);
        if (left == null && isOwn(command))
        {
            sounds.answer(command, getChanges());
        }
        return left;
    }

    /**
     * Do a command.
     * 
     * @param command The command.
     * @return The command if it is not of the place, <code>null</code> once done.
     */
    private Command perform(Command command)
    {
        Command left = null;
        switch (command)
        {
            case SOUND ->
            {
                // The volumes take the room of what can be built.
                cancel();
                hud.toggleSound();
                shown = STALE;
            }
            case EVENT_FOLD ->
            {
                hud.foldEvent();
                shown = STALE;
            }
            case CLOSER -> hand.zoom(1);
            case FARTHER -> hand.zoom(-1);
            case TOWN, SNOWPARK, PARK_MOVE, EXIT, PAUSE, SLOW, MEDIUM, FAST, FASTEST, EVENT_ACT,
                 EVENT_LEAVE, FOLD_MENU, FOLD_PANEL, FOLD_REPORT, FOLD_CARD -> left = command;
            default -> change(command);
        }
        return left;
    }

    /**
     * Do what a button of the place asks, or one of the sounds.
     * 
     * @param command The command of the button.
     */
    private void change(Command command)
    {
        if (!perform(command, season) && sounds.execute(command))
        {
            shown = STALE;
        }
    }

    /**
     * Show the card of a tool, or the one of the place again.
     * 
     * @param command The tool.
     */
    final void toggleCard(Command command)
    {
        hud.toggle(command);
        shown = STALE;
    }

    /**
     * Give the hours to show.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    final void setTime(int resort, int real)
    {
        hud.setTime(resort, real);
    }

    /**
     * Show what changed.
     * 
     * @param light The light of the hour.
     * @param resort The resort.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning, <code>null</code> for none.
     * @param again Whether to show the panels again even if nothing changed in the place.
     */
    final void refresh(Light light, Resort resort, Command confirmed, String warning, boolean again)
    {
        if (getChanges() != changes)
        {
            changes = getChanges();
            season.refresh();
        }
        show(season, light);
        hud.setZoom(!camera.isClosest(), !camera.isWhole());
        if (again || shown != getRevision() || seen != season.getRevision())
        {
            shown = getRevision();
            seen = season.getRevision();
            showHud(season, resort, confirmed, warning);
        }
    }

    /**
     * Draw the buttons and the panels.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    final void drawHud(CommandBuffer commands, Shapes shapes)
    {
        hud.draw(commands, shapes);
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        hud.close();
    }
}
