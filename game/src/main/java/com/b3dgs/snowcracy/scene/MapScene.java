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

import java.util.Locale;

import com.b3dgs.lionengine.RandomSource;
import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.platform.LogicalSize;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.lionengine.runtime.Scene;
import com.b3dgs.snowcracy.audio.Soundscape;
import com.b3dgs.snowcracy.calendar.DayHours;
import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.hud.Sale;
import com.b3dgs.snowcracy.hud.SetupPanel;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.PlanningMarks;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.viewer.Workers;
import com.b3dgs.snowcracy.weather.SnowDay;

/**
 * The initial scene: the piste map of a random ski area, on which the player places lifts and runs. The map is painted
 * on a loading worker behind a notice, and the one shown stays until the next one is ready.
 */
public final class MapScene implements Scene // CHECKSTYLE IGNORE LINE: ClassDataAbstraction|ClassFanOut|TrailingComment
{
    /** The first area shown. */
    static final long FIRST_SEED = 38;
    /** The color of the frame around the map and before it, near the top of its sky. */
    static final int GROUND = 0xFF0F68A8;
    /** The step that starts the first loading: the notice is on the display before, where the only thread is busy. */
    private static final int START_STEP = 3;
    /** The first column of the panel, in units of the marks of the map. */
    private static final double PANEL_X = 14;
    /** The space beside the day, in units of the marks of the map. */
    private static final double DAY_X = 14;
    /** The height of the legend with the space around it, in units of the marks of the map. */
    private static final double LEGEND = 112;
    /** The first line of the panel, under the title of the map, in units of the marks of the map. */
    private static final double PANEL_Y = 100;

    /** What the launcher gives the game. */
    private final GameContext context;
    /** The workers. */
    private final Workers workers;
    /** The texts. */
    private final StringTable strings;
    /** The fonts. */
    private final Fonts fonts;
    /** What the player asks. */
    private final InputState input = new InputState(Controls.createBindings());
    /** Whether the player can end the game. */
    private final boolean exit;
    /** Shows the map. */
    private final MapViewer viewer;
    /** Moves the map. */
    private final MapHand hand;
    /** Prepares the maps. */
    private final MapLoader loader;
    /** Saves the game. */
    private final AutoSave save;
    /** Answers with sounds. */
    private final ActionSounds answers;
    /** What guides a new player. */
    private final GuideLayer guide;
    /** The marks over the map. */
    private final PlanningMarks marks = new PlanningMarks();
    /** Draws the marks, the plates and the dots of the notices. */
    private Shapes shapes;
    /** The hour and the weather, <code>null</code> before their pictures are read. */
    private Surroundings surroundings;
    /** The buttons and the panel. */
    private Hud hud;
    /** The settings of a new game, <code>null</code> before the scene is entered. */
    private SetupScreen setup;
    /** The skiers and the cable cars between the resorts, <code>null</code> before their pictures are read. */
    private CrowdLayer crowd;
    /** The town and the snowpark, <code>null</code> before the scene is entered. */
    private InnerScreens places;
    /** Shown while a map is painted, and when it could not be. */
    private Notices notices;
    /** Tells when the display has another size. */
    private SurfaceWatch surface;
    /** What the player does on the map, <code>null</code> before the first one. */
    private Planning planning;
    /** What the marks, the buttons and the panels show. */
    private final Shown shown = new Shown();
    /** The command to ask again before it is done. */
    private final Confirmation confirmation = new Confirmation();
    /** What passed since the start, and the clock of the player. */
    private final Elapsed elapsed = new Elapsed();

    /**
     * Create the scene in its initial state.
     * 
     * @param context What the launcher gives the game.
     */
    public MapScene(GameContext context)
    {
        this(context, new Workers(context), MapSource.GAME, true);
    }

    /**
     * Create the scene on an empty area, painted by some workers.
     * 
     * @param context What the launcher gives the game.
     * @param workers The workers.
     * @param exit Whether the player can end the game.
     */
    public MapScene(GameContext context, Workers workers, boolean exit)
    {
        this(context, workers, MapSource.GAME, exit);
    }

