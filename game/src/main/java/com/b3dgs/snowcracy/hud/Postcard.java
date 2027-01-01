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
import com.b3dgs.lionengine.resources.ResourceKey;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.events.EventType;
import com.b3dgs.snowcracy.events.Events;
import com.b3dgs.snowcracy.events.Phase;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;

/**
 * What happens to the resort, as a postcard on the map: a picture, what it means and the two answers. It opens by
 * itself on what is new, and folds to a strip of paper with its title. The player folds and unfolds it with a click.
 */
final class Postcard
{
    /** The color of the paper. */
    private static final int PAPER = 0xFFFBF4E2;
    /** The color of the edge of the paper. */
    private static final int EDGE_COLOR = 0xFFC9B98F;
    /** The color of the text. */
    private static final int INK = 0xFF23304A;
    /** The color of the time that is left. */
    private static final int NOTE = 0xFF6A5A36;
    /** The color of what is missing. */
    private static final int MISSING = 0xFFB4281E;
    /** The width of the edge, in letters. */
    private static final double EDGE = 0.12;
    /** The paper around what is on it, in letters. */
    private static final double MARGIN = 0.8;
    /** The width of the picture, in letters. */
    private static final double IMAGE = 16;
    /** The height of the picture, in shares of its width. */
    private static final double RATIO = 0.5625;
    /** The least width of the text, in letters. */
    private static final double LEAST = 24;
    /** The line of the text under the one of the title, in letters. */
    private static final double FIRST = 2.2;
    /** The size of the title, in letters. */
    private static final double LARGE = 1.3;
    /** The part of the space around a text that another one can cover, in letters. */
    private static final double TIGHT = 0.7;
    /** The side of the mark that folds the card, in letters. */
    private static final double MARK = 2;
    /** The corner of the arrow in the mark, in shares of its side. */
    private static final double ARROW_NEAR = 0.3;
    /** The other corner of the arrow. */
    private static final double ARROW_FAR = 0.7;
    /** The numbers of a triangle. */
    private static final int TRIANGLE = 6;

    /** The fonts. */
    private final Fonts fonts;
    /** What is told. */
    private final EventText text;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The picture. */
    private final CardPictures picture;
    /** The title. */
    private final Label title;
    /** The text. */
    private final Label body;
    /** The time that is left. */
    private final Label status;
    /** The title and the time that is left, once folded. */
    private final Label strip;
    /** The two answers. */
    private final List<Button> buttons;
    /** The corners of the arrow. */
    private final float[] arrow = new float[TRIANGLE];
    /** What the card is about, <code>null</code> for nothing. */
    private EventType type;
    /** How far it is. */
    private Phase phase;
    /** What the player chose for it: open or folded, <code>null</code> for nothing. */
    private Boolean wish;
    /** Whether the player can answer. */
    private boolean asking;
    /** Whether it opens without being asked. */
    private boolean fresh;
    /** Whether there is a card or a strip. */
    private boolean shown;
    /** Whether it is the card, and not the strip. */
    private boolean open;
    /** Whether it is over everything, for want of room. */
    private boolean over;
    /** The size of the letters the room was measured for, in pixels. */
    private int letter;
    /** The width of the text with the space around it, in pixels. */
    private double column;
    /** The width of the card, in pixels. */
    private double cardWidth;
    /** The height of the picture and of the text beside it, in pixels. */
    private double top;
    /** The first column, in pixels. */
    private double x;
    /** The first line, in pixels. */
    private double y;

    /**
     * Create the card.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param icons The icons of the buttons.
     */
    Postcard(Resources resources, TextureStore textures, Fonts fonts, StringTable strings, Icons icons)
    {
        super();
        this.fonts = fonts;
        this.icons = icons;
        text = new EventText(strings);
        picture = new CardPictures(resources, textures);
        title = new Label(textures, fonts);
        body = new Label(textures, fonts);
        status = new Label(textures, fonts);
        strip = new Label(textures, fonts);
        buttons = ButtonRow.createButtons(textures, fonts, Command.ANSWERS);
    }

    /**
     * Take what happens, before {@link #setPlace(Room, boolean)}.
     * 
     * @param events What happens.
     * @param size The size of the letters, in pixels.
     */
    void show(Events events, int size)
    {
        if (events.getType() != type || events.getPhase() != phase)
        {
            type = events.getType();
            phase = events.getPhase();
            wish = null;
        }
        if (type != null)
        {
            measure(size);
            asking = events.isAsking();
            fresh = asking || events.isFresh();
            final boolean poor = EventText.isPoor(events);
            final String left = text.getStatus(events);
            title.show(List.of(text.getTitle(events)), (int) Math.round(LARGE * size), PAPER, INK);
            body.show(EventText.cut(fonts, text.getBody(events), size, column), size, PAPER, INK);
            status.show(List.of(left), size, PAPER, poor ? MISSING : NOTE);
            strip.show(List.of(text.getTitle(events) + "  ·  " + left), size, PAPER, INK);
            if (asking)
            {
                // Good news have no answer, and so no text for one.
                showAnswer(buttons.get(0), text.getAct(events), !poor);
                showAnswer(buttons.get(1), text.getLeave(type), true);
            }
        }
    }

