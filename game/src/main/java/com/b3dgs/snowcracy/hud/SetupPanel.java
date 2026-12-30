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

import java.util.ArrayList;
import java.util.List;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.difficulty.Preset;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.setup.Setting;

/**
 * The settings of a new game, in the middle of the frame: the presets, columns of sliders, what the one in use changes,
 * and the buttons under them. The first page has the settings to choose first and a line about the mountain, the other
 * one has them all. The letters are smaller where the frame has no room for the usual ones.
 */
public final class SetupPanel
{
    /** No row. */
    public static final int NONE = -1;
    /** The row of the presets, over the sliders. */
    public static final int PRESETS = -2;
    /** The veil over the map. */
    private static final int VEIL = 0x90081428;
    /** The color of the titles of the sections. */
    static final int TITLES = 0xFFB9C8E6;
    /** The color of the plate of a button to press again. */
    private static final int WARNING = 0xFFB4281E;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The space around and between the columns, in letters. */
    private static final double SPACE = 0.6;
    /** The size of the title, in letters. */
    private static final double TITLE = 1.4;
    /** The spaces from top to bottom. */
    private static final int SPACES = 5;
    /** How many times a size is lowered to fit the frame. */
    private static final int TRIES = 3;

    /** The fonts. */
    private final Fonts fonts;
    /** The texts. */
    private final SetupText text;
    /** The icons. */
    private final Icons icons;
    /** The title. */
    private final Label heading;
    /** What the setting in use changes. */
    private final Label help;
    /** The mountain in a few words. */
    private final Label summary;
    /** The settings to choose first. */
    private final SetupPage first;
    /** All the settings. */
    private final SetupPage all;
    /** The settings of the game. */
    private final NewGame game;
    /** The settings shown. */
    private SetupPage page;
    /** The buttons of the presets. */
    private final ButtonRow choices;
    /** The preset under the pointer, <code>null</code> for none. */
    private Preset hint;
    /** The buttons. */
    private final ButtonRow buttons;
    /** Lights the button under the pointer. */
    private final Hover hover = new Hover();
    /** The size of the letters asked, in pixels. */
    private int wished;
    /** The size of the letters that fits, in pixels. */
    private int letter;
    /** The width of the frame, in pixels. */
    private int frameWidth;
    /** The height of the frame, in pixels. */
    private int frameHeight;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;
    /** The width, in pixels. */
    private double width;
    /** The height, in pixels. */
    private double height;
    /** The line of the mountain, in pixels. */
    private double summaryY;
    /** The line of the sentence, in pixels. */
    private double helpY;
    /** The row the keys change. */
    private int focus;

    /**
     * Create the panel.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param game The settings.
     */
    public SetupPanel(Resources resources, TextureStore textures, Fonts fonts, StringTable strings, NewGame game)
    {
        super();
        this.fonts = fonts;
        text = new SetupText(strings);
        icons = new Icons(resources);
        heading = new Label(textures, fonts);
        help = new Label(textures, fonts);
        summary = new Label(textures, fonts);
        this.game = game;
        first = new SetupPage(textures, fonts, game.getFirstColumns());
        all = new SetupPage(textures, fonts, game.getColumns());
        page = first;
        choices = new ButtonRow(textures, fonts, Command.PRESETS);
        choices.setShown(true);
        buttons = new ButtonRow(textures, fonts, Command.SETUP);
        buttons.setShown(true);
    }

    /**
     * Show all the settings.
     */
    public void showAll()
    {
        turn(all);
    }

    /**
     * Show the first settings only.
     */
    public void showFirst()
    {
        turn(first);
    }

    /**
     * Turn to a page.
     * 
     * @param next The page.
     */
    private void turn(SetupPage next)
    {
        page = next;
        // The letters are measured again.
        wished = 0;
    }

    /**
     * Tell whether all the settings are shown.
     * 
     * @return <code>true</code> if they are.
     */
    public boolean isComplete()
    {
        return page == all;
    }

    /**
     * Explain a preset before it is chosen.
     * 
     * @param preset The preset, <code>null</code> to explain the one chosen.
     */
    public void setHint(Preset preset)
    {
        hint = preset;
    }

