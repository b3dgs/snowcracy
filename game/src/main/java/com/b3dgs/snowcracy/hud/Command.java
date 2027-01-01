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
import java.util.Locale;
import java.util.stream.Stream;

import com.b3dgs.snowcracy.difficulty.Preset;
import com.b3dgs.snowcracy.operation.Automation;
import com.b3dgs.snowcracy.operation.Order;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.CannonMode;
import com.b3dgs.snowcracy.resort.CannonType;
import com.b3dgs.snowcracy.resort.Grade;
import com.b3dgs.snowcracy.resort.LiftType;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.town.StructureType;

/**
 * What the player can ask with a button.
 */
public enum Command
{
    /** Places a lift. */
    LIFT("tool.lift"),
    /** Places a run. */
    RUN("tool.run"),
    /** Places snow cannons. */
    CANNONS("tool.cannons"),
    /** Draws a cross-country ski trail. */
    NORDIC("tool.nordic"),
    /** Shows the town, or the mountain again. */
    TOWN("tool.town"),
    /** Shows the snowpark or the map again, or places it on a run the first time. */
    SNOWPARK("tool.snowpark"),
    /** Goes back to the map to place the snowpark on another run. */
    PARK_MOVE("tool.park_move"),
    /** Draws a road in the town. */
    ROAD("tool.road"),
    /** Show the visitors. */
    VISITORS("tool.visitors"),
    /** Shows the budget. */
    BUDGET("tool.budget"),
    /** Shows the people who work there. */
    STAFF("tool.staff"),
    /** Shows the road, the car parks and the shuttles. */
    ACCESS("tool.access"),
    /** Shows or hides the stamps of what is achieved. */
    STAMPS("tool.stamps"),
    /** Shows the badges of the ski school. */
    SCHOOL("tool.school"),
    /** Shows what the game does by itself. */
    RULES("tool.rules"),
    /** Shows the volumes. */
    SOUND("tool.sound"),
    /** Removes what is selected. */
    REMOVE("tool.remove"),
    /** Undoes the last change. */
    UNDO("tool.undo"),
    /** Opens the settings of a new game. */
    NEW("tool.new"),
    /** Ends the game. */
    EXIT("tool.exit"),
    /** Starts the game that is prepared. */
    SETUP_START("setup.start"),
    /** Draws the mountain of the game that is prepared. */
    SETUP_RANDOM("setup.random"),
    /** Takes the gentle preset. */
    SETUP_RELAXED(Preset.RELAXED),
    /** Takes the usual preset. */
    SETUP_BALANCED(Preset.BALANCED),
    /** Takes the hard preset. */
    SETUP_REALISTIC(Preset.REALISTIC),
    /** Shows all the settings. */
    SETUP_MORE("setup.more"),
    /** Shows the first settings only. */
    SETUP_FEWER("setup.fewer"),
    /** Goes back to the usual settings. */
    SETUP_RESET("setup.reset"),
    /** Goes back to the resort, without another game. */
    SETUP_CANCEL("setup.cancel"),
    /** Takes the level the ground suggests. */
    SUGGESTED("level.suggested"),
    /** Takes the first level. */
    GREEN(Grade.GREEN),
    /** Takes the second level. */
    BLUE(Grade.BLUE),
    /** Takes the third level. */
    RED(Grade.RED),
    /** Takes the last level. */
    BLACK(Grade.BLACK),
    /** Makes a ski route of the run. */
    ROUTE(Grade.ROUTE),
    /** Makes a moving carpet of the lift. */
    CARPET(LiftType.CARPET),
    /** Makes a rope tow of the lift. */
    ROPE_TOW(LiftType.ROPE_TOW),
    /** Makes a platter lift of the lift. */
    PLATTER(LiftType.PLATTER),
    /** Makes a T-bar lift of the lift. */
    T_BAR(LiftType.T_BAR),
    /** Makes a wooden chairlift for two of the lift. */
    CHAIR_2(LiftType.CHAIR_2),
    /** Makes a chairlift for three of the lift. */
    CHAIR_3(LiftType.CHAIR_3),
    /** Makes a chairlift for four of the lift. */
    CHAIR_4(LiftType.CHAIR_4),
    /** Makes a fast chairlift for four of the lift. */
    EXPRESS_4(LiftType.EXPRESS_4),
    /** Makes a fast chairlift for six of the lift. */
    EXPRESS_6(LiftType.EXPRESS_6),
    /** Makes a gondola with round cabins of the lift. */
    EGG(LiftType.EGG),
    /** Makes a gondola of the lift. */
    GONDOLA(LiftType.GONDOLA),
    /** Makes a cable car of the lift. */
    CABLE_CAR(LiftType.CABLE_CAR),
    /** Draws a blasting line instead of a lift. */
    BLAST("type.blast"),
    /** Has the selected blasting line drop its charges now. */
    BLAST_FIRE("blast.fire"),
    /** Makes old guns of the snow cannons. */
    AIR_WATER_GUN(CannonType.AIR_WATER_GUN),
    /** Makes lances of the snow cannons. */
    LANCE(CannonType.LANCE),
    /** Makes fan guns of the snow cannons. */
    FAN_GUN(CannonType.FAN_GUN),
    /** Makes fan guns on towers of the snow cannons. */
    FAN_TOWER(CannonType.FAN_TOWER),
    /** Makes a snow factory of the snow cannons. */
    SNOW_FACTORY(CannonType.SNOW_FACTORY),
    /** Lets the snow cannons work by themselves. */
    AUTOMATIC(CannonMode.AUTOMATIC),
    /** Lets the snow cannons work whenever they can. */
    FULL(CannonMode.FULL),
    /** Stops the snow cannons. */
    STOPPED(CannonMode.STOPPED),
    /** Lets the game open the lifts and runs, or the player. */
    OPENING(Automation.OPENING),
    /** Closes the runs too dangerous for the skiers of their level, or not. */
    SAFETY(Automation.SAFETY),
    /** Lets the game choose the runs to groom, or the player. */
    GROOMING(Automation.GROOMING),
    /** Lets the game choose the price of the lifts, or the player. */
    PRICE(Automation.PRICE),
    /** Overhaul the lifts that need it, or let the player ask for it. */
    OVERHAUL(Automation.OVERHAUL),
    /** Hires for the winter, or lets the player choose the pay. */
    HIRING(Automation.HIRING),
    /** Sends the shuttles that are needed, or lets the player choose. */
    SHUTTLES(Automation.SHUTTLES),
    /** Has the blasting lines drop their charges when avalanches threaten, or lets the player do it. */
    BLASTING(Automation.BLASTING),
    /** Offers the torches and the fireworks of the holidays, or not. */
    EVENING(Automation.EVENING),
    /** Lets the time go on when something happens, or stops it. */
    EVENTS(Automation.EVENTS),
    /** Acts on what happens, or accepts what is proposed. */
    EVENT_ACT("event.act"),
    /** Lets what happens go its own way, or refuses what is proposed. */
    EVENT_LEAVE("event.let"),
    /** Folds the card of what happens, or opens it. */
    EVENT_FOLD(""),
    /** Hides the tools, or shows them. */
    FOLD_MENU(""),
    /** Hides the panel at the top, or shows it. */
    FOLD_PANEL(""),
    /** Hides the snow report and the legend, or shows them. */
    FOLD_REPORT(""),
    /** Hides the card of the town or of the snowpark, or shows it. */
    FOLD_CARD(""),
    /** Guide the player on the map, or not. */
    GUIDE("rule.guide"),
    /** Close the note of the guide. */
    GUIDE_CLOSE(""),
    /** Lets a lift or a run open by itself. */
    ORDER_AUTOMATIC(Order.AUTOMATIC),
    /** Opens a run with little snow, or a dangerous one. */
    ORDER_OPEN(Order.OPEN),
    /** Keeps a lift or a run closed. */
    ORDER_CLOSED(Order.CLOSED),
    /** Grooms a run, or no longer. */
    GROOMED("order.groomed"),
    /** Overhaul the selected lift with the next works, or not. */
    OVERHAULED("order.overhaul"),
    /** Lowers the price of the lifts. */
    CHEAPER("price.lower"),
    /** Raises the price of the lifts. */
    DEARER("price.higher"),
    /** Lowers the pay of the people hired. */
    PAY_LESS("staff.lower"),
    /** Raises the pay of the people hired. */
    PAY_MORE("staff.higher"),
    /** Shows the people before those of the list. */
    STAFF_BEFORE("staff.before"),
    /** Shows the people after those of the list. */
    STAFF_NEXT("staff.next"),
    /** Sends one shuttle less. */
    SHUTTLES_LESS("access.shuttles_less"),
    /** Sends one shuttle more. */
    SHUTTLES_MORE("access.shuttles_more"),
    /** Makes the car park of the valley smaller. */
    VALLEY_LESS("access.valley_less"),
    /** Makes the car park of the valley larger. */
    VALLEY_MORE("access.valley_more"),
    /** Makes the car park on the heights smaller. */
    HEIGHTS_LESS("access.heights_less"),
    /** Makes the car park on the heights larger. */
    HEIGHTS_MORE("access.heights_more"),
    /** Borrows money. */
    BORROW("loan.borrow"),
    /** Pays money back. */
    REPAY("loan.repay"),
    /** Plays the music, or no longer. */
    MUSIC("sound.music"),
    /** Plays the music quieter. */
    MUSIC_LOWER("sound.music_lower"),
    /** Plays the music louder. */
    MUSIC_HIGHER("sound.music_higher"),
    /** Plays the sounds, or no longer. */
    SOUNDS("sound.sounds"),
    /** Plays the sounds quieter. */
    SOUNDS_LOWER("sound.sounds_lower"),
    /** Plays the sounds louder. */
    SOUNDS_HIGHER("sound.sounds_higher"),
    /** Buy the resort shown. */
    BUY("sale.buy"),
    /** Pay the right to build on the free mountain shown. */
    OPEN_AREA("sale.open"),
    /** Merge with the resort shown. */
    MERGE("sale.merge"),
    /** Link the resort shown to the first one, or give the link up. */
    LINK("link.build"),
    /** Builds chalets. */
    CHALETS(StructureType.CHALETS),
    /** Builds a residence. */
    RESIDENCE(StructureType.RESIDENCE),
    /** Builds a hotel. */
    HOTEL(StructureType.HOTEL),
    /** Builds a restaurant. */
    RESTAURANT(StructureType.RESTAURANT),
    /** Builds a bar. */
    BAR(StructureType.BAR),
    /** Builds a food shop. */
    FOOD_SHOP(StructureType.FOOD_SHOP),
    /** Builds a ski rental. */
    SKI_RENTAL(StructureType.SKI_RENTAL),
    /** Builds a ski school. */
    SKI_SCHOOL(StructureType.SKI_SCHOOL),
    /** Builds a car park. */
    CAR_PARK(StructureType.CAR_PARK),
    /** Builds a garage. */
    GARAGE(StructureType.GARAGE),
    /** Builds a bus station. */
    BUS_STATION(StructureType.BUS_STATION),
    /** Builds an ice rink. */
    ICE_RINK(StructureType.ICE_RINK),
    /** Builds a swimming pool. */
    POOL(StructureType.POOL),
    /** Builds a garage for the snow groomers. */
    GROOMER_GARAGE(StructureType.GROOMER_GARAGE),
    /** Buys a snow groomer. */
    GROOMER_BUY("groomer.buy"),
    /** Sells a snow groomer. */
    GROOMER_SELL("groomer.sell"),
    /** Chooses a box to slide on. */
    PARK_BOX(Feature.BOX),
    /** Chooses a rail like a rainbow. */
    PARK_RAINBOW(Feature.RAINBOW),
    /** Chooses a straight rail. */
    PARK_RAIL(Feature.RAIL),
    /** Chooses a rail with bends. */
    PARK_KINK(Feature.KINK),
    /** Chooses a small jump. */
    PARK_JUMP_SMALL(Feature.JUMP_SMALL),
    /** Chooses a jump. */
    PARK_JUMP_MEDIUM(Feature.JUMP_MEDIUM),
    /** Chooses a big jump. */
    PARK_JUMP_BIG(Feature.JUMP_BIG),
    /** Chooses a halfpipe. */
    PARK_PIPE(Feature.HALFPIPE),
    /** Stops the time, or lets it run again. */
    PAUSE(""),
    /** Lets the time run at the normal speed. */
    SLOW(""),
    /** Lets the time run fast: a day in less than half a minute. */
    MEDIUM(""),
    /** Lets the days fly by, a week in a second. */
    FAST(""),
    /** Lets the days fly by, a month in a second. */
    FASTEST(""),
    /** Looks closer. */
    CLOSER(""),
    /** Looks from farther. */
    FARTHER(""),
    /** Shows the resort at the left, where the map unfolds. */
    LEFTWARD(""),
    /** Shows the resort at the right, where the map unfolds. */
    RIGHTWARD(""),
    /** Turns the map to the resort of the opposite valley, or back. */
    ACROSS("");