    /**
     * Show an answer.
     * 
     * @param button The button.
     * @param answer Its text.
     * @param on Whether it can be given now.
     */
    private void showAnswer(Button button, String answer, boolean on)
    {
        button.getLabel()
              .show(icons.get(button.getCommand().getKey(), on),
                    List.of(answer),
                    letter,
                    Hud.PLATE,
                    on ? Hud.TEXT : Hud.OFF);
        button.setLook(Hud.PLATE, false);
        button.setOn(on);
    }

    /**
     * Measure the room for the longest texts, so that the card has one size for everything that can happen.
     * 
     * @param size The size of the letters, in pixels.
     */
    private void measure(int size)
    {
        if (letter == size)
        {
            return;
        }
        letter = size;
        final double answers = Caption.getWidth(fonts, text.getActs(), size)
                               + Caption.getWidth(fonts, text.getLeaves(), size)
                               + 2 * Label.getIconWidth(size) + Hud.getSpace(size);
        column = Math.max(Caption.getWidth(fonts, text.getLines(), size),
                          Math.max(LEAST * size, answers - IMAGE * size));
        int lines = 1;
        for (final String line : text.getBodies())
        {
            lines = Math.max(lines, EventText.cut(fonts, line, size, column).size());
        }
        cardWidth = Math.ceil((2 * MARGIN + IMAGE) * size + column);
        top = Math.max(IMAGE * RATIO * size, (FIRST - TIGHT) * size + Caption.getHeight(lines, size));
    }

    /**
     * Give the card its place: in the room under the buttons, else over everything when the player opens it.
     * 
     * @param room The room.
     * @param free Whether the player does nothing else that needs the map.
     */
    void setPlace(Room room, boolean free)
    {
        shown = type != null;
        if (shown)
        {
            place(room, free);
            placeAnswers();
        }
    }

    /**
     * Give the card its place.
     * 
     * @param room The room.
     * @param free Whether the player does nothing else that needs the map.
     */
    private void place(Room room, boolean free)
    {
        open = true;
        final boolean fits = room.top + getHeight() <= room.bottom && room.left + cardWidth <= room.right;
        // By itself, it never covers the buttons.
        open = free && (wish == null ? fresh && fits : wish.booleanValue());
        over = open && !fits;
        if (over)
        {
            x = Math.floor(Math.max(0, (room.right - cardWidth) / 2));
            y = Math.floor(Math.max(0, (room.height - getHeight()) / 2));
        }
        else
        {
            x = room.left;
            y = room.top;
        }
        shown = open || room.top + getHeight() <= room.bottom;
        if (open)
        {
            picture.show(new ResourceKey("images/events/" + type.getPicture() + ".png"),
                         (int) Math.round(IMAGE * letter));
        }
    }

    /**
     * Give the answers their places, at the bottom of the card.
     */
    private void placeAnswers()
    {
        double left = x + MARGIN * letter;
        for (final Button button : buttons)
        {
            final Label label = button.getLabel();
            button.setPresent(shown && open && asking);
            button.setPlace(Math.floor(left), Math.floor(y + getHeight() - MARGIN * letter - label.getHeight()),
                            label.getWidth());
            left += label.getWidth() + Hud.getSpace(letter);
        }
    }

    /**
     * Fold the card, or open it.
     */
    void toggle()
    {
        wish = Boolean.valueOf(!open);
    }

    /**
     * Fold the card without an answer.
     */
    void fold()
    {
        wish = Boolean.FALSE;
    }

    /**
     * Tell whether the card is open, and not its strip.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isOpen()
    {
        return shown && open;
    }

    /**
     * Get the line under it.
     * 
     * @return The line, in pixels, 0 when nothing under the buttons is covered.
     */
    double getBottom()
    {
        return shown && !over ? y + getHeight() + Hud.getSpace(letter) : 0;
    }

    /**
     * Get the width of the card or of the strip.
     * 
     * @return The width, in pixels.
     */
    private double getWidth()
    {
        return open ? cardWidth : strip.getWidth() + MARK * letter;
    }