    /**
     * Create the scene in its initial state with other maps.
     * 
     * @param context What the launcher gives the game.
     * @param workers The workers.
     * @param source Gives the areas.
     * @param exit Whether the player can end the game.
     */
    MapScene(GameContext context, Workers workers, MapSource source, boolean exit)
    {
        super();
        this.exit = exit;
        this.context = context;
        this.workers = workers;
        final Resources resources = context.getOptions().shaders();
        strings = Strings.load(resources, Locale.getDefault().getLanguage());
        fonts = Fonts.load(resources);
        loader = new MapLoader(context, workers, source, strings, fonts, this::start, this::open);
        loader.getPanels().setListener((ground, panel) ->
        {
            surroundings.unfold(ground, getViewer().getCamera(panel), panel);
            loader.getWays().reach(panel);
        });
        save = new AutoSave(context, loader);
        answers = new ActionSounds(new Soundscape(context));
        guide = new GuideLayer(context);
        viewer = loader.getViewer();
        hand = new MapHand(viewer.getCamera(),
                           pointer -> !hud.contains(input.getPointerX(pointer), input.getPointerY(pointer)));
    }

    /**
     * Take the pictures shown on any area, ready before the first one is painted.
     * 
     * @param pictures The pictures.
     */
    private void start(FirstPictures pictures)
    {
        surroundings = new Surroundings(pictures.weather(), context.getRenderer(), viewer.getCamera());
        hud.getIcons().add(pictures.buttons());
        crowd = new CrowdLayer(loader.getEstate(),
                               context.getRenderer(),
                               pictures.crowd(),
                               answers.getSounds()::play);
    }

    /**
     * Enter the scene: the frame takes the size of the surface, one pixel of the frame per pixel of the display.
     */
    @Override
    public void enter()
    {
        surface = new SurfaceWatch(context.getPlatform());
        shapes = new Shapes(getTextures());
        final Soundscape sounds = answers.getSounds();
        hud = new Hud(context.getOptions().shaders(), getTextures(), fonts, strings, sounds.getVolumes(), exit);
        final NewGame game = new NewGame();
        final SetupPanel panel = new SetupPanel(context.getOptions().shaders(), getTextures(), fonts, strings, game);
        setup = new SetupScreen(game, panel, new AreaPictures(workers, game, panel)::update);
        places = new InnerScreens(new TownScreen(context, workers, input, fonts, strings, sounds, exit),
                                  new ParkScreen(context, workers, input, fonts, strings, sounds, exit));
        final KeyNames keys = new KeyNames(context.getDevice(), strings);
        hud.setKeys(keys);
        panel.setKeys(keys);
        places.setKeys(keys);
        fit();
        context.addInput(input);
        save.attach();
    }

    /**
     * Advance the state by one fixed step.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    @Override
    public void update(double stepSeconds)
    {
        elapsed.add(stepSeconds);
        if (elapsed.getSteps() == START_STEP)
        {
            loader.load(save.getRequest());
        }
        else if (surface.update(stepSeconds))
        {
            resize();
        }
        else if (loader.isRefused())
        {
            save.refuse();
            loader.loadFresh();
        }
        else
        {
            if (!loader.isPending())
            {
                play(stepSeconds);
            }
            viewer.update(stepSeconds);
            if (viewer.isOpen())
            {
                surroundings.turn(viewer.isTurned());
                surroundings.update(stepSeconds, getSeason(), isPlacing(), places.getAltitude(getSeason()));
                final double nearness = places.park().isOpen() ? 1 : viewer.getCamera().getNearness();
                answers.getSounds()
                       .update(stepSeconds, getSeason(), places.town().isOpen(), nearness, isPlacing());
            }
        }
    }

    /**
     * Draw the map with its marks, buttons and panel, and a notice while another one is painted or when it could not
     * be.
     * 
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     * @param unscaledDeltaSeconds The real time since the previous frame, in seconds.
     */
    @Override
    public void render(double alpha, double unscaledDeltaSeconds)
    {
        final CommandBuffer commands = context.getWiring().getCommands();
        shapes.color(GROUND)
              .fillRectangle(commands, 0F, 0F, (float) commands.getLogicalWidth(), (float) commands.getLogicalHeight());
        if (places.getOpen() != null && !loader.isPending() && !loader.isFailed())
        {
            renderPlace(commands, places.getOpen(), alpha);
        }
        else
        {
            renderMap(commands, alpha);
        }
    }