    /** The buttons of the tools, from top to bottom: the one that ends the game stays the last one. */
    static final List<Command> TOOLS = List.of(LIFT,
                                               RUN,
                                               CANNONS,
                                               NORDIC,
                                               REMOVE,
                                               UNDO,
                                               TOWN,
                                               SNOWPARK,
                                               VISITORS,
                                               BUDGET,
                                               STAFF,
                                               ACCESS,
                                               RULES,
                                               SOUND,
                                               NEW,
                                               EXIT);
    /** The buttons of the tools of the town, from top to bottom. */
    static final List<Command> TOWN_TOOLS = List.of(TOWN, ROAD, REMOVE, UNDO, SCHOOL, BUDGET, SOUND, EXIT);
    /** The tools of the snowpark. */
    static final List<Command> PARK_TOOLS = List.of(SNOWPARK, REMOVE, UNDO, PARK_MOVE, BUDGET, SOUND, EXIT);
    /** What can be built in the snowpark. */
    static final List<Command> FEATURES = List.of(PARK_BOX,
                                                  PARK_RAINBOW,
                                                  PARK_RAIL,
                                                  PARK_KINK,
                                                  PARK_JUMP_SMALL,
                                                  PARK_JUMP_MEDIUM,
                                                  PARK_JUMP_BIG,
                                                  PARK_PIPE);
    /** The buttons of the buildings and of the snow groomers, from left to right. */
    static final List<Command> BUILDINGS = List.of(CHALETS,
                                                   RESIDENCE,
                                                   HOTEL,
                                                   RESTAURANT,
                                                   BAR,
                                                   FOOD_SHOP,
                                                   SKI_RENTAL,
                                                   SKI_SCHOOL,
                                                   CAR_PARK,
                                                   GARAGE,
                                                   BUS_STATION,
                                                   ICE_RINK,
                                                   POOL,
                                                   GROOMER_GARAGE,
                                                   GROOMER_BUY,
                                                   GROOMER_SELL);
    /** The buttons under the settings of a new game, from left to right. */
    static final List<Command> SETUP = List.of(SETUP_START,
                                               SETUP_RANDOM,
                                               SETUP_MORE,
                                               SETUP_FEWER,
                                               SETUP_RESET,
                                               SETUP_CANCEL);
    /** The buttons of the presets of a new game, from left to right. */
    static final List<Command> PRESETS = List.of(SETUP_RELAXED, SETUP_BALANCED, SETUP_REALISTIC);
    /** The buttons of the levels, from left to right. */
    static final List<Command> LEVELS = List.of(SUGGESTED, GREEN, BLUE, RED, BLACK, ROUTE);
    /** The buttons of the types of lifts, from left to right. */
    static final List<Command> TYPES = List.of(SUGGESTED,
                                               CARPET,
                                               ROPE_TOW,
                                               PLATTER,
                                               T_BAR,
                                               CHAIR_2,
                                               CHAIR_3,
                                               CHAIR_4,
                                               EXPRESS_4,
                                               EXPRESS_6,
                                               EGG,
                                               GONDOLA,
                                               CABLE_CAR,
                                               BLAST);
    /** The buttons of the snow cannons, from left to right: their models, then how much snow they make. */
    static final List<Command> SNOW = List.of(AIR_WATER_GUN,
                                              LANCE,
                                              FAN_GUN,
                                              FAN_TOWER,
                                              SNOW_FACTORY,
                                              AUTOMATIC,
                                              FULL,
                                              STOPPED);
    /** The buttons of what the player asks of a lift or of a run, from left to right. */
    static final List<Command> ORDERS = List.of(ORDER_AUTOMATIC,
                                                ORDER_OPEN,
                                                ORDER_CLOSED,
                                                GROOMED,
                                                OVERHAULED,
                                                BLAST_FIRE);
    /** The buttons of what the game does by itself, from left to right, with the price the player chooses. */
    static final List<Command> AUTOMATIONS = List.of(OPENING,
                                                     SAFETY,
                                                     GROOMING,
                                                     OVERHAUL,
                                                     BLASTING,
                                                     EVENING,
                                                     EVENTS,
                                                     PRICE,
                                                     CHEAPER,
                                                     DEARER,
                                                     HIRING,
                                                     PAY_LESS,
                                                     PAY_MORE,
                                                     SHUTTLES,
                                                     SHUTTLES_LESS,
                                                     SHUTTLES_MORE,
                                                     GUIDE);
    /** The buttons of the money, from left to right. */
    static final List<Command> MONEY = List.of(BORROW,
                                               REPAY,
                                               PRICE,
                                               CHEAPER,
                                               DEARER);
    /** The buttons of the staff, from left to right. */
    static final List<Command> PEOPLE = List.of(HIRING, PAY_LESS, PAY_MORE, STAFF_BEFORE, STAFF_NEXT);
    /** The buttons of the pay, from left to right. */
    private static final List<Command> PAYS = List.of(PAY_LESS, PAY_MORE);
    /** The buttons of the road, from left to right. */
    static final List<Command> ROADS = List.of(SHUTTLES,
                                               SHUTTLES_LESS,
                                               SHUTTLES_MORE,
                                               VALLEY_LESS,
                                               VALLEY_MORE,
                                               HEIGHTS_LESS,
                                               HEIGHTS_MORE);
    /** The buttons of the volumes, from left to right. */
    static final List<Command> VOLUMES = List.of(MUSIC,
                                                 MUSIC_LOWER,
                                                 MUSIC_HIGHER,
                                                 SOUNDS,
                                                 SOUNDS_LOWER,
                                                 SOUNDS_HIGHER);
    /** The buttons without a key that are in no row. */
    private static final List<Command> UNTAUGHT = List.of(ROAD,
                                                          PARK_MOVE,
                                                          BLAST,
                                                          BLAST_FIRE,
                                                          EVENT_FOLD,
                                                          GUIDE_CLOSE);
    /** The buttons that hide a part of the interface. */
    static final List<Command> FOLDS = List.of(FOLD_MENU, FOLD_PANEL, FOLD_REPORT, FOLD_CARD);
    /** The answers to what happens, from left to right. */
    static final List<Command> ANSWERS = List.of(EVENT_ACT, EVENT_LEAVE);
    /** The buttons of a resort for sale. */
    static final List<Command> SALES = List.of(BUY, MERGE, OPEN_AREA);
    /** The button of the link between two resorts. */
    static final List<Command> LINKS = List.of(LINK);
    /** The booklet, the ski school, and what follows the end of a game. */
    static final List<Command> BOOKLET = List.of(STAMPS, SCHOOL, NEW);
    /** The buttons of the speeds, from left to right: they have a sign and no text. */
    static final List<Command> SPEEDS = List.of(PAUSE, SLOW, MEDIUM, FAST, FASTEST);