    /**
     * Show the settings.
     * 
     * @param row The row the keys change, or {@link #PRESETS}.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param size The size of the letters, in pixels.
     * @param frameX The width of the frame, in pixels.
     * @param frameY The height of the frame, in pixels.
     */
    public void show(int row, Command confirmed, int size, int frameX, int frameY)
    {
        focus = row;
        final boolean same = size == wished && frameX == frameWidth && frameY == frameHeight;
        frameWidth = frameX;
        frameHeight = frameY;
        wished = size;
        if (!same)
        {
            letter = size;
        }
        layout(confirmed);
        for (int i = 0; i < TRIES && (width > frameWidth || height > frameHeight) && letter > 1; i++)
        {
            letter = Math.max(1, (int) (letter * Math.min(frameWidth / width, frameHeight / height)));
            layout(confirmed);
        }
    }

    /**
     * Find the button at a point.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    public Command find(double pointX, double pointY)
    {
        final Command preset = choices.find(pointX, pointY);
        return preset == null ? buttons.find(pointX, pointY) : preset;
    }

    /**
     * Light the button at a point, or the one that changes a setting.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @param seconds The time since the last call, in seconds.
     */
    public void light(double pointX, double pointY, double seconds)
    {
        hover.update(getButton(pointX, pointY), pointX, pointY, seconds);
    }

    /**
     * Light no button: the pointer is not there, or not free to press one.
     */
    public void unlight()
    {
        hover.clear();
    }

    /**
     * Find the row at a point.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return The index of the row, {@link #NONE} if there is none.
     */
    public int findRow(double pointX, double pointY)
    {
        return page.findRow(pointX, pointY);
    }

    /**
     * Tell whether a column is on what changes a setting.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels.
     * @return <code>true</code> if it is on a button or on the slider.
     */
    public boolean isControl(int row, double pointX)
    {
        return page.getRows().get(row).isControl(pointX);
    }

    /**
     * Get the steps a press asks.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels, on a button or on the slider.
     * @return -1 or 1 on a button, 0 on the slider.
     */
    public int getSteps(int row, double pointX)
    {
        return page.getRows().get(row).getPart(pointX);
    }

    /**
     * Get the place of a column on a slider.
     * 
     * @param row The index of the row.
     * @param pointX The column, in pixels.
     * @return The place, from 0 to 1.
     */
    public double getShare(int row, double pointX)
    {
        return page.getRows().get(row).getShare(pointX);
    }

    /**
     * Get the setting of a row.
     * 
     * @param row The index of the row.
     * @return The setting.
     */
    public Setting getSetting(int row)
    {
        return page.getRows().get(row).getSetting();
    }

    /**
     * Get the number of rows.
     * 
     * @return The count.
     */
    public int getCount()
    {
        return page.getRows().size();
    }

    /**
     * Draw the panel.
     * 
     * @param commands The frame.
     * @param shapes Draws the shapes.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        shapes.color(VEIL).fillRectangle(commands, 0, 0, (float) frameWidth, (float) frameHeight);
        final double edge = Math.ceil(EDGE * letter);
        shapes.color(Hud.TEXT)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (width + 2 * edge),
                             (float) (height + 2 * edge));
        shapes.color(Hud.PLATE).fillRectangle(commands, (float) x, (float) y, (float) width, (float) height);
        final float left = (float) (x + getSpace());
        heading.draw(commands, left, (float) (y + getSpace()));
        choices.draw(commands, shapes, hover);
        page.draw(commands, shapes, focus, hover);
        if (page == first)
        {
            summary.draw(commands, left, (float) summaryY);
        }
        help.draw(commands, left, (float) helpY);
        buttons.draw(commands, shapes, hover);
    }

    /**
     * Release the textures.
     */
    public void close()
    {
        heading.close();
        help.close();
        summary.close();
        first.close();
        all.close();
        choices.close();
        buttons.close();
    }

