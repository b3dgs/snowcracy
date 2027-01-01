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
import com.b3dgs.snowcracy.numeric.Maths;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.ResortLink;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.visitors.Party;

/**
 * The buttons of the tools and of the zoom at the right of the frame, the panel under the title of the map, with the
 * choices for what is placed or selected, and the day at the bottom. The pictures are made when something changes, and
 * only drawn at each frame.
 */
public final class Hud // CHECKSTYLE IGNORE LINE: ClassDataAbstraction|ClassFanOut|TrailingComment
{
    /** The color of the plates. */
    static final int PLATE = 0xFF122C5C;
    /** The color of the text of a button that does nothing now. */
    static final int OFF = 0xFF7288B0;
    /** The color of the text. */
    static final int TEXT = 0xFFFFFFFF;
    /** The color of the money in debt. */
    static final int DEBT = 0xFFFF9A8C;
    /** The color of the plate of a button to press again. */
    static final int WARNING = 0xFFB4281E;
    /** The height of the frame for a letter. */
    private static final int LETTERS = 64;
    /** The smallest size of the letters, in pixels. */
    private static final int MIN_LETTER = 13;
    /** The side of a button of the zoom, in letters. */
    static final double ZOOM = 2.2;
    /** The height of a small frame for a letter: it is then under the smallest one, so that the buttons leave room. */
    private static final int SMALL_LETTERS = 40;
    /** The place of the sign to the left among the signs. */
    private static final int LEFT = 0;
    /** The place of the sign to the right among the signs. */
    private static final int RIGHT = 1;
    /** The place of the sign to the ridge among the signs. */
    private static final int RIDGE = 2;
    /** The line under the signs where the day is on the other side, in shares of the frame. */
    private static final double SIGNS = 0.66;
    /** The space between two buttons, in letters. */
    private static final double SPACE = 0.35;

    /** The texts. */
    private final StringTable strings;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The text of the panel. */
    private final PlanningText lines;
    /** The panel. */
    private final Label panel;
    /** The day. */
    private final SeasonPanel day;
    /** The lift or the snow cannons drawn or selected. */
    private final DataCard card;
    /** The price of what is drawn. */
    private final PriceTag tag;
    /** The card of the visitors. */
    private final VisitorCard visitors;
    /** The card of the budget and the one of the staff. */
    private final PageCards pages;
    /** What happens to the resort. */
    private final Postcard postcard;
    /** The buttons of the zoom. */
    private final ZoomBar zoomBar = new ZoomBar();
    /** The signs to the other resorts: at the left, at the right, and over the ridge. */
    private final PanelSign[] posts;
    /** Lights and explains the button under the pointer. */
    private final Tips tips;
    /** The buttons of the tools. */
    private final List<Button> tools;
    /** The buttons for what is drawn or selected. */
    private final ChoiceRows choices;
    /** The volumes. */
    private final SoundPage sound;
    /** The note of the guide. */
    private final GuideNote note;
    /** The width of the frame, in pixels. */
    private int width;
    /** The height of the frame, in pixels. */
    private int height;
    /** Whether what the game does by itself is asked. */
    private boolean rules;
    /** The resort for sale that is shown, <code>null</code> for none. */
    private Sale sale;
    /** The size of the letters, in pixels. */
    private int size = MIN_LETTER;
    /** The first column of the buttons of the tools, in pixels. */
    private double toolsX;
    /** The line under the buttons of the tools, in pixels. */
    private double toolsY;
    /** The top left of the panel. */
    private Corner corner = new Corner(0, 0);

