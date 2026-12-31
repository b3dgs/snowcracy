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
package com.b3dgs.snowcracy.hud;

import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * The buttons and the panels over the town: the tools at the right, the buildings under the panel at the top, the day
 * at the bottom, and the card of the town or of the budget.
 */
public final class TownHud // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The space beside the panels, in letters. */
    private static final double MARGIN = 1;

    /** The texts. */
    private final StringTable strings;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The text of the panel. */
    private final TownText lines;
    /** The panel. */
    private final Label panel;
    /** The day. */
    private final SeasonPanel day;
    /** The card of the town. */
    private final TownCard card;
    /** The card of the budget. */
    private final BudgetCard budget;
    /** What happens to the resort. */
    private final Postcard postcard;
    /** The buttons of the zoom. */
    private final ZoomBar zoomBar = new ZoomBar();
    /** The buttons of the tools. */
    private final List<Button> tools;
    /** The buttons of the buildings. */
    private final ButtonRow buildings;
    /** The volumes, in place of the buildings while they are asked. */
    private final SoundPage sound;
    /** Lights the button under the pointer. */
    private final Hover hover = new Hover();
    /** The width of the frame, in pixels. */
    private int width;
    /** The height of the frame, in pixels. */
    private int height;
    /** The size of the letters, in pixels. */
    private int size = 1;
    /** The most height the panel took, in pixels: the buttons under it do not move under the pointer. */
    private double tallest;

    /**
     * Create the buttons and the panels.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param volumes The volumes.
     * @param exit Whether there is a button that ends the game.
     */
    public TownHud(Resources resources,
                   TextureStore textures,
                   Fonts fonts,
                   StringTable strings,
                   Volumes volumes,
                   boolean exit)
    {
        super();
        this.strings = strings;
        icons = new Icons(resources);
        lines = new TownText(strings);
        panel = new Label(textures, fonts);
        day = new SeasonPanel(textures, fonts, strings);
        card = new TownCard(textures, fonts, strings);
        budget = new BudgetCard(textures, fonts, strings);
        postcard = new Postcard(resources, textures, fonts, strings, icons);
        tools = ButtonRow.createButtons(textures, fonts, Command.getTownTools(exit));
        buildings = new ButtonRow(textures, fonts, Command.BUILDINGS);
        sound = new SoundPage(textures, fonts, strings, icons, volumes);
    }

    /**
     * Take the size of the frame.
     * 
     * @param frameWidth The width, in pixels.
     * @param frameHeight The height, in pixels.
     */
    public void setFrame(int frameWidth, int frameHeight)
    {
        width = frameWidth;
        height = frameHeight;
        tallest = 0;
        size = Hud.getLetter(frameHeight);
        final double margin = getMargin();
        day.setDisplay(frameHeight);
        day.setPlace(new SeasonPanel.Place(margin, false, frameHeight - margin, frameHeight));
    }

    /**
     * Give the hours to show.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    public void setTime(int resort, int real)
    {
        day.setTime(resort, real);
    }

    /**
     * Tell how the town can be looked at.
     * 
     * @param nearer Whether it can be looked at closer.
     * @param away Whether it can be looked at from farther.
     */
    public void setZoom(boolean nearer, boolean away)
    {
        zoomBar.setZoom(nearer, away);
    }

    /**
     * Show the card of the budget, or the one of the town again.
     */
    public void toggleBudget()
    {
        budget.ask(!budget.isAsked());
    }

    /**
     * Show the volumes in place of the buildings, or the buildings again.
     */
    public void toggleSound()
    {
        sound.ask(!sound.isAsked());
    }

    /**
     * Fold the card of what happens, or open it.
     */
    public void foldEvent()
    {
        postcard.toggle();
    }

    /**
     * Show what the player does, and the day.
     * 
     * @param planning What the player does in the town.
     * @param season The days.
     * @param resort The resort.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning, <code>null</code> for none.
     */
    public void show(TownPlanning planning, Season season, Resort resort, Command confirmed, String warning)
    {
        for (final Button button : tools)
        {
            showTool(button, planning, button.getCommand() == confirmed);
        }
        final double space = Hud.getSpace(size);
        final double left = Button.stack(tools, width, size, space);
        final double top = Button.getBottom(tools, size, space);
        zoomBar.setPlace((double) width - size, top + space, Hud.ZOOM * size, space);
        final boolean heard = sound.isAsked() && !planning.isPlacing();
        panel.show(heard ? sound.getLines() : lines.getLines(planning, season, resort, warning),
                   size,
                   Hud.PLATE,
                   Hud.TEXT);
        buildings.setShown(!heard);
        sound.show(heard, size);
        for (final Button button : buildings.getButtons())
        {
            final Command command = button.getCommand();
            button.getLabel()
                  .show(icons.get(command.getKey(), true),
                        List.of(strings.get(command.getKey())),
                        size,
                        Hud.PLATE,
                        Hud.TEXT);
            button.setLook(Hud.PLATE, command.getStructure() == planning.getType());
        }
        final double margin = getMargin();
        tallest = Math.max(tallest, panel.getHeight());
        buildings.place(margin, margin + tallest + space, left - size, space);
        sound.place(margin, margin + tallest + space, left - size, space);
        day.show(season, resort, size);
        postcard.show(season.getEvents(), size);
        postcard.setPlace(new Postcard.Room(margin, buildings.getBottom(), left - space, day.getTop() - space, height),
                          !planning.isPlacing());
        final double right = width - (1 + Hud.ZOOM) * size - 2 * space;
        if (budget.isAsked())
        {
            budget.show(season, resort, size);
            budget.setPlace(right, top + space, left - space, height);
        }
        else
        {
            budget.hide();
            card.show(planning, season, size);
            card.setPlace(right, top + space, left - space, height);
        }
    }

    /**
     * Show the button of a tool.
     * 
     * @param button The button.
     * @param planning What the player does in the town.
     * @param asked Whether it has to be pressed again.
     */
    private void showTool(Button button, TownPlanning planning, boolean asked)
    {
        final Command command = button.getCommand();
        final int ground = asked ? Hud.WARNING : Hud.PLATE;
        final boolean on = switch (command)
        {
            case REMOVE -> planning.getSelected() != null;
            case UNDO -> planning.getTown().isUndoable();
            default -> true;
        };
        final String key = command == Command.TOWN ? "tool.mountain" : command.getKey();
        button.getLabel()
              .show(icons.get(key, on),
                    List.of(strings.get(asked ? Hud.getQuestion(command) : key)),
                    size,
                    ground,
                    on ? Hud.TEXT : Hud.OFF);
        button.setLook(ground, command == Command.ROAD && planning.isRoad());
        button.setOn(on);
    }

    /**
     * Get the space beside the panels.
     * 
     * @return The space, in pixels.
     */
    private double getMargin()
    {
        return MARGIN * size;
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    public Command find(double x, double y)
    {
        // The card can be over the others.
        Command found = postcard.find(x, y);
        if (found == null)
        {
            found = Button.find(tools, x, y);
        }
        if (found == null)
        {
            found = day.find(x, y);
        }
        if (found == null)
        {
            found = zoomBar.find(x, y);
        }
        if (found == null)
        {
            found = sound.find(x, y);
        }
        return found == null ? buildings.find(x, y) : found;
    }

    /**
     * Light the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param seconds The time since the last call, in seconds.
     */
    public void light(double x, double y, double seconds)
    {
        hover.update(find(x, y), x, y, seconds);
    }

    /**
     * Light no button: the pointer is not there, or not free to press one.
     */
    public void unlight()
    {
        hover.clear();
    }

    /**
     * Tell whether a point is on a panel or on a button.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    public boolean contains(double x, double y)
    {
        final double margin = getMargin();
        final boolean inPanel = x >= margin && x < margin + panel.getWidth()
                                && y >= margin && y < margin + panel.getHeight();
        final boolean inCard = budget.isAsked() ? budget.contains(x, y) : card.contains(x, y);
        return inPanel || inCard || day.contains(x, y) || find(x, y) != null;
    }

    /**
     * Draw the buttons and the panels.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        for (int i = 0; i < tools.size(); i++)
        {
            tools.get(i).draw(commands, shapes, hover);
        }
        day.draw(commands, shapes, hover);
        zoomBar.draw(commands, shapes, hover);
        panel.draw(commands, (float) getMargin(), (float) getMargin());
        buildings.draw(commands, shapes, hover);
        sound.draw(commands, shapes, hover);
        if (budget.isAsked())
        {
            budget.draw(commands, shapes);
        }
        else
        {
            card.draw(commands, shapes);
        }
        postcard.draw(commands, shapes, hover);
    }

    /**
     * Release the textures.
     */
    public void close()
    {
        panel.close();
        day.close();
        tools.forEach(button -> button.getLabel().close());
        buildings.close();
        sound.close();
        card.close();
        budget.close();
        postcard.close();
    }
}