    /**
     * Make the pictures and give everything its place.
     * 
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     */
    private void layout(Command confirmed)
    {
        heading.show(List.of(text.get("setup.title")), (int) Math.round(TITLE * letter), Hud.PLATE, Hud.TEXT);
        help.show(List.of(getHelp()), letter, Hud.PLATE, TITLES);
        summary.show(List.of(text.getMountain(game.getMountain())), letter, Hud.PLATE, Hud.TEXT);
        final double space = getSpace();
        page.show(text, letter, space);
        showPresets();
        showButtons(confirmed);
        final double needed = Math.max(getWidth(buttons, space), getWidth(choices, space));
        final double inside = Math.max(Math.max(page.getWidth(), getTexts()), needed);
        width = inside + 2 * space;
        final int button = buttons.getButtons().get(0).getLabel().getHeight();
        final int line = page == first ? summary.getHeight() : 0;
        height = heading.getHeight() + page.getHeight() + line + help.getHeight() + 2 * button + space * SPACES;
        x = Math.floor((frameWidth - width) / 2);
        y = Math.floor((frameHeight - height) / 2);
        final double left = x + space;
        choices.place(left, y + space + heading.getHeight(), x + width, space);
        final double top = choices.getBottom();
        page.place(left, top, space);
        summaryY = top + page.getHeight() + space;
        helpY = summaryY + line;
        buttons.place(left, helpY + help.getHeight(), x + width, space);
    }

    /**
     * Get the sentence about what is in use.
     * 
     * @return The sentence.
     */
    private String getHelp()
    {
        if (focus != PRESETS)
        {
            return text.getHelp(page.getRows().get(focus).getSetting());
        }
        return text.getHelp(hint == null ? game.getPreset() : hint);
    }

    /**
     * Get the room for the longest sentence of the page, so that its size does not change with the pointer.
     * 
     * @return The width, in pixels.
     */
    private double getTexts()
    {
        final List<String> texts = new ArrayList<>(text.getPresetHelps());
        page.getRows().forEach(row -> texts.add(text.getHelp(row.getSetting())));
        return Math.max(summary.getWidth(), Caption.getWidth(fonts, texts, letter));
    }

    /**
     * Get the width of buttons side by side.
     * 
     * @param row The buttons.
     * @param space The space between two buttons, in pixels.
     * @return The width, in pixels.
     */
    private static double getWidth(ButtonRow row, double space)
    {
        double sum = -space;
        for (final Button button : row.getButtons())
        {
            sum += button.isPresent() ? button.getLabel().getWidth() + space : 0;
        }
        return sum;
    }

    /**
     * Show the presets.
     */
    private void showPresets()
    {
        final Preset used = game.getPreset();
        for (final Button button : choices.getButtons())
        {
            final Command command = button.getCommand();
            show(button, command.getKey(), SetupRow.TRACK_COLOR);
            button.setLook(SetupRow.TRACK_COLOR, command.getPreset() == used);
        }
    }

    /**
     * Show the picture and the text of a button.
     * 
     * @param button The button.
     * @param key The key of the text.
     * @param ground The color of its plate.
     */
    private void show(Button button, String key, int ground)
    {
        button.getLabel()
              .show(icons.get(button.getCommand().getKey(), true), List.of(text.get(key)), letter, ground, Hud.TEXT);
    }

    /**
     * Make the buttons.
     * 
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     */
    private void showButtons(Command confirmed)
    {
        for (final Button button : buttons.getButtons())
        {
            final Command command = button.getCommand();
            final boolean asked = command == confirmed;
            final int ground = asked ? WARNING : SetupRow.TRACK_COLOR;
            button.setPresent(switch (command)
            {
                case SETUP_MORE -> page == first;
                case SETUP_FEWER, SETUP_RESET -> page == all;
                default -> true;
            });
            show(button, asked ? "tool.confirm" : command.getKey(), ground);
            button.setLook(ground, command == Command.SETUP_START);
        }
    }

    /**
     * Get what tells the button at a point from the others.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return Its command, or the place of its row counted down or up, <code>null</code> if there is none.
     */
    private Object getButton(double pointX, double pointY)
    {
        final int row = findRow(pointX, pointY);
        if (row == NONE || !isControl(row, pointX) || getSteps(row, pointX) == SetupRow.SLIDER)
        {
            return find(pointX, pointY);
        }
        return Integer.valueOf((row + 1) * getSteps(row, pointX));
    }

    /**
     * Get the space around the columns.
     * 
     * @return The space, in pixels.
     */
    private double getSpace()
    {
        return Math.ceil(SPACE * letter);
    }
}
