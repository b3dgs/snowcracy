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
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.map.Start;
import com.b3dgs.snowcracy.overlay.Caption;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.overlay.MapOverlay;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.planning.PlanningMarks;
import com.b3dgs.snowcracy.planning.Tool;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.SeasonRules;
import com.b3dgs.snowcracy.strings.Strings;

/**
 * The initial scene: the piste map of a random ski area, on which the player places lifts and runs. The map is painted
 * on a loading worker behind a notice, and the one shown stays until the next one is ready.
 */
public final class MapScene implements Scene // CHECKSTYLE IGNORE LINE: ClassDataAbstractionCoupling|TrailingComment
{
    /** The first area shown. */
    static final long FIRST_SEED = 38;
    /** How long a command that loses the plan waits to be asked again, in seconds. */
    static final double CONFIRMATION = 4;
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
    /** The texts. */
    private final StringTable strings;
    /** The fonts. */
    private final Fonts fonts;
    /** What the player asks. */
    private final InputState input = new InputState(Controls.createBindings());
    /** Prepares the maps. */
    private final MapLoader loader;
    /** The marks over the map. */
    private final PlanningMarks marks = new PlanningMarks();
    /** Draws the marks, the plates and the dots of the notices. */
    private Shapes shapes;
    /** The buttons and the panel. */
    private Hud hud;
    /** Shown while a map is painted. */
    private Notice drawing;
    /** Shown when a map could not be painted. */
    private Notice failed;
    /** Tells when the display has another size. */
    private SurfaceWatch surface;
    /** The place of the map. */
    private PictureFrame frame;
    /** What the player does on the map, <code>null</code> before the first one. */
    private Planning planning;
    /** The state of the planning the marks and the buttons show. */
    private int shown;
    /** The state of the days the marks and the panels show. */
    private int seen;
    /** The changes of the resort the map shows. */
    private int drawn;
    /** The command to ask again before it is done, <code>null</code> for none. */
    private Command confirmed;
    /** When the confirmation is forgotten, in seconds since the start. */
    private double confirmationEnd;
    /** The area of the last map asked. */
    private long seed = FIRST_SEED;
    /** What was on the last map asked. */
    private Start start = Start.EMPTY;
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
        this(context, MapSource.GAME);
    }

    /**
     * Create the scene in its initial state with other maps.
     * 
     * @param context What the launcher gives the game.
     * @param source Gives the areas.
     */
    MapScene(GameContext context, MapSource source)
    {
        super();
        this.context = context;
        final Resources resources = context.getOptions().shaders();
        strings = Strings.load(resources, Locale.getDefault().getLanguage());
        fonts = Fonts.load(resources);
        loader = new MapLoader(context,
                               source,
                               SeasonRules.load(resources),
                               new MapOverlay(fonts, strings),
                               this::open);
    }

    /**
     * Enter the scene: the frame takes the size of the surface, one pixel of the frame per pixel of the display.
     */
    @Override
    public void enter()
    {
        surface = new SurfaceWatch(context.getPlatform());
        shapes = new Shapes(getTextures());
        hud = new Hud(context.getOptions().shaders(), getTextures(), fonts, strings);
        fit();
        context.addInput(input);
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
            loader.load(seed, start, frame);
        }
        else if (surface.update(stepSeconds))
        {
            resize();
        }
        else if (!loader.isPending())
        {
            play(stepSeconds);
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
        if (loader.getTexture() != null)
        {
            commands.add(loader.getTexture().intValue(), 0, 0, frame.width(), frame.height())
                    .position(frame.x(), frame.y())
                    .scale(frame.scale(), frame.scale());
        }
        if (loader.isPending())
        {
            drawing.draw(commands, shapes, time);
        }
        else
        {
            if (planning != null)
            {
                marks.draw(commands, shapes);
                hud.draw(commands, shapes);
            }
            if (loader.isFailed())
            {
                failed.draw(commands, shapes, -1);
            }
        }
    }

    /**
     * Leave the scene: a map still being painted is forgotten.
     */
    @Override
    public void exit()
    {
        context.getWiring().removeInput(input);
        close();
        hud.close();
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
        return loader.getTexture() != null;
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
     * Get the place of the map.
     * 
     * @return The place.
     */
    PictureFrame getFrame()
    {
        return frame;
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
        frame = PictureFrame.of(platform.getLogicalWidth(), platform.getLogicalHeight());
        drawing = createNotice("map.drawing");
        failed = createNotice("map.failed");
    }

    /**
     * Release what depends on the size of the frame, and forget the map being painted.
     */
    private void close()
    {
        loader.clear();
        failed.close();
        drawing.close();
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
            loader.load(seed, start, frame);
        }
        else
        {
            loader.resize(frame);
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
            drawn = planning.getChanges();
        }
        else
        {
            planning.setView(loader.getView());
        }
        final double unit = loader.getView().getUnit() * frame.scale();
        marks.setPlace(frame.x(), frame.y(), frame.scale());
        hud.setPlace(context.getPlatform().getLogicalWidth(),
                     context.getPlatform().getLogicalHeight(),
                     frame.x() + PANEL_X * unit,
                     frame.y() + PANEL_Y * unit);
        placeDay(unit);
        confirmed = null;
        show();
    }

    /**
     * Place the day over the legend of the map, on the side away from the town: lifts start there.
     * 
     * @param unit The size of a unit of the marks of the map, in pixels of the frame.
     */
    private void placeDay(double unit)
    {
        final boolean right = !loader.isTownRight();
        final double width = (double) frame.width() * frame.scale();
        final double bottom = frame.y() + (double) frame.height() * frame.scale();
        hud.setDayPlace(right ? frame.x() + width - DAY_X * unit : frame.x() + DAY_X * unit,
                        right,
                        bottom - LEGEND * unit,
                        bottom);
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
        else if (planning != null)
        {
            final Command pointed = point(input.getPointerX(0), input.getPointerY(0), clicked);
            if (input.wasPressed(Controls.CANCEL))
            {
                planning.cancel();
            }
            if (pointed != null || pressed != null)
            {
                execute(pointed == null ? pressed : pointed);
            }
            if (!loader.isPending())
            {
                getSeason().update(stepSeconds, planning.getTool() != Tool.SELECT);
                refresh();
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
        if (hud.contains(x, y))
        {
            planning.leave();
            return clicked ? hud.find(x, y) : null;
        }
        planning.move(frame.getPictureX(x), frame.getPictureY(y));
        if (clicked)
        {
            planning.click();
        }
        return null;
    }

    /**
     * Go on after a map could not be painted: with the one shown, else with the next area.
     */
    private void recover()
    {
        if (planning == null)
        {
            seed++;
            loader.load(seed, start, frame);
        }
        else
        {
            loader.forgive();
        }
    }

    /**
     * Show what changed.
     */
    private void refresh()
    {
        if (confirmed != null && time > confirmationEnd)
        {
            confirmed = null;
            show();
        }
        if (planning.getChanges() != drawn)
        {
            drawn = planning.getChanges();
            getSeason().refresh();
            loader.redraw();
        }
        if (getSeason().getRevision() != seen)
        {
            loader.followSnow();
            show();
        }
        if (planning.getRevision() != shown)
        {
            show();
        }
    }

    /**
     * Make the marks, the buttons and the panel of the current state.
     */
    private void show()
    {
        shown = planning.getRevision();
        seen = getSeason().getRevision();
        marks.show(planning, getSeason().getOperation());
        hud.show(planning, getSeason(), start, confirmed);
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
            case REMOVE -> planning.remove(getSeason()::isLiftRemovable, getSeason()::isRunRemovable);
            case UNDO -> planning.undo();
            case NEXT, START -> leave(command);
            case PAUSE -> getSeason().togglePause();
            case SLOW, MEDIUM, FAST -> getSeason().setSpeed(command.getSpeed());
            default -> shape(command);
        }
    }

    /**
     * Give what is drawn or selected a level, a type, a turn or a mid station.
     * 
     * @param command The command.
     */
    private void shape(Command command)
    {
        switch (command)
        {
            case MIDDLE -> planning.toggleMiddle(getSeason()::isLiftRemovable);
            case GREEN, BLUE, RED, BLACK -> planning.setGrade(command.getGrade());
            case SUGGESTED ->
            {
                planning.setGrade(null);
                planning.setLiftType(null, getSeason()::isLiftRemovable);
            }
            default -> planning.setLiftType(command.getLiftType(), getSeason()::isLiftRemovable);
        }
    }

    /**
     * Leave the area for another one, or for the same one with the other start. What the player planned would be lost:
     * the command must then be asked twice.
     * 
     * @param command The command.
     */
    private void leave(Command command)
    {
        if (planning.getEditor().isChanged() && confirmed != command)
        {
            confirmed = command;
            confirmationEnd = time + CONFIRMATION;
            show();
        }
        else
        {
            if (command == Command.NEXT)
            {
                seed++;
            }
            else
            {
                start = start == Start.EMPTY ? Start.DEVELOPED : Start.EMPTY;
            }
            loader.load(seed, start, frame);
        }
    }
}
