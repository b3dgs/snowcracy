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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.audio.Soundscape;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.TownHud;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.Site;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.townview.TownView;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * The town of the resort, in place of the map while the player develops it. The days go on.
 */
final class TownScreen
{
    /** The revision of something to show again. */
    private static final int STALE = -1;

    /** What the launcher gives the game. */
    private final GameContext context;
    /** What the player asks. */
    private final InputState input;
    /** Draws the town. */
    private final TownView view;
    /** Moves the town. */
    private final MapHand hand;
    /** The buttons and the panels. */
    private final TownHud hud;
    /** Answers with sounds. */
    private final ActionSounds sounds;
    /** The days, <code>null</code> while the map is shown. */
    private Season season;
    /** What the player does in the town, <code>null</code> before it was seen. */
    private TownPlanning planning;
    /** The state of the planning the buttons show. */
    private int shown = STALE;
    /** The state of the days they show. */
    private int seen = STALE;
    /** The changes of the town the days know. */
    private int changes;

    /**
     * Create the screen, which is not shown.
     * 
     * @param context What the launcher gives the game.
     * @param workers Make the pictures.
     * @param input What the player asks.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param sounds Plays what is heard.
     * @param exit Whether the player can end the game.
     */
    TownScreen(GameContext context,
               Workers workers,
               InputState input,
               Fonts fonts,
               StringTable strings,
               Soundscape sounds,
               boolean exit)
    {
        super();
        this.context = context;
        this.input = input;
        this.sounds = new ActionSounds(sounds);
        final Resources resources = context.getOptions().shaders();
        final TextureStore textures = context.getRenderer().getTextureStore();
        view = new TownView(resources, textures, workers);
        hud = new TownHud(resources, textures, fonts, strings, sounds.getVolumes(), exit);
        hand = new MapHand(view.getCamera(), this::isFree);
    }

    /**
     * Tell whether a pointer is on the town.
     * 
     * @param pointer The index of the pointer.
     * @return <code>false</code> if it is on a button or on a panel.
     */
    private boolean isFree(int pointer)
    {
        return !hud.contains(input.getPointerX(pointer), input.getPointerY(pointer));
    }

    /**
     * Give the screen the size of the frame.
     */
    void fit()
    {
        final Platform platform = context.getPlatform();
        view.getCamera().setFrame(platform.getLogicalWidth(), platform.getLogicalHeight());
        hud.setFrame(platform.getLogicalWidth(), platform.getLogicalHeight());
        shown = STALE;
    }

    /**
     * Show the town.
     * 
     * @param days The days of its area.
     */
    void open(Season days)
    {
        season = days;
        final TownEditor town = days.getTownEditor();
        if (planning == null || planning.getTown() != town)
        {
            planning = new TownPlanning(town);
            view.getCamera().reset();
        }
        changes = town.getChanges();
        view.getLife().clear();
        shown = STALE;
    }

    /**
     * Go back to the map.
     */
    void leave()
    {
        season = null;
    }

    /**
     * Tell whether the town is shown.
     * 
     * @return <code>true</code> if it is, <code>false</code> for the map.
     */
    boolean isOpen()
    {
        return season != null;
    }

    /**
     * Get what the player does in the town.
     * 
     * @return The planning, <code>null</code> before the town was seen.
     */
    TownPlanning getPlanning()
    {
        return planning;
    }

    /**
     * Get what draws the town.
     * 
     * @return The view.
     */
    TownView getView()
    {
        return view;
    }

    /**
     * Follow the player.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     * @param pressed The command of a key, <code>null</code> for none.
     * @return What the player asks that is not of the town, <code>null</code> for nothing.
     */
    Command update(double stepSeconds, Command pressed)
    {
        view.getMoment().read(season);
        view.getLife().update(planning.getTown(), view.getMoment(), stepSeconds);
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
        if (input.wasPressed(Controls.CANCEL))
        {
            planning.cancel();
        }
        return execute(pointed == null ? pressed : pointed);
    }

