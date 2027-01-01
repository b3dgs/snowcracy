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
import java.util.Set;

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Order;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.CannonLine;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.Season;

/**
 * The buttons under the panel, for what is drawn or selected: the levels of a run, the types of a lift, the models and
 * the modes of snow cannons.
 */
final class ChoiceRows
{
    /** The color of the text on the yellow button of the ski routes. */
    private static final int ROUTE_TEXT = 0xFF161616;

    /** The texts. */
    private final StringTable strings;
    /** The icons of the buttons. */
    private final Icons icons;
    /** The buttons of the levels. */
    private final ButtonRow levels;
    /** The buttons of the types of lifts. */
    private final ButtonRow types;
    /** The buttons of the snow cannons. */
    private final ButtonRow cannons;
    /** The buttons of what the player asks of a lift or of a run. */
    private final ButtonRow orders;
    /** The buttons of what the game does by itself. */
    private final ButtonRow automations;
    /** The buttons of the money. */
    private final ButtonRow money;
    /** The buttons of the staff. */
    private final ButtonRow people;
    /** The buttons of the road. */
    private final ButtonRow roads;
    /** What buys or merges the resort shown. */
    private final ButtonRow sales;
    /** What links the resort shown to the first one. */
    private final ButtonRow links;
    /** The booklet of stamps, and a new game once this one is lost. */
    private final ButtonRow booklet;
    /** All of them. */
    private final List<ButtonRow> rows;
    /** Their place. */
    private Place place;
    /** The size of the letters, in pixels. */
    private int size;
    /** The line under the buttons shown, in pixels. */
    private double bottom;
    /** Whether the guide helps the player. */
    private boolean guided;

    /**
     * Create the buttons.
     * 
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param icons The icons of the buttons.
     */
    ChoiceRows(TextureStore textures, Fonts fonts, StringTable strings, Icons icons)
    {
        super();
        this.strings = strings;
        this.icons = icons;
        levels = new ButtonRow(textures, fonts, Command.LEVELS);
        types = new ButtonRow(textures, fonts, Command.TYPES);
        cannons = new ButtonRow(textures, fonts, Command.SNOW);
        orders = new ButtonRow(textures, fonts, Command.ORDERS);
        automations = new ButtonRow(textures, fonts, Command.AUTOMATIONS);
        money = new ButtonRow(textures, fonts, Command.MONEY);
        people = new ButtonRow(textures, fonts, Command.PEOPLE);
        roads = new ButtonRow(textures, fonts, Command.ROADS);
        sales = new ButtonRow(textures, fonts, Command.SALES);
        links = new ButtonRow(textures, fonts, Command.LINKS);
        booklet = new ButtonRow(textures, fonts, Command.BOOKLET);
        rows = List.of(levels, types, cannons, orders, automations, money, people, roads, sales, links, booklet);
    }

    /**
     * Give the place of the buttons, before {@link #show(Planning, Season, Page, int)}.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    void setPlace(double left, double top, double right, double space)
    {
        place = new Place(left, top, right, space);
        bottom = top;
    }

    /**
     * Show the buttons of what is drawn or selected, else those of the page.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param page What is shown when nothing is drawn nor selected.
     * @param letters The size of the letters, in pixels.
     */
    void show(Planning planning, Season season, Page page, int letters)
    {
        size = letters;
        showLevels(planning, season);
        showTypes(planning, season);
        showCannons(planning, season);
        showOrders(planning, season);
        final boolean free = PlanningText.isIdle(planning);
        showPage(automations, free && page == Page.RULES, season);
        showPage(money, free && page == Page.MONEY, season);
        showPage(people, free && page == Page.STAFF, season);
        showRoads(free && page == Page.ACCESS, season);
        sales.setShown(false);
        links.setShown(false);
        booklet.setShown(false);
    }

    /**
     * Show the buttons of a resort for sale, under the other rows.
     * 
     * @param ways How it can be taken, now or later.
     * @param open What the player can do now.
     * @param confirmed The button pressed once, which must be confirmed, <code>null</code> for none.
     */
    void showSale(Set<Command> ways, Set<Command> open, Command confirmed)
    {
        sales.setShown(true);
        for (final Button button : sales.getButtons())
        {
            final Command command = button.getCommand();
            button.setPresent(ways.contains(command));
            final boolean on = open.contains(command);
            final boolean asked = command == confirmed;
            final int ground = asked ? Hud.WARNING : Hud.PLATE;
            final String key = command.getKey();
            show(button, on, asked ? key + "_confirm" : key, ground);
        }
        placeRow(sales);
    }