    /**
     * Draw the town or the snowpark in place of the map.
     * 
     * @param commands The frame.
     * @param place Its screen.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    private void renderPlace(CommandBuffer commands, InnerScreen place, double alpha)
    {
        if (place.isReady())
        {
            place.draw(commands, shapes);
            if (places.town().isOpen())
            {
                crowd.drawTown(commands, shapes);
            }
            surroundings.drawFront(commands, alpha);
        }
        else
        {
            notices.drawing().draw(commands, shapes, elapsed.getTime());
        }
        place.drawHud(commands, shapes);
    }

    /**
     * Draw the map with its marks, or a notice while it is painted.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    private void renderMap(CommandBuffer commands, double alpha)
    {
        if (viewer.isOpen())
        {
            viewer.drawGround(commands);
            surroundings.drawBehind(commands);
            if (viewer.isSeen(getUsed()))
            {
                crowd.drawBehind(commands,
                                 viewer.getCamera(getUsed()),
                                 surroundings.getLight().getTint(),
                                 alpha);
            }
            viewer.drawResort(commands);
            crowd.drawLinks(commands, shapes, viewer);
            if (viewer.isSeen(getUsed()))
            {
                crowd.draw(commands, shapes, viewer.getCamera(getUsed()));
            }
            surroundings.drawVeil(commands);
            surroundings.drawFront(commands, alpha);
        }
        if (loader.isPending())
        {
            if (viewer.isOpen())
            {
                viewer.drawPlates(commands, getUsed());
            }
            notices.drawing().draw(commands, shapes, elapsed.getTime());
        }
        else
        {
            if (planning != null)
            {
                drawOver(commands);
            }
            if (loader.isFailed())
            {
                notices.failed().draw(commands, shapes, -1);
            }
        }
    }

    /**
     * Draw the marks, then the buttons and the panel, or the settings of a new game in their place.
     * 
     * @param commands The frame.
     */
    private void drawOver(CommandBuffer commands)
    {
        if (viewer.isSeen(getUsed()))
        {
            guide.draw(commands, shapes, viewer.getCamera(getUsed()));
            marks.draw(commands, shapes, viewer.getCamera(getUsed()));
        }
        viewer.drawPlates(commands, getUsed());
        viewer.drawPage(commands, shapes);
        if (setup.isOpen())
        {
            setup.draw(commands, shapes);
        }
        else
        {
            hud.draw(commands, shapes);
        }
    }

    /**
     * Leave the scene: a map still being painted is forgotten.
     */
    @Override
    public void exit()
    {
        context.getWiring().removeInput(input);
        save.close();
        answers.getSounds().close();
        close();
        if (surroundings != null)
        {
            surroundings.release();
        }
        hud.close();
        setup.release();
        places.close();
        if (crowd != null)
        {
            crowd.close();
        }
        shapes.close();
    }

    /**
     * Get the number of update steps since the start.
     * 
     * @return The step count.
     */
    public long getSteps()
    {
        return elapsed.getSteps();
    }

    /**
     * Get the simulated time since the start.
     * 
     * @return The time in seconds.
     */
    public double getTime()
    {
        return elapsed.getTime();
    }

    /**
     * Tell whether a map is shown.
     * 
     * @return <code>true</code> if one is.
     */
    public boolean isMapShown()
    {
        return viewer.isOpen();
    }

    /**
     * Get what the player asks.
     * 
     * @return The input.
     */
    InputState getInput()
    {
        return input;
    }

    /**
     * Get what the player does on the map.
     * 
     * @return The planning, <code>null</code> before the first map.
     */
    Planning getPlanning()
    {
        return planning;
    }

    /**
     * Get the days of the area.
     * 
     * @return The days, <code>null</code> before the first map.
     */
    Season getSeason()
    {
        return loader.getEstate().getSeason();
    }

    /**
     * Get the town and the snowpark.
     * 
     * @return Their screens.
     */
    InnerScreens getPlaces()
    {
        return places;
    }

    /**
     * Get what guides a new player.
     * 
     * @return The guide.
     */
    GuideLayer getGuide()
    {
        return guide;
    }