    /**
     * Follow the pointer, on the town or over the buttons.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return The command of the button pressed, <code>null</code> for none.
     */
    private Command point(double x, double y)
    {
        if (hand.wasClicked())
        {
            aim(hand.getX(), hand.getY());
            sounds.click(planning);
        }
        else if (hud.contains(x, y))
        {
            planning.leave();
            return input.wasPressed(Controls.CLICK) ? hud.find(x, y) : null;
        }
        else if (!hand.isMoving())
        {
            aim(x, y);
        }
        return null;
    }

    /**
     * Point at the town.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    private void aim(double x, double y)
    {
        final Cell cell = view.getCamera().getCell(x, y);
        if (cell == null)
        {
            planning.leave();
        }
        else
        {
            planning.move(cell.tx(), cell.ty());
        }
    }

    /**
     * Do a command of the town.
     * 
     * @param command The command, <code>null</code> for none.
     * @return The command if it is not of the town, <code>null</code> once done.
     */
    private Command execute(Command command)
    {
        if (command == null)
        {
            return null;
        }
        final Command left = perform(command);
        if (left == null && command.isOfTown())
        {
            sounds.answer(command, planning.getTown().getChanges());
        }
        return left;
    }

    /**
     * Do a command of the town.
     * 
     * @param command The command.
     * @return The command if it is not of the town, <code>null</code> once done.
     */
    private Command perform(Command command)
    {
        sounds.remember(planning);
        Command left = null;
        switch (command)
        {
            case ROAD, RUN -> planning.chooseRoad();
            case REMOVE -> planning.remove(season.getRules().calendar().works().contains(season.getDate()));
            case UNDO -> planning.undo();
            case BUDGET, SCHOOL -> toggleCard(command);
            case SOUND -> toggleSound();
            case EVENT_FOLD -> foldEvent();
            case CLOSER -> hand.zoom(1);
            case FARTHER -> hand.zoom(-1);
            case TOWN, EXIT, PAUSE, DAY, SEASON, SLOW, MEDIUM, FAST, FASTEST, EVENT_ACT, EVENT_LEAVE -> left = command;
            default -> choose(command);
        }
        return left;
    }

    /**
     * Show the card of a tool, or the one of the town again.
     * 
     * @param command The tool: the budget or the ski school.
     */
    private void toggleCard(Command command)
    {
        hud.toggle(command);
        shown = STALE;
    }

    /**
     * Fold the card of what happens, or open it.
     */
    private void foldEvent()
    {
        hud.foldEvent();
        shown = STALE;
    }

    /**
     * Show the volumes, or the buildings again.
     */
    private void toggleSound()
    {
        planning.cancel();
        hud.toggleSound();
        shown = STALE;
    }

    /**
     * Choose what to build, or change a volume.
     * 
     * @param command The command, which does nothing here if it is one of the mountain.
     */
    private void choose(Command command)
    {
        if (command.getStructure() != null)
        {
            planning.choose(command.getStructure());
        }
        else if (sounds.execute(command))
        {
            shown = STALE;
        }
    }

    /**
     * Give the hours to show.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    void setTime(int resort, int real)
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
     * @param again Whether to show the panels again even if nothing changed in the town.
     */
    void refresh(Light light, Resort resort, Command confirmed, String warning, boolean again)
    {
        final TownEditor town = planning.getTown();
        if (town.getChanges() != changes)
        {
            changes = town.getChanges();
            season.refresh();
        }
        final Site site = season.getTown();
        view.update(town, season.getSnowpack().getDepth(site.altitude(), site.exposure()), light);
        hud.setZoom(!view.getCamera().isClosest(), !view.getCamera().isWhole());
        if (again || shown != planning.getRevision() || seen != season.getRevision())
        {
            shown = planning.getRevision();
            seen = season.getRevision();
            hud.show(planning, season, resort, confirmed, warning);
        }
    }

    /**
     * Draw the town.
     * 
     * @param commands The frame.
     * @param shapes Draws the marks and the plates.
     */
    void draw(CommandBuffer commands, Shapes shapes)
    {
        view.draw(commands, shapes, planning);
    }

    /**
     * Draw the buttons and the panels.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    void drawHud(CommandBuffer commands, Shapes shapes)
    {
        hud.draw(commands, shapes);
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        view.close();
        hud.close();
    }
}