    /**
     * Create the buttons and the panel.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param volumes The volumes.
     * @param exit Whether there is a button that ends the game.
     */
    public Hud(Resources resources,
               TextureStore textures,
               Fonts fonts,
               StringTable strings,
               Volumes volumes,
               boolean exit)
    {
        super();
        this.strings = strings;
        icons = new Icons(resources);
        lines = new PlanningText(strings);
        panel = new Label(textures, fonts);
        day = new SeasonPanel(textures, fonts, strings);
        card = new DataCard(resources, textures, fonts, strings);
        tag = new PriceTag(textures, fonts, strings);
        visitors = new VisitorCard(resources, textures, fonts, strings);
        pages = new PageCards(resources, textures, fonts, strings);
        postcard = new Postcard(resources, textures, fonts, strings, icons);
        posts = new PanelSign[]
        {
            new PanelSign(textures, fonts, -1), new PanelSign(textures, fonts, 1), new PanelSign(textures, fonts, 0)
        };
        tools = ButtonRow.createButtons(textures, fonts, Command.getTools(exit));
        choices = new ChoiceRows(textures, fonts, strings, icons);
        sound = new SoundPage(textures, fonts, strings, icons, volumes);
        note = new GuideNote(textures, fonts, strings, tools, day);
        tips = new Tips(textures, fonts, strings, this::find, this::contains, this::isOff, null);
    }

    /**
     * Set the keys told by the explanations of the buttons.
     * 
     * @param names Gives the name of the key of a button, <code>null</code> for none.
     */
    public void setKeys(Function<Command, String> names)
    {
        tips.setKeys(names);
    }

    /**
     * Get the icons of the buttons.
     * 
     * @return The icons.
     */
    public Icons getIcons()
    {
        return icons;
    }

    /**
     * Get the size of the letters.
     * 
     * @param frameHeight The height of the frame, in pixels.
     * @return The size, in pixels.
     */
    static int getLetter(int frameHeight)
    {
        return Maths.clamp(MIN_LETTER, frameHeight / LETTERS, frameHeight / SMALL_LETTERS);
    }

    /**
     * Get the space between two buttons.
     * 
     * @param letter The size of the letters, in pixels.
     * @return The space, in pixels.
     */
    static double getSpace(int letter)
    {
        return Math.ceil(SPACE * letter);
    }

    /**
     * Take the size of the frame, before {@link #show(Planning, Season, Command, String)}.
     * 
     * @param frameWidth The width of the frame, in pixels.
     * @param frameHeight The height of the frame, in pixels.
     * @param x The first column of the panel, in pixels.
     * @param y The first line of the panel, in pixels.
     */
    public void setPlace(int frameWidth, int frameHeight, double x, double y)
    {
        width = frameWidth;
        height = frameHeight;
        size = getLetter(frameHeight);
        corner = new Corner(x, y);
        day.setDisplay(frameHeight);
        tag.setFrame(frameWidth, frameHeight);
        note.setFrame(frameWidth, frameHeight, size);
        tips.setFrame(frameWidth, frameHeight, size);
    }

    /**
     * Get the size of the letters.
     * 
     * @return The size, in pixels.
     */
    public int getLetter()
    {
        return size;
    }