    /** The key of its text. */
    private final String key;
    /** What it gives: a level, a type or anything else a tool takes, <code>null</code> for nothing. */
    private final Enum<?> gift;

    /**
     * Create a command.
     * 
     * @param key The key of its text.
     */
    Command(String key)
    {
        this(key, null);
    }

    /**
     * Create the command of something the game does by itself.
     * 
     * @param automation What it does.
     */
    Command(Automation automation)
    {
        this(automation.getKey(), automation);
    }

    /**
     * Create the command of an order.
     * 
     * @param order The order.
     */
    Command(Order order)
    {
        this(order.getKey(), order);
    }

    /**
     * Create the command of a level.
     * 
     * @param grade The level.
     */
    Command(Grade grade)
    {
        this(grade.getKey(), grade);
    }

    /**
     * Create the command of a preset of a new game.
     * 
     * @param preset The preset.
     */
    Command(Preset preset)
    {
        this(preset.getKey(), preset);
    }

    /**
     * Create the command of a type of lift.
     * 
     * @param type The type.
     */
    Command(LiftType type)
    {
        this("type." + type.name().toLowerCase(Locale.ENGLISH), type);
    }

    /**
     * Create the command of a model of snow cannons.
     * 
     * @param cannon The model.
     */
    Command(CannonType cannon)
    {
        this(cannon.getKey(), cannon);
    }

