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
import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.hud.SetupPanel;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.PlanningMarks;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.resort.ResortEditor;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.setup.NewGame;
import com.b3dgs.snowcracy.strings.Strings;
import com.b3dgs.snowcracy.viewer.MapViewer;
import com.b3dgs.snowcracy.viewer.Workers;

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
    /** The smallest size of the letters of a notice, in pixels. */
    private static final int MIN_LETTER = 14;
    /** The height of the frame for a letter of a notice. */
    private static final int LETTERS = 40;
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
    /** The skiers, <code>null</code> before the scene is entered. */
    private CrowdLayer crowd;
    /** The town, <code>null</code> before the scene is entered. */
    private TownScreen town;
    /** Shown while a map is painted, and when it could not be. */
    private Notices notices;
    /** Tells when the display has another size. */
    private SurfaceWatch surface;
    /** What the player does on the map, <code>null</code> before the first one. */
    private Planning planning;
    /** What the marks, the buttons and the panels show. */
    private final Shown shown = new Shown();
    /** The clock of the player. */
    private final WallClock clock = new WallClock();
    /** The command to ask again before it is done. */
    private final Confirmation confirmation = new Confirmation();
    /** Number of update steps since the start. */
    private long steps;
    /** Simulated time since the start, in seconds. */
    private double time;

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
        loader = new MapLoader(context, workers, source, strings, fonts, pictures ->
        {
            // Shown on any area: ready before the first one is painted.
            surroundings = new Surroundings(pictures.weather(), context.getRenderer(), getViewer().getCamera());
            hud.getIcons().add(pictures.buttons());
        }, this::open);
        loader.getPanels().setListener((ground, panel) ->
        {
            surroundings.unfold(ground, getViewer().getCamera(panel), panel);
            loader.getWays().reach(panel);
        });
        save = new AutoSave(context, loader);
        viewer = loader.getViewer();
        hand = new MapHand(viewer.getCamera(), this::isFree);
    }

    /**
     * Enter the scene: the frame takes the size of the surface, one pixel of the frame per pixel of the display.
     */
    @Override
    public void enter()
    {
        surface = new SurfaceWatch(context.getPlatform());
        shapes = new Shapes(getTextures());
        hud = new Hud(context.getOptions().shaders(), getTextures(), fonts, strings, exit);
        final NewGame game = new NewGame();
        setup = new SetupScreen(game,
                                new SetupPanel(context.getOptions().shaders(), getTextures(), fonts, strings, game));
        crowd = new CrowdLayer(context.getOptions().shaders(), getTextures());
        town = new TownScreen(context, workers, input, fonts, strings, exit);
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
        steps++;
        time += stepSeconds;
        if (steps == START_STEP)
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
                surroundings.update(stepSeconds, getSeason(), isPlacing());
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
        if (town.isOpen() && !loader.isPending() && !loader.isFailed())
        {
            renderTown(commands, alpha);
        }
        else
        {
            renderMap(commands, alpha);
        }
    }

    /**
     * Draw the town in place of the map.
     * 
     * @param commands The frame.
     * @param alpha The share of a step elapsed since the last update, from 0 to 1.
     */
    private void renderTown(CommandBuffer commands, double alpha)
    {
        if (town.getView().isReady())
        {
            town.draw(commands, shapes);
            surroundings.drawFront(commands, alpha);
        }
        else
        {
            notices.drawing().draw(commands, shapes, time);
        }
        town.drawHud(commands, shapes);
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
            viewer.drawResort(commands);
            if (!viewer.isTurned())
            {
                crowd.draw(commands, shapes, viewer.getCamera());
            }
            surroundings.drawFront(commands, alpha);
        }
        if (loader.isPending())
        {
            if (viewer.isOpen())
            {
                viewer.drawPlates(commands);
            }
            notices.drawing().draw(commands, shapes, time);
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
        if (!viewer.isTurned())
        {
            marks.draw(commands, shapes, viewer.getCamera());
        }
        viewer.drawPlates(commands);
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
        close();
        if (surroundings != null)
        {
            surroundings.release();
        }
        hud.close();
        setup.release();
        town.close();
        crowd.close();
        shapes.close();
    }

    /**
     * Get the number of update steps since the start.
     * 
     * @return The step count.
     */
    public long getSteps()
    {
        return steps;
    }

    /**
     * Get the simulated time since the start.
     * 
     * @return The time in seconds.
     */
    public double getTime()
    {
        return time;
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
        return loader.getSeason();
    }

    /**
     * Get the town.
     * 
     * @return Its screen.
     */
    TownScreen getTown()
    {
        return town;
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
     * Tell whether a pointer is on the map.
     * 
     * @param pointer The index of the pointer.
     * @return <code>false</code> if it is on a button or on a panel.
     */
    private boolean isFree(int pointer)
    {
        return !hud.contains(input.getPointerX(pointer), input.getPointerY(pointer));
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
        town.fit();
        notices = new Notices(createNotice("map.drawing"), createNotice("map.failed"));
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
     * Create a notice.
     * 
     * @param key The key of its text.
     * @return The notice.
     */
    private Notice createNotice(String key)
    {
        final int size = Math.max(MIN_LETTER, context.getPlatform().getLogicalHeight() / LETTERS);
        return new Notice(getTextures(), new Caption(fonts.bold(), strings.get(key), size, GROUND));
    }

    /**
     * Take the area or the view that is ready.
     */
    private void open()
    {
        if (planning == null || planning.getEditor() != loader.getMap().getEditor())
        {
            planning = new Planning(loader.getMap().getEditor(), loader.getView());
            shown.follow(planning);
            viewer.getCamera().reset();
            town.leave();
        }
        else
        {
            planning.setView(loader.getView());
        }
        surroundings.open(loader, context.getPlatform().getLogicalWidth(), context.getPlatform().getLogicalHeight());
        hud.setPlace(context.getPlatform().getLogicalWidth(),
                     context.getPlatform().getLogicalHeight(),
                     viewer.getX(PANEL_X),
                     viewer.getY(PANEL_Y));
        // The day is over the legend, on the side away from the town: lifts start there.
        final boolean right = !loader.isTownRight();
        hud.setDayPlace(viewer.getX(right ? -DAY_X : DAY_X), right, viewer.getY(-LEGEND), viewer.getBottom());
        confirmation.clear();
        setup.setFrame(hud.getLetter(),
                       context.getPlatform().getLogicalWidth(),
                       context.getPlatform().getLogicalHeight());
        save.save();
        show();
        loader.getWays().forget();
    }

    /**
     * Click on the map: with no tool, the skiers come before the lifts and runs.
     */
    private void click()
    {
        if (planning.getTool() == Tool.SELECT && crowd.click(hand.getX(), hand.getY(), viewer.getCamera()))
        {
            // Nothing else stays selected.
            planning.choose(Tool.SELECT);
        }
        else
        {
            planning.click();
        }
        shown.forget();
    }

    /**
     * Show or hide the figures of the visitors.
     */
    private void showCrowd()
    {
        planning.choose(Tool.SELECT);
        crowd.toggle();
        hud.askBudget(false);
        shown.forget();
    }

    /**
     * Show or hide the budget, in the place of the visitors.
     */
    private void showBudget()
    {
        planning.choose(Tool.SELECT);
        hud.askBudget(crowd.hide() || !hud.isBudgetAsked());
        shown.forget();
    }

    /**
     * Show or hide what the game does by itself, in the place of the visitors and of the budget.
     */
    private void showRules()
    {
        planning.choose(Tool.SELECT);
        crowd.hide();
        hud.askRules(!hud.isRulesAsked());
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
        else if (planning != null && town.isOpen())
        {
            playTown(pressed, stepSeconds);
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
        if (confirmation.isOver(time))
        {
            confirmation.clear();
            setup.confirm(null);
        }
        if (setup.update(input, stepSeconds))
        {
            if (isPlayed() && confirmation.getCommand() != Command.SETUP_START)
            {
                confirmation.ask(Command.SETUP_START, time);
                setup.confirm(Command.SETUP_START);
            }
            else
            {
                setup.close();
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
            getSeason().update(stepSeconds, planning.getTool() != Tool.SELECT);
            crowd.update(stepSeconds);
            refresh(stepSeconds);
        }
    }

    /**
     * Do what the player asks in the town, and let the time pass.
     * 
     * @param pressed The command of a key, <code>null</code> for none.
     * @param stepSeconds The duration of the step, in seconds.
     */
    private void playTown(Command pressed, double stepSeconds)
    {
        final Command left = town.update(stepSeconds, pressed);
        if (left != null)
        {
            execute(left);
        }
        if (town.isOpen())
        {
            getSeason().update(stepSeconds, town.getPlanning().isPlacing());
            clock.update(stepSeconds);
            town.setTime(getSeason().getMinute(), clock.getMinute());
            final boolean over = confirmation.isOver(time);
            if (over)
            {
                confirmation.clear();
            }
            final boolean again = save.update(stepSeconds) || over || left != null;
            town.refresh(surroundings.getLight(),
                         planning.getEditor().getResort(),
                         confirmation.getCommand(),
                         save.getWarning(),
                         again);
        }
    }

    /**
     * Tell whether the player places something.
     * 
     * @return <code>true</code> with a tool, on the mountain or in the town.
     */
    private boolean isPlacing()
    {
        return town.isOpen() ? town.getPlanning().isPlacing() : planning.getTool() != Tool.SELECT;
    }

    /**
     * Show the town, or the map again.
     */
    private void toggleTown()
    {
        if (town.isOpen())
        {
            town.leave();
        }
        else
        {
            planning.choose(Tool.SELECT);
            town.open(getSeason());
        }
        confirmation.clear();
        shown.forgetAll();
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
            if (aim(hand.getX(), hand.getY()))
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
            aim(x, y);
        }
        return null;
    }

    /**
     * Point at the map, unless it is on the area of a neighbor.
     * 
     * @param x The column of the pointer.
     * @param y The line of the pointer.
     * @return <code>true</code> if it is on the area of the player.
     */
    private boolean aim(double x, double y)
    {
        final double column = viewer.getCamera().getPictureX(x);
        final boolean beside = column < 0 && viewer.isUnfolded(-1)
                               || column >= loader.getView().getWidth() && viewer.isUnfolded(1);
        final boolean mine = !beside && !viewer.isTurned();
        if (mine)
        {
            planning.move(column, viewer.getCamera().getPictureY(y));
        }
        else
        {
            planning.leave();
        }
        return mine;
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
        clock.update(stepSeconds);
        hud.setTime(getSeason().getMinute(), clock.getMinute());
        loader.getWays().show(hud, planning.getTool() != Tool.SELECT);
        hud.setZoom(!viewer.getCamera().isClosest(), !viewer.getCamera().isWhole());
        if (confirmation.isOver(time))
        {
            confirmation.clear();
            show();
        }
        if (shown.follow(planning))
        {
            getSeason().refresh();
            viewer.setResort(planning.getEditor().getResort());
        }
        if (!shown.isSame(getSeason()))
        {
            viewer.setLook(MapLoader.getLook(getSeason()));
            show();
        }
        if (save.update(stepSeconds) || !shown.isSame(planning))
        {
            show();
        }
    }

    /**
     * Make the marks, the buttons and the panel of the current state.
     */
    private void show()
    {
        shown.set(planning, getSeason());
        marks.show(planning, getSeason().getOperation());
        hud.show(planning, getSeason(), confirmation.getCommand(), save.getWarning());
        crowd.show(getSeason(), loader.getView());
        hud.showVisitors(getSeason(), crowd.isAsked(), crowd.getFollowed());
        hud.showBudget(getSeason(), planning.getEditor().getResort());
    }

    /**
     * Do a command.
     * 
     * @param command The command.
     */
    private void execute(Command command)
    {
        switch (command)
        {
            case LIFT -> planning.choose(Tool.LIFT);
            case RUN -> planning.choose(Tool.RUN);
            case CANNONS -> planning.choose(Tool.CANNONS);
            case REMOVE -> planning.remove(getSeason()::isLiftRemovable,
                                            getSeason()::isRunRemovable,
                                            getSeason()::isCannonRemovable);
            case UNDO -> planning.undo();
            case NEW -> setup.open(loader.getRequest(), RandomSource.mix64(steps));
            case PAUSE -> getSeason().togglePause();
            case CLOSER, FARTHER, LEFTWARD, RIGHTWARD, ACROSS -> look(command);
            case DAY, SEASON, SLOW, MEDIUM, FAST, FASTEST -> run(command);
            default -> shape(command);
        }
    }

    /**
     * Live the season or the day, or give the time its speed.
     * 
     * @param command The command.
     */
    private void run(Command command)
    {
        switch (command)
        {
            case DAY -> getSeason().setRhythm(Rhythm.DAY);
            case SEASON -> getSeason().setRhythm(Rhythm.SEASON);
            default -> getSeason().setSpeed(command.getSpeed());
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
            case TOWN -> toggleTown();
            case VISITORS -> showCrowd();
            case BUDGET -> showBudget();
            case RULES -> showRules();
            case EXIT -> end();
            case GREEN, BLUE, RED, BLACK -> planning.setGrade(command.getGrade());
            case SUGGESTED ->
            {
                planning.setGrade(null);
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
            planning.setCannonType(command.getCannonType(), getSeason()::isCannonRemovable);
        }
        else if (command.getCannonMode() != null)
        {
            planning.setCannonMode(command.getCannonMode());
        }
        else if (!ManualControl.execute(command, planning, getSeason()))
        {
            planning.setLiftType(command.getLiftType(), getSeason()::isLiftRemovable);
        }
    }

    /**
     * Look closer or from farther, around what the player looks at, or at the resort beside.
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
        confirmation.ask(command, time);
        show();
    }

    /**
     * Check if the player has something to lose on this area.
     * 
     * @return <code>true</code> if something was changed, or if a resort has already lived.
     */
    private boolean isPlayed()
    {
        final ResortEditor editor = planning.getEditor();
        return editor.isChanged() || getSeason().getTownEditor().isChanged()
               || getSeason().isStarted() && !editor.getResort().lifts().isEmpty();
    }
}