    /**
     * Show the last buttons of the page of the resort, and those of the booklet of stamps and of the ski school: the
     * link with the first resort if there is something to ask, and the others once there is a lift.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     * @param page The page.
     */
    void showEnd(Planning planning, Season season, Page page)
    {
        final boolean linked = page == Page.RESORT && season.getLink() != null && season.getLink().isOffered();
        if (linked)
        {
            showLink(season.getLink().isPossible(), season.getLink().isPlanned());
        }
        final boolean started = page == Page.RESORT && !planning.getEditor().getResort().lifts().isEmpty();
        if (started || page == Page.STAMPS || page == Page.SCHOOL)
        {
            showBooklet(season, page);
        }
    }

    /**
     * Show the button of the link with the first resort, under the other rows.
     * 
     * @param on Whether it can be pressed.
     * @param planned Whether it gives the link up.
     */
    private void showLink(boolean on, boolean planned)
    {
        links.setShown(true);
        links.getButtons().forEach(button -> show(button, on, planned ? "link.cancel" : "link.build", Hud.PLATE));
        placeRow(links);
    }

    /**
     * Show the button of the booklet, with a frame while a stamp is new, the one of the ski school, and the one of a
     * new game once this one is lost, under the other rows. The page of one of them has its button alone.
     * 
     * @param season The days.
     * @param page The page.
     */
    private void showBooklet(Season season, Page page)
    {
        booklet.setShown(true);
        final boolean lost = season.getBudget().isLost();
        final boolean fresh = !lost && season.getGoals().getNew(season.getDate().number()) != null;
        for (final Button button : booklet.getButtons())
        {
            final Command command = button.getCommand();
            button.setPresent(switch (command)
            {
                case STAMPS -> page != Page.SCHOOL;
                case SCHOOL -> page != Page.STAMPS && !lost;
                default -> lost;
            });
            show(button, Hud.PLATE, true);
            button.setLook(Hud.PLATE, command == Command.NEW || command == Command.STAMPS && fresh);
        }
        placeRow(booklet);
    }

    /**
     * Show a button that asks for something once.
     * 
     * @param button The button.
     * @param on Whether it can be pressed.
     * @param text The key of its text.
     * @param ground The color of its plate.
     */
    private void show(Button button, boolean on, String text, int ground)
    {
        button.setOn(on);
        button.getLabel()
              .show(icons.get(button.getCommand().getKey(), on),
                    List.of(strings.get(text)),
                    size,
                    ground,
                    on ? Hud.TEXT : Hud.OFF);
        button.setLook(ground, false);
    }

    /**
     * Set whether the guide helps the player, for its box.
     * 
     * @param helped <code>true</code> if it does.
     */
    void setGuided(boolean helped)
    {
        guided = helped;
    }

    /**
     * Tell which people the list can show next, once the row of the staff is shown.
     * 
     * @param before Whether there are people before those of the list.
     * @param after Whether there are people after them.
     */
    void setStaffPages(boolean before, boolean after)
    {
        for (final Button button : people.getButtons())
        {
            final Command command = button.getCommand();
            if (command == Command.STAFF_BEFORE || command == Command.STAFF_NEXT)
            {
                show(button, Hud.PLATE, command == Command.STAFF_BEFORE ? before : after);
            }
        }
    }

    /**
     * Get the line under the buttons and their space.
     * 
     * @return The line, in pixels.
     */
    double getBottom()
    {
        return bottom;
    }

    /**
     * Find the button at a point.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return What it asks, <code>null</code> if there is none.
     */
    Command find(double x, double y)
    {
        Command found = null;
        for (final ButtonRow row : rows)
        {
            found = found == null ? row.find(x, y) : found;
        }
        return found;
    }