    /**
     * Give the place of the day, before {@link #show(Planning, Season, Command, String)}.
     * 
     * @param edge The column of its edge, in pixels.
     * @param right Whether this column is its right edge.
     * @param legend The first line of the legend of the map, in pixels.
     * @param map The line under the map, in pixels.
     */
    public void setDayPlace(double edge, boolean right, double legend, double map)
    {
        day.setPlace(new SeasonPanel.Place(edge, right, legend, map));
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
     * Tell how the map can be looked at.
     * 
     * @param nearer Whether it can be looked at closer.
     * @param away Whether it can be looked at from farther.
     */
    public void setZoom(boolean nearer, boolean away)
    {
        if (zoomBar.setZoom(nearer, away))
        {
            tips.refresh();
        }
    }

    /**
     * Show what the player is doing, and the day.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     */
    public void show(Planning planning, Season season, Command confirmed, String warning)
    {
        for (final Button button : tools)
        {
            final Command command = button.getCommand();
            final boolean asked = command == confirmed;
            final int ground = asked ? WARNING : PLATE;
            final boolean on = isOn(command, planning, season);
            final String key = command.getKey();
            button.getLabel()
                  .show(icons.get(key, on),
                        List.of(strings.get(asked ? getQuestion(command) : key)),
                        size,
                        ground,
                        on ? TEXT : OFF);
            button.setOn(on);
            button.setLook(ground, command.getTool() == planning.getTool() && planning.getTool() != Tool.SELECT);
        }
        place(tools);
        day.setTools(width, toolsX - getSpace(), toolsY);
        day.show(season, planning.getEditor().getResort(), size);
        final double limit = placeZoom();
        final boolean idle = isIdle(planning);
        note.setDrawing(planning.getTool() != Tool.SELECT);
        if (pages.isEnding(season))
        {
            askCard(Command.STAMPS);
        }
        showPanel(planning, season, confirmed, warning, limit);
        postcard.show(season.getEvents(), size);
        postcard.setPlace(new Postcard.Room(corner.x(),
                                            sound.getBottom(),
                                            toolsX - getSpace(),
                                            day.getTop() - getSpace(),
                                            height),
                          idle);
        card.show(planning, season.getBudget().getPrices(), size);
        tag.show(planning, season, size);
        // The buttons of the zoom stay at its right.
        card.setPlace(corner.x(),
                      Math.max(sound.getBottom(), postcard.getBottom()),
                      width - (1 + ZOOM) * size - 2 * getSpace(),
                      toolsY + getSpace());
        card.fit(height, toolsX - getSpace());
        placeSigns();
        tips.show(season, planning.getSelection() != null);
    }

    /**
     * Tell whether nothing is drawn nor selected.
     * 
     * @param planning What the player is doing.
     * @return <code>true</code> if the panel shows a page.
     */
    private static boolean isIdle(Planning planning)
    {
        return planning.getTool() == Tool.SELECT && planning.getSelection() == null;
    }

    /**
     * Show the panel and the buttons under it.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     * @param limit The column that the buttons do not pass, in pixels.
     */
    private void showPanel(Planning planning, Season season, Command confirmed, String warning, double limit)
    {
        final boolean idle = isIdle(planning);
        final Page page = getPage();
        final List<String> text = idle ? getLines(planning, season, warning)
                                       : lines.getLines(planning, season, page, warning);
        panel.show(text, size, PLATE, TEXT);
        if (idle)
        {
            showPageCard(season, planning.getEditor().getResort());
        }
        // The buttons of a page stay beside its card, never under it.
        final double right = idle && pages.isShown() ? Math.min(limit, pages.getLeft() - getSpace()) : limit;
        choices.setPlace(corner.x(), corner.y() + panel.getHeight() + getSpace(), right, getSpace());
        choices.show(planning, season, page, size);
        choices.setStaffPages(pages.canTurn(-1), pages.canTurn(1));
        if (idle && page == Page.SALE)
        {
            choices.showSale(sale.getWays(), sale.getOpen(), confirmed);
        }
        else if (idle)
        {
            showEnd(planning, season, page);
        }
        sound.show(idle && page == Page.SOUND, size);
        sound.place(corner.x(), choices.getBottom(), limit, getSpace());
    }

    /**
     * Get the lines of the page shown while nothing is drawn nor selected.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param warning The key of a warning to show first, <code>null</code> for none.
     * @return The lines.
     */
    private List<String> getLines(Planning planning, Season season, String warning)
    {
        return switch (getPage())
        {
            case SOUND -> sound.getLines();
            case SALE -> sale.getLines(strings);
            default -> lines.getLines(planning, season, getPage(), warning);
        };
    }

    /**
     * Show the last buttons of the page of the resort, and those of the booklet of stamps and of the ski school: the
     * link with the first resort if there is something to ask, and the others once there is a lift.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param page The page.
     */
    private void showEnd(Planning planning, Season season, Page page)
    {
        final ResortLink link = page == Page.RESORT ? season.getLink() : null;
        if (link != null && link.isOffered())
        {
            choices.showLink(link.isPossible(), link.isPlanned());
        }
        final boolean started = page == Page.RESORT && !planning.getEditor().getResort().lifts().isEmpty();
        if (started || page == Page.STAMPS || page == Page.SCHOOL)
        {
            choices.showBooklet(season, page);
        }
    }

    /**
     * Take whether the note of the guide tells the player what to do, before the panel is shown.
     * 
     * @param told Whether it tells something.
     * @param helped Whether the player wants to be guided.
     */
    public void setGuided(boolean told, boolean helped)
    {
        lines.setGuided(told);
        choices.setGuided(helped);
    }

    /**
     * Get the note of the guide.
     * 
     * @return The note.
     */
    public GuideNote getNote()
    {
        return note;
    }

    /**
     * Tell whether nothing but the note of the guide can be over a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if the map is seen there.
     */
    public boolean isFree(double x, double y)
    {
        final boolean within = x >= 0 && x < width && y >= 0 && y < height;
        return within && !isUnder(x, y) && !card.contains(x, y);
    }

    /**
     * Show the ways to the resorts beside the one shown.
     * 
     * @param left The way at the left, <code>null</code> without one.
     * @param right The way at the right, <code>null</code> without one.
     * @param across The way over the ridge, <code>null</code> without one.
     */
    public void showWays(PanelWay left, PanelWay right, PanelWay across)
    {
        posts[LEFT].show(left, size);
        posts[RIGHT].show(right, size);
        posts[RIDGE].show(across, size);
        placeSigns();
    }

    /**
     * Place the signs at the edges of the map, over the day on its side, and beside the tools for the one of the ridge.
     */
    private void placeSigns()
    {
        final double space = getSpace();
        final PanelSign leftSign = posts[LEFT];
        final PanelSign rightSign = posts[RIGHT];
        final PanelSign ridgeSign = posts[RIDGE];
        final double line = (day.isRight() ? SIGNS * height : day.getTop()) - space;
        leftSign.setPlace(corner.x(), line - leftSign.getHeight());
        // The ridge is at the top of the map.
        ridgeSign.setPlace(toolsX - ridgeSign.getWidth() - space, size);
        final double limit = day.isRight() ? day.getTop() : height;
        final double under = Math.max(line - rightSign.getHeight(), Math.max(toolsY, zoomBar.getBottom()) + space);
        if (under + rightSign.getHeight() + space <= limit)
        {
            rightSign.setPlace((double) width - size, under);
        }
        else
        {
            // Beside the tools, on the line of the other sign: the town is under it.
            rightSign.setPlace(Math.min(toolsX, zoomBar.getLeft()) - space,
                               Math.min(line, limit - space) - rightSign.getHeight());
        }
    }

    /**
     * Tell whether a sign is shown: what the player does and the cards come first.
     * 
     * @param sign The sign.
     * @return <code>true</code> if it is.
     */
    private boolean isShown(PanelSign sign)
    {
        final boolean free;
        if (sign == posts[LEFT])
        {
            free = Math.max(sound.getBottom(), postcard.getBottom()) <= sign.getTop();
        }
        else if (sign == posts[RIDGE])
        {
            // The rows of buttons start under this sign, but a wide panel can reach it.
            free = corner.x() + panel.getWidth() <= sign.getLeft() || corner.y() >= sign.getTop() + sign.getHeight();
        }
        else
        {
            free = !card.isShown() && !visitors.isShown() && !pages.isShown();
        }
        return free && sign.isShown();
    }

    /**
     * Find the sign at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    private Command findSign(double x, double y)
    {
        Command found = null;
        for (int i = 0; i < posts.length && found == null; i++)
        {
            found = isShown(posts[i]) ? posts[i].find(x, y) : null;
        }
        return found;
    }

    /**
     * Show the card of the visitors, under the one of what is placed, which comes first.
     * 
     * @param season The days.
     * @param shown Whether it is asked.
     * @param followed The party that is followed, <code>null</code> for all the visitors.
     */
    public void showVisitors(Season season, boolean shown, Party followed)
    {
        if (!card.isShown() && (shown || followed != null))
        {
            visitors.show(season, followed, size);
            visitors.setPlace(width - (1 + ZOOM) * size - 2 * getSpace(),
                              toolsY + getSpace(),
                              toolsX - getSpace(),
                              height);
        }
        else
        {
            visitors.hide();
        }
    }

    /**
     * Take the resort for sale that is shown, before the panel is.
     * 
     * @param offer The resort, <code>null</code> for none.
     */
    public void setSale(Sale offer)
    {
        sale = offer;
    }

    /**
     * Ask for the card of the budget, of the staff, of the road, of the stamps or of the ski school, in the place of
     * the other pages, or for none.
     * 
     * @param command The command of its button, <code>null</code> for no card.
     */
    public void askCard(Command command)
    {
        askRules(false);
        pages.ask(Page.of(command));
    }

    /**
     * Ask for what the game does by itself, in the place of the budget, or no longer.
     * 
     * @param asked Whether it is asked.
     */
    public void askRules(boolean asked)
    {
        pages.ask(null);
        rules = asked;
        sound.ask(false);
    }

    /**
     * Ask for the volumes, in the place of the budget and of the rules, or no longer.
     * 
     * @param asked Whether they are asked.
     */
    public void askSound(boolean asked)
    {
        askRules(false);
        sound.ask(asked);
    }

    /**
     * Fold the card of what happens, or open it.
     */
    public void foldEvent()
    {
        postcard.toggle();
    }

    /**
     * Tell whether the panel is about something when nothing is drawn nor selected.
     * 
     * @param page What it can be about.
     * @return <code>true</code> if it is.
     */
    public boolean isAsked(Page page)
    {
        return getPage() == page;
    }

    /**
     * Get what the panel is about when nothing is drawn nor selected.
     * 
     * @return The page.
     */
    private Page getPage()
    {
        final Page usual = sale == null ? Page.RESORT : Page.SALE;
        final Page other = pages.getAsked() == null ? usual : pages.getAsked();
        final Page asked = sound.isAsked() ? Page.SOUND : other;
        return rules ? Page.RULES : asked;
    }

    /**
     * Show the card of the budget or of the staff if it is asked, unless there is another card, which comes first.
     * 
     * @param season The days.
     * @param plan What is planned.
     */
    public void showPageCard(Season season, Resort plan)
    {
        if (card.isShown() || visitors.isShown())
        {
            pages.hide();
        }
        else
        {
            pages.show(season, plan, size);
            pages.setPlace(width - (1 + ZOOM) * size - 2 * getSpace(),
                           toolsY + getSpace(),
                           toolsX - getSpace(),
                           height,
                           corner.x() + panel.getWidth());
        }
    }

    /**
     * Show other people on the card of the staff.
     * 
     * @param count The pages to turn, negative for the ones before.
     */
    public void turnStaff(int count)
    {
        pages.turn(count);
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
        // The note is over all the rest.
        return note.contains(x, y) ? note.find(x, y) : findUnder(x, y);
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    private boolean isOff(Command command)
    {
        final boolean fixed = Button.isOff(tools, command) || zoomBar.isOff(command) || postcard.isOff(command);
        return fixed || choices.isOff(command) || sound.isOff(command);
    }

    /**
     * Find the button at a point, without the note of the guide.
     * 
     * @param x The column.
     * @param y The line.
     * @return What it asks, <code>null</code> without button.
     */
    private Command findUnder(double x, double y)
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
            found = choices.find(x, y);
        }
        if (found == null)
        {
            found = sound.find(x, y);
        }
        return found == null ? findSign(x, y) : found;
    }