    /**
     * Get the height of the card or of the strip.
     * 
     * @return The height, in pixels.
     */
    private double getHeight()
    {
        final double height;
        if (open)
        {
            final double answers = asking ? buttons.get(0).getLabel().getHeight() + MARGIN * letter : 0;
            height = MARGIN * letter + top + status.getHeight() + answers;
        }
        else
        {
            height = strip.getHeight();
        }
        return Math.ceil(height);
    }

    /**
     * Find what a point asks.
     * 
     * @param pointX The column, in pixels.
     * @param pointY The line, in pixels.
     * @return The command, <code>null</code> if the point is not on the paper.
     */
    Command find(double pointX, double pointY)
    {
        Command found = null;
        final boolean across = pointX >= x && pointX < x + getWidth();
        if (shown && across && pointY >= y && pointY < y + getHeight())
        {
            found = Button.find(buttons, pointX, pointY);
            if (found == null)
            {
                found = Command.EVENT_FOLD;
            }
        }
        return found;
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return Button.isOff(buttons, command);
    }

    /**
     * Draw the card or the strip.
     * 
     * @param commands The frame.
     * @param shapes Draws the paper.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        if (shown)
        {
            final double edge = Math.ceil(EDGE * letter);
            fill(commands, shapes, EDGE_COLOR, edge);
            fill(commands, shapes, PAPER, 0);
            if (open)
            {
                drawCard(commands, shapes, hover);
            }
            else
            {
                strip.draw(commands, (float) x, (float) y);
                hover.draw(commands, shapes, x, y, getWidth(), getHeight());
            }
            drawMark(commands, shapes, hover);
        }
    }

    /**
     * Draw a sheet of paper.
     * 
     * @param commands The frame.
     * @param shapes Draws the paper.
     * @param color The color.
     * @param edge How much larger than the card it is on each side, in pixels.
     */
    private void fill(CommandBuffer commands, Shapes shapes, int color, double edge)
    {
        shapes.color(color)
              .fillRectangle(commands,
                             (float) (x - edge),
                             (float) (y - edge),
                             (float) (getWidth() + 2 * edge),
                             (float) (getHeight() + 2 * edge));
    }

    /**
     * Draw what is on the card.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    private void drawCard(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        final double margin = MARGIN * letter;
        final double left = Math.floor(x + margin);
        final float line = (float) Math.floor(y + margin);
        final double words = Math.floor(x + margin + IMAGE * letter);
        picture.draw(commands, (float) left, line);
        // The space around each text is paper: the next one covers it.
        final double first = Math.floor(y + margin - TIGHT * letter);
        // The words of both start at the same column.
        title.draw(commands, (float) Math.floor(words - (LARGE - 1) * letter), (float) first);
        body.draw(commands, (float) words, (float) Math.floor(first + FIRST * letter));
        status.draw(commands, (float) (left - letter), (float) Math.floor(y + margin + top));
        for (int i = 0; i < buttons.size(); i++)
        {
            if (buttons.get(i).isPresent())
            {
                buttons.get(i).draw(commands, shapes, hover);
            }
        }
    }

    /**
     * Draw the arrow that tells that a click folds the card, or opens it.
     * 
     * @param commands The frame.
     * @param shapes Draws the arrow.
     * @param hover The light under the pointer.
     */
    private void drawMark(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        final double side = MARK * letter;
        final double left = x + getWidth() - side;
        final double line = open ? y : y + (getHeight() - side) / 2;
        final double base = line + side * (open ? ARROW_FAR : ARROW_NEAR);
        final double tip = line + side * (open ? ARROW_NEAR : ARROW_FAR);
        setCorner(0, left + side * ARROW_NEAR, base);
        setCorner(1, left + side * ARROW_FAR, base);
        setCorner(2, left + side / 2, tip);
        shapes.color(INK).fillPolygon(commands, arrow);
        if (open)
        {
            hover.draw(commands, shapes, left, line, side, side);
        }
    }

    /**
     * Place a corner of the arrow.
     * 
     * @param index The number of the corner.
     * @param column The column, in pixels.
     * @param line The line, in pixels.
     */
    private void setCorner(int index, double column, double line)
    {
        arrow[2 * index] = (float) column;
        arrow[2 * index + 1] = (float) line;
    }

    /**
     * Release the textures.
     */
    void close()
    {
        picture.close();
        title.close();
        body.close();
        status.close();
        strip.close();
        buttons.forEach(button -> button.getLabel().close());
    }

    /**
     * The room for the card.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column it does not pass, in pixels.
     * @param bottom The line it does not pass, in pixels.
     * @param height The height of the frame, in pixels.
     */
    record Room(double left, double top, double right, double bottom, int height)
    {
        // Values only.
    }
}