    /**
     * Create the command of a mode of snow cannons.
     * 
     * @param mode The mode.
     */
    Command(CannonMode mode)
    {
        this(mode.getKey(), mode);
    }

    /**
     * Create a command that chooses what to build in the snowpark.
     * 
     * @param feature The feature.
     */
    Command(Feature feature)
    {
        this(feature.getKey(), feature);
    }

    /**
     * Create the command of a type of building.
     * 
     * @param structure The type.
     */
    Command(StructureType structure)
    {
        this(structure.getKey(), structure);
    }

    /**
     * Create a command that gives something.
     * 
     * @param key The key of its text.
     * @param gift What it gives, <code>null</code> for nothing.
     */
    Command(String key, Enum<?> gift)
    {
        this.key = key;
        this.gift = gift;
    }

    /**
     * Get the buttons of the tools.
     * 
     * @param exit Whether there is one that ends the game.
     * @return The commands, from top to bottom.
     */
    static List<Command> getTools(boolean exit)
    {
        return exit ? TOOLS : TOOLS.subList(0, TOOLS.indexOf(EXIT));
    }

    /**
     * Get the buttons of the tools of the town.
     * 
     * @param exit Whether there is one that ends the game.
     * @return The commands, from top to bottom.
     */
    static List<Command> getTownTools(boolean exit)
    {
        return exit ? TOWN_TOOLS : TOWN_TOOLS.subList(0, TOWN_TOOLS.indexOf(EXIT));
    }