    /**
     * Get what shows the map.
     * 
     * @return The viewer.
     */
    MapViewer getViewer()
    {
        return viewer;
    }

    /**
     * Get the textures of the renderer.
     * 
     * @return The textures.
     */
    private TextureStore getTextures()
    {
        return context.getRenderer().getTextureStore();
    }

    /**
     * Give the frame the size of the surface and create what depends on it.
     */
    private void fit()
    {
        final Platform platform = context.getPlatform();
        platform.setLogicalSize(new LogicalSize(platform.getSurfaceWidth(), platform.getSurfaceHeight()));
        viewer.setFrame(platform.getLogicalWidth(), platform.getLogicalHeight());
        places.fit();
        notices = Notices.create(getTextures(), fonts, strings, platform.getLogicalHeight());
    }

    /**
     * Release what depends on the size of the frame, and forget the map being painted.
     */
    private void close()
    {
        loader.clear();
        if (surroundings != null)
        {
            surroundings.close();
        }
        notices.close();
    }

    /**
     * Take another size of the display: the map is painted again, with what the player planned.
     */
    private void resize()
    {
        final boolean other = loader.isPending() || loader.isFailed() || loader.getMap() == null;
        close();
        fit();
        if (other)
        {
            loader.reload();
        }
        else
        {
            loader.resize();
        }
    }

    /**
     * Take the area or the view that is ready.
     */
    private void open()
    {
        if (loader.getEstate().getPlanning() != planning)
        {
            viewer.getCamera().reset();
            places.leave();
        }
        surroundings.open(loader, context.getPlatform().getLogicalWidth(), context.getPlatform().getLogicalHeight());
        hud.setPlace(context.getPlatform().getLogicalWidth(),
                     context.getPlatform().getLogicalHeight(),
                     viewer.getX(PANEL_X),
                     viewer.getY(PANEL_Y));
        use();
        confirmation.clear();
        setup.setFrame(hud.getLetter(),
                       context.getPlatform().getLogicalWidth(),
                       context.getPlatform().getLogicalHeight());
        guide.open(loader.getEstate().isPlayed());
        save.save();
        show();
        loader.getWays().forget();
    }

    /**
     * Click on the map: with no tool, the skiers come before the lifts and runs.
     */
    private void click()
    {
        if (planning.getTool() == Tool.SELECT && Pages.click(hand, viewer.getCamera(getUsed()), hud, crowd))
        {
            // Nothing else stays selected.
            planning.choose(Tool.SELECT);
        }
        else if (planning.getParkTool().isOnSign())
        {
            toggle(places.park());
        }
        else
        {
            final boolean placing = planning.getTool() == Tool.SNOWPARK;
            answers.click(planning);
            if (placing && planning.getTool() == Tool.SELECT)
            {
                // The next thing to do is to choose what to ride.
                toggle(places.park());
            }
        }
        shown.forget();
    }

    /**
     * Show or hide what a button opens.
     * 
     * @param command The command of the button.
     */
    private void showPage(Command command)
    {
        planning.choose(Tool.SELECT);
        Pages.toggle(command, hud, crowd);
        shown.forget();
    }

    /**
     * Go one step back: follow nobody any more, or what is planned.
     */
    private void cancel()
    {
        if (crowd.leave())
        {
            shown.forget();
        }
        else
        {
            planning.cancel();
        }
    }