    /**
     * Tell whether a point is on a button or in the space beside it.
     * 
     * @param x The column, in pixels.
     * @param y The line, in pixels.
     * @return <code>true</code> if it is.
     */
    boolean isNear(double x, double y)
    {
        return rows.stream().anyMatch(row -> row.isNear(x, y));
    }

    /**
     * Tell whether a button is there and does nothing now.
     * 
     * @param command Its command.
     * @return <code>true</code> if so.
     */
    boolean isOff(Command command)
    {
        return rows.stream().anyMatch(row -> row.isOff(command));
    }

    /**
     * Draw the buttons.
     * 
     * @param commands The frame.
     * @param shapes Draws the plates.
     * @param hover The light under the pointer.
     */
    void draw(CommandBuffer commands, Shapes shapes, Hover hover)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            rows.get(i).draw(commands, shapes, hover);
        }
    }

    /**
     * Release the textures.
     */
    void close()
    {
        rows.forEach(ButtonRow::close);
    }

    /**
     * Show what the player can ask of the selected lift or run.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showOrders(Planning planning, Season season)
    {
        final Orders asked = season.getOperation().getOrders();
        final boolean built = SeasonText.isBuilt(season, planning.getSelection());
        final Lift lift = built ? planning.getSelectedLift() : null;
        final Run run = built ? planning.getSelectedRun() : null;
        boolean there = false;
        for (final Button button : orders.getButtons())
        {
            if (lift != null)
            {
                showOrder(button, asked, planning.getEditor().getResort(), lift);
            }
            else if (run != null)
            {
                showOrder(button, asked, run);
            }
            else
            {
                button.setPresent(false);
            }
            if (button.getCommand() == Command.BLAST_FIRE)
            {
                showFire(button, planning, season);
            }
            there |= built && button.isPresent();
        }
        orders.setShown(there);
        if (there)
        {
            placeRow(orders);
        }
    }

    /**
     * Show the button that has the selected blasting line drop its charges: in winter, once the line is built.
     * 
     * @param button The button.
     * @param planning What the player is doing.
     * @param season The season.
     */
    private void showFire(Button button, Planning planning, Season season)
    {
        if (BlastTool.getSelected(planning) != null)
        {
            final int index = planning.getSelection().index();
            button.setPresent(!season.getBlasts().isRemovable(index));
            show(button, Hud.PLATE, season.getBlasts().isReady(index));
            button.setLook(Hud.PLATE, false);
        }
    }

    /**
     * Show what the player can ask of a lift.
     * 
     * @param button The button.
     * @param asked What the player asks.
     * @param resort The resort.
     * @param lift The lift.
     */
    private void showOrder(Button button, Orders asked, Resort resort, Lift lift)
    {
        final Command command = button.getCommand();
        if (command == Command.OVERHAULED)
        {
            button.setPresent(!asked.isAutomatic(Automation.OVERHAUL));
            showBox(button, asked.isOverhauled(resort, lift));
        }
        else
        {
            // A lift cannot open early: the wind and the snow under it are not for the player to judge.
            button.setPresent(command.getOrder() != null && command != Command.ORDER_OPEN);
            showOrder(button, asked.getLift(resort, lift));
        }
    }

    /**
     * Show what the player can ask of a run.
     * 
     * @param button The button.
     * @param asked What the player asks.
     * @param run The run.
     */
    private void showOrder(Button button, Orders asked, Run run)
    {
        if (button.getCommand() == Command.GROOMED)
        {
            button.setPresent(!asked.isAutomatic(Automation.GROOMING) && !run.grade().isRoute());
            showBox(button, asked.isGroomed(run));
        }
        else
        {
            final Order order = button.getCommand().getOrder();
            button.setPresent(order != null && (order != Order.OPEN || !asked.isAutomatic(Automation.OPENING)));
            showOrder(button, asked.getRun(run));
        }
    }

    /**
     * Show an order.
     * 
     * @param button The button.
     * @param used The order that is followed.
     */
    private void showOrder(Button button, Order used)
    {
        if (button.isPresent())
        {
            show(button, Hud.PLATE, true);
            button.setLook(Hud.PLATE, button.getCommand().getOrder() == used);
        }
    }

    /**
     * Show the buttons of a page.
     * 
     * @param row The buttons.
     * @param there Whether the page is shown.
     * @param season The days.
     */
    private void showPage(ButtonRow row, boolean there, Season season)
    {
        row.setShown(there);
        if (there)
        {
            final Orders asked = season.getOperation().getOrders();
            final Budget budget = season.getBudget();
            for (final Button button : row.getButtons())
            {
                final Command command = button.getCommand();
                switch (command)
                {
                    case CHEAPER, DEARER ->
                    {
                        button.setPresent(!asked.isAutomatic(Automation.PRICE));
                        show(button, Hud.PLATE, true);
                    }
                    case PAY_LESS, PAY_MORE ->
                    {
                        button.setPresent(!asked.isAutomatic(Automation.HIRING));
                        show(button, Hud.PLATE, isPayable(command, season));
                    }
                    case STAFF_BEFORE, STAFF_NEXT -> show(button, Hud.PLATE, false);
                    case GUIDE -> showBox(button, guided);
                    case SHUTTLES_LESS, SHUTTLES_MORE -> showRoad(button, season);
                    case BORROW, REPAY -> show(button, Hud.PLATE, isLendable(command, budget));
                    default -> showBox(button, asked.isAutomatic(command.getAutomation()));
                }
                button.setLook(Hud.PLATE, false);
            }
            placeRow(row);
        }
    }

    /**
     * Show the buttons of the road.
     * 
     * @param there Whether they are shown.
     * @param season The days.
     */
    private void showRoads(boolean there, Season season)
    {
        roads.setShown(there);
        if (there)
        {
            roads.getButtons().forEach(button -> showRoad(button, season));
            placeRow(roads);
        }
    }

    /**
     * Show a button of the road.
     * 
     * @param button The button.
     * @param season The days.
     */
    private void showRoad(Button button, Season season)
    {
        final Command command = button.getCommand();
        final boolean automatic = season.getOperation().getOrders().isAutomatic(Automation.SHUTTLES);
        if (command == Command.SHUTTLES)
        {
            showBox(button, automatic);
        }
        else
        {
            button.setPresent(!automatic || command != Command.SHUTTLES_LESS && command != Command.SHUTTLES_MORE);
            show(button, Hud.PLATE, RoadText.canChange(command, season));
            button.setLook(Hud.PLATE, false);
        }
    }

    /**
     * Tell whether money can be borrowed or paid back.
     * 
     * @param command The command of the button.
     * @param budget The money.
     * @return <code>true</code> if it can.
     */
    private static boolean isLendable(Command command, Budget budget)
    {
        return command == Command.BORROW ? budget.getTreasury().canBorrow() : budget.getTreasury().canRepay();
    }

    /**
     * Tell whether the pay of the people hired can go lower or higher.
     * 
     * @param command The way it goes.
     * @param season The days.
     * @return <code>true</code> if it can.
     */
    private static boolean isPayable(Command command, Season season)
    {
        return command == Command.PAY_LESS ? season.getStaff().canLower() : season.getStaff().canRaise();
    }

    /**
     * Show a button that is a box to tick.
     * 
     * @param button The button.
     * @param ticked Whether it is ticked.
     */
    private void showBox(Button button, boolean ticked)
    {
        button.getLabel()
              .show(icons.get(Icons.getBox(ticked), true),
                    List.of(strings.get(button.getCommand().getKey())),
                    size,
                    Hud.PLATE,
                    Hud.TEXT);
        button.setLook(Hud.PLATE, false);
    }

    /**
     * Show the models and the modes of snow cannons when they can be given.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showCannons(Planning planning, Season season)
    {
        final CannonLine selected = planning.getSelectedCannons();
        final boolean drawn = planning.getTool() == Tool.CANNONS;
        cannons.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final boolean replaceable = drawn || SeasonText.isRemovable(season, planning.getSelection());
            if (drawn)
            {
                showCannons(planning.getWishedCannon(), planning.getWishedMode(), replaceable);
            }
            else
            {
                showCannons(selected.type(), selected.mode(), replaceable);
            }
            placeRow(cannons);
        }
    }

    /**
     * Show the models and the modes of snow cannons.
     * 
     * @param type The model used.
     * @param mode The mode used.
     * @param replaceable Whether another model can be given.
     */
    private void showCannons(CannonType type, CannonMode mode, boolean replaceable)
    {
        for (final Button button : cannons.getButtons())
        {
            final Command command = button.getCommand();
            final boolean model = command.getCannonType() != null;
            show(button, Hud.PLATE, !model || replaceable);
            button.setLook(Hud.PLATE, model ? command.getCannonType() == type : command.getCannonMode() == mode);
        }
    }

    /**
     * Show the levels when they can be given.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showLevels(Planning planning, Season season)
    {
        final Run selected = planning.getSelectedRun();
        final boolean drawn = planning.getTool() == Tool.RUN;
        levels.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final Grade grade = drawn ? planning.getWished() : selected.grade();
            final boolean replaceable = drawn || SeasonText.isRemovable(season, planning.getSelection());
            for (final Button button : levels.getButtons())
            {
                final Command command = button.getCommand();
                final boolean on = replaceable || command == Command.ROUTE == selected.grade().isRoute();
                showLevel(button, on, command.getGrade() == grade);
            }
            placeRow(levels);
        }
    }

    /**
     * Show the button of a level.
     * 
     * @param button The button.
     * @param on Whether it can be given.
     * @param used Whether it is the one in use.
     */
    private void showLevel(Button button, boolean on, boolean used)
    {
        final Grade grade = button.getCommand().getGrade();
        final int ground = grade == null || !on ? Hud.PLATE : grade.getColor();
        show(button, ground, on, button.getCommand() == Command.ROUTE ? ROUTE_TEXT : Hud.TEXT);
        button.setLook(ground, used);
    }

    /**
     * Tell whether a button is the one of the type of what is drawn or selected.
     * 
     * @param command What the button does.
     * @param planning What the player is doing.
     * @param type The type of the lift.
     * @return <code>true</code> if it is.
     */
    private static boolean isUsed(Command command, Planning planning, LiftType type)
    {
        final boolean blast = command == Command.BLAST;
        return planning.getTool() == Tool.BLAST ? blast : !blast && command.getLiftType() == type;
    }

    /**
     * Show the types of lifts when they can be given.
     * 
     * @param planning What the player is doing.
     * @param season The days.
     */
    private void showTypes(Planning planning, Season season)
    {
        final Lift selected = planning.getSelectedLift();
        final boolean drawn = planning.getTool() == Tool.LIFT || planning.getTool() == Tool.BLAST;
        types.setShown(drawn || selected != null);
        if (drawn || selected != null)
        {
            final LiftType type = drawn ? planning.getWishedType() : selected.type();
            final boolean replaceable = drawn || SeasonText.isRemovable(season, planning.getSelection());
            for (final Button button : types.getButtons())
            {
                show(button, Hud.PLATE, replaceable);
                // A lift never becomes a blasting line.
                button.setPresent(drawn || button.getCommand() != Command.BLAST);
                button.setLook(Hud.PLATE, isUsed(button.getCommand(), planning, type));
            }
            placeRow(types);
        }
    }

    /**
     * Show the icon and the text of a button.
     * 
     * @param button The button.
     * @param ground The color of its plate.
     * @param on Whether it does something now.
     */
    private void show(Button button, int ground, boolean on)
    {
        show(button, ground, on, Hud.TEXT);
    }

    /**
     * Show the icon and the text of a button.
     * 
     * @param button The button.
     * @param ground The color of its plate.
     * @param on Whether it does something now.
     * @param color The color of its text when it does.
     */
    private void show(Button button, int ground, boolean on, int color)
    {
        final String key = button.getCommand().getKey();
        button.setOn(on);
        button.getLabel()
              .show(icons.get(key, on), List.of(strings.get(key)), size, ground, on ? color : Hud.OFF);
    }

    /**
     * Place buttons under the panel and the ones already placed.
     * 
     * @param row The buttons.
     */
    private void placeRow(ButtonRow row)
    {
        row.place(place.left, bottom, place.right, place.space);
        bottom = row.getBottom();
    }

    /**
     * Where the buttons go.
     * 
     * @param left The first column, in pixels.
     * @param top The first line, in pixels.
     * @param right The column they do not go over, in pixels.
     * @param space The space between two buttons, in pixels.
     */
    private record Place(double left, double top, double right, double space)
    {
        // Values only.
    }
}