    /**
     * Get the tools of the snowpark.
     * 
     * @param exit Whether the player can end the game.
     * @return The tools, in the order of their buttons.
     */
    static List<Command> getParkTools(boolean exit)
    {
        return exit ? PARK_TOOLS : PARK_TOOLS.subList(0, PARK_TOOLS.indexOf(EXIT));
    }

    /**
     * Get the tool of its button.
     * 
     * @return The tool, {@link Tool#SELECT} if it has none.
     */
    public Tool getTool()
    {
        return switch (this)
        {
            case LIFT -> Tool.LIFT;
            case RUN -> Tool.RUN;
            case CANNONS -> Tool.CANNONS;
            case NORDIC -> Tool.NORDIC;
            case BLAST -> Tool.BLAST;
            case SNOWPARK -> Tool.SNOWPARK;
            default -> Tool.SELECT;
        };
    }

    /**
     * Tell whether this is the button of a tool.
     * 
     * @param used The tool in hand.
     * @return <code>true</code> if it is.
     */
    boolean isUsed(Tool used)
    {
        // The blasting lines are drawn from the row of the lifts.
        final Tool shown = used == Tool.BLAST ? Tool.LIFT : used;
        return getTool() == shown && used != Tool.SELECT;
    }

    /**
     * Get the key of its text.
     * 
     * @return The key, empty for a button without text.
     */
    String getKey()
    {
        return key;
    }