    /**
     * Do what the player asks, and let the time pass.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void play(double stepSeconds)
    {
        final boolean clicked = input.wasPressed(Controls.CLICK);
        final Command pressed = Controls.getPressed(input);
        if (loader.isFailed() && (clicked || pressed != null))
        {
            recover();
        }
        else if (setup.isOpen())
        {
            prepare(stepSeconds);
        }
        else if (planning != null && places.getOpen() != null)
        {
            playPlace(places.getOpen(), pressed, stepSeconds);
        }
        else if (planning != null)
        {
            playMap(pressed, clicked, stepSeconds);
        }
    }

    /**
     * Let the player prepare a new game, while the days wait.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void prepare(double stepSeconds)
    {
        if (confirmation.isOver(elapsed.getTime()))
        {
            confirmation.clear();
            setup.confirm(null);
        }
        if (setup.update(input, stepSeconds))
        {
            final boolean kept = loader.getEstate().isPlayed() && !getSeason().getBudget().isLost();
            if (kept && confirmation.getCommand() != Command.SETUP_START)
            {
                confirmation.ask(Command.SETUP_START, elapsed.getTime());
                setup.confirm(Command.SETUP_START);
            }
            else
            {
                setup.close();
                answers.answer(Command.SETUP_START, 0);
                loader.load(setup.getRequest());
            }
        }
        if (!setup.isOpen())
        {
            confirmation.clear();
        }
    }

    /**
     * Light the button under the pointer, unless it holds the map.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void light(double stepSeconds)
    {
        if (input.isPointerInside(0) && !hand.isMoving())
        {
            hud.light(input.getPointerX(0), input.getPointerY(0), stepSeconds);
        }
        else
        {
            hud.unlight();
        }
    }

    /**
     * Do what the player asks on the map, and let the time pass.
     * 
     * @param pressed The command of a key, <code>null</code> for none.
     * @param clicked Whether the pointer was pressed in this step.
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void playMap(Command pressed, boolean clicked, double stepSeconds)
    {
        hand.update(input, stepSeconds, context.getPlatform().getLogicalHeight());
        hand.look(input, context.getPlatform());
        light(stepSeconds);
        final Command pointed = point(input.getPointerX(0), input.getPointerY(0), clicked);
        if (input.wasPressed(Controls.CANCEL))
        {
            cancel();
        }
        if (pointed != null || pressed != null)
        {
            execute(pointed == null ? pressed : pointed);
        }
        if (!loader.isPending() && !setup.isOpen())
        {
            getSeason().getEvening().watch(Act.DESCENT);
            getSeason().update(stepSeconds, planning.getTool() != Tool.SELECT);
            crowd.update(stepSeconds);
            refresh(stepSeconds);
        }
    }

    /**
     * Do what the player asks in the town or in the snowpark, and let the time pass.
     * 
     * @param place Its screen.
     * @param pressed The command of a key, <code>null</code> for none.
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void playPlace(InnerScreen place, Command pressed, double stepSeconds)
    {
        final Command left = place.update(stepSeconds, pressed);
        if (left != null)
        {
            execute(left);
        }
        if (!place.isStanding() && place.isOpen())
        {
            toggle(place);
        }
        if (place.isOpen())
        {
            final boolean lost = places.pass(place, getSeason(), stepSeconds);
            crowd.updateAway(stepSeconds, places.town().isOpen());
            if (lost)
            {
                // The end is told on the map.
                toggle(place);
                return;
            }
            place.setTime(getSeason().getMinute(), elapsed.getMinute());
            final boolean over = confirmation.isOver(elapsed.getTime());
            if (over)
            {
                confirmation.clear();
            }
            final boolean again = save.update(stepSeconds) || over || left != null;
            place.refresh(surroundings.getLight(),
                          planning.getEditor().getResort(),
                          confirmation.getCommand(),
                          save.getWarning(),
                          again);
        }
    }

    /**
     * Tell whether the player places something.
     * 
     * @return <code>true</code> with a tool, on the mountain, in the town or in the snowpark.
     */
    private boolean isPlacing()
    {
        final InnerScreen place = places.getOpen();
        return place == null ? planning.getTool() != Tool.SELECT : place.isPlacing();
    }

    /**
     * Show the town or the snowpark, or the map again.
     * 
     * @param place Its screen, <code>null</code> to place the snowpark on a run.
     */
    private void toggle(InnerScreen place)
    {
        final boolean open = place != null && place.isOpen();
        places.leave();
        confirmation.clear();
        shown.forgetAll();
        if (place == null)
        {
            planning.choose(Tool.SNOWPARK);
        }
        else if (!open)
        {
            planning.choose(Tool.SELECT);
            place.open(getSeason());
            if (places.town().isOpen())
            {
                guide.visit();
            }
        }
    }