    /**
     * Follow the pointer: the card goes away from it, and the price stays beside it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    public void move(double x, double y)
    {
        final double before = card.getX();
        card.avoid(x, y);
        if (Double.compare(before, card.getX()) != 0)
        {
            note.place(this);
        }
        tag.move(x, y);
        note.point(x, y);
    }

    /**
     * Light the button under the pointer.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @param seconds The time since the last call, in seconds.
     */
    public void light(double x, double y, double seconds)
    {
        tips.update(find(x, y), x, y, seconds);
    }

    /**
     * Light no button: the pointer is not there, or not free to press one.
     */
    public void unlight()
    {
        tips.clear();
    }

    /**
     * Tell whether a point is on a button, a panel or the note of the guide.
     * 
     * @param x The column.
     * @param y The line.
     * @return <code>true</code> if the map must not take the click.
     */
    public boolean contains(double x, double y)
    {
        return note.contains(x, y) || isUnder(x, y);
    }

    /**
     * Tell whether a point is on the panel or on a button.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    private boolean isUnder(double x, double y)
    {
        final boolean inPanel = x >= corner.x() && x < corner.x() + panel.getWidth()
                                && y >= corner.y() && y < corner.y() + panel.getHeight();
        final boolean inCard = visitors.contains(x, y) || pages.contains(x, y);
        return inPanel || inCard || day.contains(x, y) || findUnder(x, y) != null;
    }

    /**
     * Tell whether a point is on the card of the budget or of the staff.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isOnBudget(double x, double y)
    {
        return pages.contains(x, y);
    }

    /**
     * Tell whether a point is on the day.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isOnDay(double x, double y)
    {
        return day.contains(x, y);
    }

    /**
     * Draw the buttons and the panel.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     */
    public void draw(CommandBuffer commands, Shapes shapes)
    {
        final Hover hover = tips.getHover();
        draw(tools, commands, shapes, hover);
        day.draw(commands, shapes, hover);
        zoomBar.draw(commands, shapes, hover);
        for (int i = 0; i < posts.length; i++)
        {
            if (isShown(posts[i]))
            {
                posts[i].draw(commands, shapes, hover);
            }
        }
        panel.draw(commands, (float) corner.x(), (float) corner.y());
        choices.draw(commands, shapes, hover);
        sound.draw(commands, shapes, hover);
        card.draw(commands, shapes);
        visitors.draw(commands, shapes);
        pages.draw(commands, shapes);
        postcard.draw(commands, shapes, hover);
        note.draw(commands, shapes, hover);
        tag.draw(commands, shapes);
        tips.draw(commands, shapes);
    }

