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
import java.util.function.Function;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;

/**
 * The buttons and the panels over the town or the snowpark: the tools at the right, what can be built under the panel
 * at the top, the day at the bottom, and a card.
 */
public abstract class InnerHud // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The space beside the panels, in letters. */
    private static final double MARGIN = 1;
    /** The key of the button that goes back to the map. */
    private static final String BACK = "tool.mountain";

    /** The texts. */
    private final StringTable strings;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The panel. */
    private final Label panel;
    /** The day. */
    private final SeasonPanel day;
    /** The card of the place, of the budget or of the ski school. */
    private final InnerCards cards;
    /** What happens to the resort. */
    private final Postcard postcard;
    /** The buttons of the zoom. */
    private final ZoomBar zoomBar = new ZoomBar();
    /** The buttons of the tools. */
    private final List<Button> tools;
    /** The buttons of what can be built. */
    private final ButtonRow choices;
    /** The volumes, in place of these buttons while they are asked. */
    private final SoundPage sound;
    /** Lights and explains the button under the pointer. */
    private final Tips tips;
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
     * @param content What is particular to the place.
     */
    InnerHud(Resources resources,
             TextureStore textures,
             Fonts fonts,
             StringTable strings,
             Volumes volumes,
             Content content)
    {
        super();
        this.strings = strings;
        icons = new Icons(resources);
        panel = new Label(textures, fonts);
        day = new SeasonPanel(textures, fonts, strings);
        cards = new InnerCards(resources, textures, fonts, strings, content.card);
        postcard = new Postcard(resources, textures, fonts, strings, icons);
        tools = ButtonRow.createButtons(textures, fonts, content.tools);
        choices = new ButtonRow(textures, fonts, content.choices);
        sound = new SoundPage(textures, fonts, strings, icons, volumes);
        tips = new Tips(textures, fonts, strings, this::find, this::contains, this::isOff, content.tools.get(0));
    }

    /**
     * Set the keys told by the explanations of the buttons.
     * 
     * @param names Gives the name of the key of a button, <code>null</code> for none.
     */
    public final void setKeys(Function<Command, String> names)
    {
        tips.setKeys(names);
    }

    /**
     * Take the size of the frame.
     * 
     * @param frameWidth The width, in pixels.
     * @param frameHeight The height, in pixels.
     */
    public final void setFrame(int frameWidth, int frameHeight)
    {
        width = frameWidth;
        height = frameHeight;
        tallest = 0;
        size = Hud.getLetter(frameHeight);
        final double margin = getMargin();
        tips.setFrame(frameWidth, frameHeight, size);
        day.setDisplay(frameHeight);
        day.setPlace(new SeasonPanel.Place(margin, false, frameHeight - margin, frameHeight));
    }

    /**
     * Give the hours to show.
     * 
     * @param resort The time at the resort, in minutes since midnight.
     * @param real The time of the player, in minutes since midnight.
     */
    public final void setTime(int resort, int real)
    {
        day.setTime(resort, real);
    }

    /**
     * Tell how the place can be looked at.
     * 
     * @param nearer Whether it can be looked at closer.
     * @param away Whether it can be looked at from farther.
     */
    public final void setZoom(boolean nearer, boolean away)
    {
        if (zoomBar.setZoom(nearer, away))
        {
            tips.refresh();
        }
    }

    /**
     * Show the card of a tool, or the one of the place again.
     * 
     * @param command The tool: the budget or the ski school.
     */
    public final void toggle(Command command)
    {
        cards.toggle(command);
    }

    /**
     * Show the volumes in place of what can be built, or the contrary.
     */
    public final void toggleSound()
    {
        sound.ask(!sound.isAsked());
    }

    /**
     * Fold the card of what happens, or open it.
     */
    public final void foldEvent()
    {
        postcard.toggle();
    }

    /**
     * Get the lines of the panel.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param warning The key of a warning, <code>null</code> for none.
     * @return The lines.
     */
    abstract List<String> getLines(Season season, Resort resort, String warning);

    /**
     * Tell whether the player places something.
     * 
     * @return <code>true</code> if the card of what happens has to leave the room.
     */
    abstract boolean isPlacing();

    /**
     * Tell whether a button is the one of what the player holds.
     * 
     * @param command What it asks.
     * @return <code>true</code> if it is.
     */
    abstract boolean isHeld(Command command);

    /**
     * Tell whether a tool does something now.
     * 
     * @param command What it asks.
     * @return <code>true</code> if it does.
     */
    abstract boolean isOn(Command command);

    /**
     * Tell whether a button of what can be built is there.
     * 
     * @param command What it asks.
     * @return <code>true</code> if it is.
     */
    boolean isPresent(Command command)
    {
        return true;
    }

    /**
     * Read what the card of the place tells.
     * 
     * @param season The days.
     */
    abstract void read(Season season);

    /**
     * Show what the player does, and the day.
     * 
     * @param season The days.
     * @param resort The resort.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning, <code>null</code> for none.
     */
    final void show(Season season, Resort resort, Command confirmed, String warning)
    {
        for (final Button button : tools)
        {
            showTool(button, button.getCommand() == confirmed);
        }
        final double space = Hud.getSpace(size);
        final double left = Button.stack(tools, width, size, size, space);
        final double top = Button.getBottom(tools, size, space);
        zoomBar.setPlace((double) width - size, top + space, Hud.ZOOM * size, space);
        final boolean placing = isPlacing();
        final boolean heard = sound.isAsked() && !placing;
        panel.show(heard ? sound.getLines() : getLines(season, resort, warning), size, Hud.PLATE, Hud.TEXT);
        choices.setShown(!heard);
        sound.show(heard, size);
        for (final Button button : choices.getButtons())
        {
            final Command command = button.getCommand();
            final String key = command.getKey();
            final boolean on = isOn(command);
            button.setPresent(isPresent(command));
            button.getLabel()
                  .show(icons.get(key, on), List.of(strings.get(key)), size, Hud.PLATE, on ? Hud.TEXT : Hud.OFF);
            button.setLook(Hud.PLATE, isHeld(command));
            button.setOn(on);
        }
        final double margin = getMargin();
        tallest = Math.max(tallest, panel.getHeight());
        choices.place(margin, margin + tallest + space, left - size, space);
        sound.place(margin, margin + tallest + space, left - size, space);
        day.show(season, resort, size);
        postcard.show(season.getEvents(), size);
        postcard.setPlace(new Postcard.Room(margin, choices.getBottom(), left - space, day.getTop() - space, height),
                          !placing);
        final double right = width - (1 + Hud.ZOOM) * size - 2 * space;
        read(season);
        cards.show(season, resort, size);
        cards.setPlace(right, top + space, left - space, height);
        tips.show(season, false);
    }

    /**
     * Show the button of a tool.
     * 
     * @param button The button.
     * @param asked Whether it has to be pressed again.
     */
    private void showTool(Button button, boolean asked)
    {
        final Command command = button.getCommand();
        final int ground = asked ? Hud.WARNING : Hud.PLATE;
        final boolean on = isOn(command);
        // The first one goes back to the map.
        final String key = button == tools.get(0) ? BACK : command.getKey();
        button.getLabel()
              .show(icons.get(key, on),
                    List.of(strings.get(asked ? Hud.getQuestion(command) : key)),
                    size,
                    ground,
                    on ? Hud.TEXT : Hud.OFF);
        button.setLook(ground, isHeld(command));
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
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    final boolean isOff(Command command)
    {
        final boolean fixed = Button.isOff(tools, command) || zoomBar.isOff(command) || postcard.isOff(command);
        return fixed || choices.isOff(command) || sound.isOff(command);
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    public final Command find(double x, double y)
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
        return found == null ? choices.find(x, y) : found;
    }

    /**
     * Light the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param seconds The time since the last call, in seconds.
     */
    public final void light(double x, double y, double seconds)
    {
        tips.update(find(x, y), x, y, seconds);
    }

    /**
     * Light no button: the pointer is not there, or not free to press one.
     */
    public final void unlight()
    {
        tips.clear();
    }

    /**
     * Tell whether a point is on a panel or on a button.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    public final boolean contains(double x, double y)
    {
        final double margin = getMargin();
        final boolean inPanel = x >= margin && x < margin + panel.getWidth()
                                && y >= margin && y < margin + panel.getHeight();
        return inPanel || cards.contains(x, y) || day.contains(x, y) || find(x, y) != null;
    }

    /**
     * Draw the buttons and the panels.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    public final void draw(CommandBuffer commands, Shapes shapes)
    {
        final Hover hover = tips.getHover();
        for (int i = 0; i < tools.size(); i++)
        {
            tools.get(i).draw(commands, shapes, hover);
        }
        day.draw(commands, shapes, hover);
        zoomBar.draw(commands, shapes, hover);
        panel.draw(commands, (float) getMargin(), (float) getMargin());
        choices.draw(commands, shapes, hover);
        sound.draw(commands, shapes, hover);
        cards.draw(commands, shapes);
        postcard.draw(commands, shapes, hover);
        tips.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    public final void close()
    {
        panel.close();
        day.close();
        tools.forEach(button -> button.getLabel().close());
        choices.close();
        sound.close();
        cards.close();
        postcard.close();
        tips.close();
    }

    /**
     * What is particular to a place.
     * 
     * @param tools The tools, the one that goes back to the map first.
     * @param choices What can be built.
     * @param card What its card tells.
     */
    record Content(List<Command> tools, List<Command> choices, FigureText card)
    {
        // Values only.
    }
}