    /**
     * Follow the pointer, on the map or over the buttons and the panel.
     * 
     * @param x The column, in pixels of the frame.
     * @param y The line, in pixels of the frame.
     * @param clicked Whether it was pressed in this step.
     * @return The command of the button pressed, <code>null</code> for none.
     */
    private Command point(double x, double y, boolean clicked)
    {
        hud.move(x, y);
        planning.setCloseness(viewer.getCamera().getCloseness());
        if (hand.wasClicked())
        {
            if (loader.getEstate().aim(viewer, hand.getX(), hand.getY()))
            {
                click();
            }
        }
        else if (hud.contains(x, y))
        {
            planning.leave();
            return clicked ? hud.find(x, y) : null;
        }
        else if (!hand.isMoving() && !viewer.getCamera().isMoving())
        {
            loader.getEstate().aim(viewer, x, y);
        }
        return null;
    }

    /**
     * Take the resort the player builds in, and its plan. The day is over the legend, on the side away from the town:
     * lifts start there.
     */
    private void use()
    {
        planning = loader.getEstate().getPlanning();
        shown.follow(planning);
        shown.forgetAll();
        final boolean right = !loader.getEstate().isTownRight();
        hud.setDayPlace(viewer.getX(right ? -DAY_X : DAY_X), right, viewer.getY(-LEGEND), viewer.getBottom());
    }

    /**
     * Follow the map to another resort, of the player or for sale.
     */
    private void follow()
    {
        if (loader.getEstate().follow(viewer.getPanel()))
        {
            use();
            confirmation.clear();
            crowd.leave();
            if (loader.getEstate().getSale() != null && planning.getTool() == Tool.SELECT)
            {
                // The offer is what the player came for.
                planning.choose(Tool.SELECT);
                hud.askRules(false);
            }
        }
    }

    /**
     * Get the panel of the resort the player builds in.
     * 
     * @return The panel, 0 for the first resort.
     */
    private int getUsed()
    {
        return loader.getEstate().getUsed();
    }

    /**
     * Buy the resort shown or merge with it, asked twice: it cannot be undone.
     * 
     * @param command {@link Command#BUY}, {@link Command#MERGE} or {@link Command#OPEN_AREA}.
     */
    private void take(Command command)
    {
        final Sale sale = loader.getEstate().getSale();
        if (sale != null && sale.getOpen().contains(command))
        {
            if (confirmation.getCommand() == command)
            {
                confirmation.clear();
                answers.pay();
                loader.take(command == Command.MERGE);
            }
            else
            {
                confirm(command);
            }
        }
    }

    /**
     * Go on after a map could not be painted: with the one shown, else with the next area.
     */
    private void recover()
    {
        if (planning == null)
        {
            loader.loadNext();
        }
        else
        {
            loader.forgive();
        }
    }

    /**
     * Show what changed, and save it from time to time.
     * 
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void refresh(double stepSeconds)
    {
        follow();
        hud.setTime(getSeason().getMinute(), elapsed.getMinute());
        loader.getWays().show(hud, planning.getTool() != Tool.SELECT);
        hud.setZoom(!viewer.getCamera().isClosest(), !viewer.getCamera().isWhole());
        if (confirmation.isOver(elapsed.getTime()))
        {
            confirmation.clear();
            show();
        }
        if (shown.follow(planning))
        {
            getSeason().refresh();
            viewer.setResort(getUsed(), planning.getEditor().getResort());
        }
        if (!shown.isSame(getSeason()))
        {
            loader.showLooks();
            show();
        }
        guide.meet(crowd.isAsked() || crowd.getFollowed() != null);
        final boolean told = guide.update(stepSeconds, loader.getEstate(), hud);
        if (save.update(stepSeconds) || told || !shown.isSame(planning))
        {
            show();
        }
        guide.follow(stepSeconds, hud, viewer.getCamera(getUsed()));
    }

    /**
     * Make the marks, the buttons and the panel of the current state.
     */
    private void show()
    {
        shown.set(planning, getSeason());
        final Season days = getSeason();
        final SnowDay snow = days.getSnowDay();
        marks.getGauges().setSnow(snow, days.isFlying() ? snow.getClosing() : DayHours.getHour(days.getTime()));
        marks.show(planning, getSeason().getOperation(), getSeason().getNordic().getToday());
        hud.setSale(loader.getEstate().getSale());
        guide.show(hud, planning, getSeason());
        hud.show(planning, getSeason(), confirmation.getCommand(), save.getWarning());
        crowd.show(getSeason(), planning.getEditor().getResort(), planning.getView(), Pages.isRoad(hud));
        hud.showVisitors(getSeason(), crowd.isAsked(), crowd.getFollowed());
        hud.showPageCard(getSeason(), planning.getEditor().getResort());
        guide.place(hud, viewer.getCamera(getUsed()));
    }