    /**
     * Get the level it gives.
     * 
     * @return The level, <code>null</code> for the suggested one or none.
     */
    public Grade getGrade()
    {
        return gift instanceof final Grade grade ? grade : null;
    }

    /**
     * Get the type of lift it gives.
     * 
     * @return The type, <code>null</code> for the one that suits the lift, or if it gives none.
     */
    public LiftType getLiftType()
    {
        return gift instanceof final LiftType type ? type : null;
    }

    /**
     * Get the model of snow cannons it gives.
     * 
     * @return The model, <code>null</code> if it gives none.
     */
    public CannonType getCannonType()
    {
        return gift instanceof final CannonType cannon ? cannon : null;
    }

    /**
     * Get how much snow it asks of the snow cannons.
     * 
     * @return The mode, <code>null</code> if it gives none.
     */
    public CannonMode getCannonMode()
    {
        return gift instanceof final CannonMode mode ? mode : null;
    }

    /**
     * Get what it gives to the player or to the game.
     * 
     * @return What the game does by itself, <code>null</code> if it gives nothing.
     */
    public Automation getAutomation()
    {
        return gift instanceof final Automation automation ? automation : null;
    }

    /**
     * Get what it asks of a lift or of a run.
     * 
     * @return The order, <code>null</code> if it asks nothing.
     */
    public Order getOrder()
    {
        return gift instanceof final Order order ? order : null;
    }