    /**
     * Release the textures.
     */
    public void close()
    {
        panel.close();
        day.close();
        tools.forEach(button -> button.getLabel().close());
        choices.close();
        sound.close();
        card.close();
        tag.close();
        visitors.close();
        pages.close();
        postcard.close();
        note.close();
        tips.close();
        for (final PanelSign sign : posts)
        {
            sign.close();
        }
    }

    /**
     * Place the buttons of the tools, all as wide as the widest one.
     * 
     * @param buttons The buttons.
     */
    private void place(List<Button> buttons)
    {
        final double top = Button.getTop(buttons, size, height);
        final double gap = Button.getGap(buttons, top, getSpace(), height);
        toolsX = Button.stack(buttons, width, size, top, gap);
        toolsY = Button.getBottom(buttons, top, gap);
    }

    /**
     * Place the buttons of the zoom under those of the tools, or beside them where the frame or the day leaves no room.
     * 
     * @return The column that the buttons under the panel do not pass, in pixels.
     */
    private double placeZoom()
    {
        final double space = getSpace();
        final double needed = 2 * (ZOOM * size + space);
        final boolean under = toolsY + needed <= (day.isRight() ? day.getTop() : height);
        final double right = under ? (double) width - size : toolsX - space;
        zoomBar.setPlace(right, under ? toolsY + space : size, ZOOM * size, space);
        return under ? toolsX - size : right - ZOOM * size - size;
    }