    /**
     * Do a command, and answer with a sound.
     * 
     * @param command The command.
     */
    private void execute(Command command)
    {
        answers.remember(planning);
        perform(command);
        answers.answer(command, planning.getChanges());
    }

    /**
     * Do a command.
     * 
     * @param command The command.
     */
    private void perform(Command command)
    {
        switch (command)
        {
            case LIFT, RUN, CANNONS, NORDIC -> planning.choose(command.getTool());
            case REMOVE -> planning.remove(getSeason()::isLiftRemovable,
                                            getSeason()::isRunRemovable,
                                            getSeason().getSnowmaking()::isRemovable,
                                            getSeason().getNordic()::isRemovable);
            case UNDO -> planning.undo();
            case NEW -> setup.open(loader.getRequest(), RandomSource.mix64(elapsed.getSteps()));
            case PAUSE -> getSeason().togglePause();
            case CLOSER, FARTHER, LEFTWARD, RIGHTWARD, ACROSS, EVENT_FOLD -> look(command);
            case SLOW, MEDIUM, FAST, FASTEST -> getSeason().setSpeed(command.getSpeed());
            default -> shape(command);
        }
    }

    /**
     * Show the visitors, end the game, or give what is drawn or selected a level, a type or a mode.
     * 
     * @param command The command.
     */
    private void shape(Command command)
    {
        switch (command)
        {
            case TOWN, SNOWPARK, PARK_MOVE -> toggle(places.find(command, getSeason()));
            case VISITORS, BUDGET, STAFF, ACCESS, STAMPS, SCHOOL, RULES, SOUND -> showPage(command);
            case STAFF_BEFORE, STAFF_NEXT -> hud.turnStaff(command == Command.STAFF_NEXT ? 1 : -1);
            case EXIT -> end();
            case BUY, MERGE, OPEN_AREA -> take(command);
            case LINK -> getSeason().getLink().toggle();
            case GREEN, BLUE, RED, BLACK, ROUTE -> planning.setGrade(command.getGrade(), getSeason()::isRunRemovable);
            case SUGGESTED ->
            {
                planning.setGrade(null, getSeason()::isRunRemovable);
                planning.setLiftType(null, getSeason()::isLiftRemovable);
            }
            default -> change(command);
        }
    }

    /**
     * Give what is drawn or selected a type of lift, a model or a mode of snow cannons.
     * 
     * @param command The command.
     */
    private void change(Command command)
    {
        if (command.getCannonType() != null)
        {
            planning.setCannonType(command.getCannonType(), getSeason().getSnowmaking()::isRemovable);
        }
        else if (command.getCannonMode() != null)
        {
            planning.setCannonMode(command.getCannonMode());
        }
        else if (answers.execute(command) || guide.execute(command))
        {
            shown.forget();
        }
        else if (!ManualControl.execute(command, planning, getSeason()))
        {
            planning.setLiftType(command.getLiftType(), getSeason()::isLiftRemovable);
        }
    }

    /**
     * Look closer or from farther, around what the player looks at, at the resort beside, or at what happens.
     * 
     * @param command The command.
     */
    private void look(Command command)
    {
        switch (command)
        {
            case CLOSER -> hand.zoom(1);
            case FARTHER -> hand.zoom(-1);
            case LEFTWARD -> loader.getWays().go(-1);
            case RIGHTWARD -> loader.getWays().go(1);
            case EVENT_FOLD ->
            {
                hud.foldEvent();
                show();
            }
            default -> loader.getWays().cross();
        }
    }

    /**
     * End the game if the player can. The days would be lost as well: it must always be asked twice.
     */
    private void end()
    {
        if (exit && (confirmation.getCommand() == Command.EXIT || save.save()))
        {
            context.getWiring().stop();
        }
        else if (exit)
        {
            confirm(Command.EXIT);
        }
    }

    /**
     * Wait for a command to be asked again.
     * 
     * @param command The command.
     */
    private void confirm(Command command)
    {
        confirmation.ask(command, elapsed.getTime());
        show();
    }

}