    /**
     * Tell whether it changes the price of the lifts, the pay of the staff, the loan, the car parks or the shuttles.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isMoney()
    {
        return getAutomation() == null
               && Stream.of(MONEY, ROADS, PAYS).anyMatch(row -> row.contains(this));
    }

    /**
     * Tell whether it answers to what happens.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isAnswer()
    {
        return ANSWERS.contains(this);
    }

    /**
     * Tell whether its button is a box to tick.
     * 
     * @return <code>true</code> if it is.
     */
    boolean isBox()
    {
        return getAutomation() != null || Stream.of(GROOMED, OVERHAULED, MUSIC, SOUNDS, GUIDE).anyMatch(this::equals);
    }

    /**
     * Get the type of building it gives.
     * 
     * @return The type, <code>null</code> if it gives none.
     */
    public StructureType getStructure()
    {
        return gift instanceof final StructureType structure ? structure : null;
    }

    /**
     * Get the feature of the snowpark it chooses.
     * 
     * @return The feature, <code>null</code> if it is about something else.
     */
    public Feature getFeature()
    {
        return gift instanceof final Feature feature ? feature : null;
    }

    /**
     * Tell whether it can only be asked with its button of the screen.
     * 
     * @return <code>true</code> if it has no key.
     */
    public boolean isButtonOnly()
    {
        final boolean built = getLiftType() != null || getStructure() != null || getFeature() != null;
        return built || UNTAUGHT.contains(this) || BUILDINGS.contains(this)
               || Stream.of(SNOW,
                            ORDERS,
                            AUTOMATIONS,
                            MONEY,
                            PEOPLE,
                            ROADS,
                            ANSWERS, SALES, LINKS, SETUP, PRESETS, VOLUMES, FOLDS)
                        .anyMatch(row -> row.contains(this));
    }

    /**
     * Tell whether it chooses among values, rather than opens or does something.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isChoice()
    {
        return getLiftType() != null
               || Stream.of(LEVELS, SNOW, ORDERS, AUTOMATIONS, MONEY, PEOPLE, ROADS, PRESETS, VOLUMES, SPEEDS)
                        .anyMatch(row -> row.contains(this));
    }

    /**
     * Tell whether it does something in the town, rather than on the mountain only.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isOfTown()
    {
        final boolean shared = this == RUN || this == EVENT_FOLD || VOLUMES.contains(this);
        return shared || BUILDINGS.contains(this) || TOWN_TOOLS.contains(this);
    }

    /**
     * Tell whether it is done in the snowpark, whatever it is on the map.
     * 
     * @return <code>true</code> if it is.
     */
    public boolean isOfPark()
    {
        final boolean shared = this == EVENT_FOLD || VOLUMES.contains(this);
        return shared || getFeature() != null || PARK_TOOLS.contains(this);
    }

    /**
     * Get the preset of a new game it gives.
     * 
     * @return The preset, <code>null</code> if it gives none.
     */
    public Preset getPreset()
    {
        return gift instanceof final Preset preset ? preset : null;
    }

    /**
     * Tell whether it gives a level.
     * 
     * @return <code>true</code> if it does.
     */
    public boolean isLevel()
    {
        return LEVELS.contains(this);
    }

    /**
     * Get the speed of the time it gives.
     * 
     * @return The index of the speed, under 0 for none.
     */
    public int getSpeed()
    {
        return SPEEDS.indexOf(this) - 1;
    }
}