    /**
     * Get the space between two buttons.
     * 
     * @return The space, in pixels.
     */
    private double getSpace()
    {
        return getSpace(size);
    }

    /**
     * Get the key of the text of a button to press again.
     * 
     * @param command What it asks.
     * @return The key.
     */
    static String getQuestion(Command command)
    {
        return command == Command.EXIT ? "tool.exit_confirm" : "tool.confirm";
    }

    /**
     * Tell whether a button does something now.
     * 
     * @param command What it asks.
     * @param planning What the player is doing.
     * @param season The days.
     * @return <code>true</code> if it does.
     */
    private static boolean isOn(Command command, Planning planning, Season season)
    {
        return switch (command)
        {
            case REMOVE -> SeasonText.isRemovable(season, planning.getSelection());
            case UNDO -> planning.getEditor().isUndoable();
            default -> true;
        };
    }

    /**
     * Draw buttons.
     * 
     * @param buttons The buttons.
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    private static void draw(List<Button> buttons, CommandBuffer commands, Shapes shapes, Hover hover)
    {
        for (int i = 0; i < buttons.size(); i++)
        {
            buttons.get(i).draw(commands, shapes, hover);
        }
    }

    /**
     * A place in the frame.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     */
    private record Corner(double x, double y)
    {
        // Values only.
    }
}
