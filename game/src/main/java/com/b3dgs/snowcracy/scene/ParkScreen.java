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

import com.b3dgs.lionengine.StringTable;
import com.b3dgs.lionengine.composition.GameContext;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.render.CommandBuffer;
import com.b3dgs.lionengine.render.Shapes;
import com.b3dgs.snowcracy.audio.Soundscape;
import com.b3dgs.snowcracy.daylight.Light;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.ParkHud;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.parkview.ParkView;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.snowpark.Feature;
import com.b3dgs.snowcracy.snowpark.ParkEditor;
import com.b3dgs.snowcracy.snowpark.ParkPlanning;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.townlife.Moment;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * The snowpark of the resort: its rails, its jumps and its halfpipe.
 */
final class ParkScreen extends InnerScreen
{
    /** Draws the snowpark. */
    private final ParkView view;
    /** The buttons and the panels. */
    private final ParkHud hud;
    /** The hour and the people. */
    private final Moment moment = new Moment();
    /** What the player does in the snowpark, <code>null</code> before it was seen. */
    private ParkPlanning planning;

    /**
     * Create the screen, which is not shown.
     * 
     * @param context What the launcher gives the game.
     * @param workers Make the pictures.
     * @param input What the player asks.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param sounds Plays what is heard.
     * @param exit Whether the player can end the game.
     */
    ParkScreen(GameContext context,
               Workers workers,
               InputState input,
               Fonts fonts,
               StringTable strings,
               Soundscape sounds,
               boolean exit)
    {
        this(context,
             input,
             sounds,
             new ParkView(context.getOptions().shaders(), context.getRenderer().getTextureStore(), workers),
             new ParkHud(context.getOptions().shaders(),
                         context.getRenderer().getTextureStore(),
                         fonts,
                         strings,
                         sounds.getVolumes(),
                         exit));
    }

    /**
     * Create the screen with its view and its buttons.
     * 
     * @param context What the launcher gives the game.
     * @param input What the player asks.
     * @param sounds Plays what is heard.
     * @param view Draws the snowpark.
     * @param hud The buttons and the panels.
     */
    private ParkScreen(GameContext context, InputState input, Soundscape sounds, ParkView view, ParkHud hud)
    {
        super(context, input, sounds, view.getCamera(), hud);
        this.view = view;
        this.hud = hud;
    }

    /**
     * Get what the player does in the snowpark.
     * 
     * @return The planning, <code>null</code> before the snowpark was seen.
     */
    ParkPlanning getPlanning()
    {
        return planning;
    }

    /**
     * Get what draws the snowpark.
     * 
     * @return The view.
     */
    ParkView getView()
    {
        return view;
    }

    @Override
    boolean enter(Season days)
    {
        final ParkEditor park = days.getPark().getEditor();
        final boolean other = planning == null || planning.getPark() != park;
        if (other)
        {
            planning = new ParkPlanning(park);
        }
        view.getLife().look();
        return other;
    }

    @Override
    void live(Season days, double stepSeconds)
    {
        moment.read(days);
        view.getLife()
            .update(days.getPark().getToday(),
                    planning.getPark().getPlan(),
                    moment,
                    days.getVisitors(),
                    stepSeconds);
    }

    @Override
    void aim(double x, double y)
    {
        final Cell cell = view.getCamera().getCell(x, y);
        if (cell == null)
        {
            planning.leave();
        }
        else
        {
            planning.move(cell.tx(), cell.ty());
        }
    }

    @Override
    void release()
    {
        planning.leave();
    }

    @Override
    void click(ActionSounds answers)
    {
        answers.click(planning);
    }

    @Override
    void cancel()
    {
        planning.cancel();
    }

    @Override
    boolean perform(Command command, Season days)
    {
        boolean done = true;
        switch (command)
        {
            case REMOVE -> planning.remove();
            case UNDO -> planning.undo();
            case BUDGET -> toggleCard(command);
            default -> done = choose(command.getFeature());
        }
        return done;
    }

    /**
     * Take a feature in hand.
     * 
     * @param feature The feature, <code>null</code> for a button of something else.
     * @return <code>true</code> if there is one.
     */
    private boolean choose(Feature feature)
    {
        if (feature != null)
        {
            planning.choose(feature);
        }
        return feature != null;
    }

    @Override
    boolean isOwn(Command command)
    {
        return command.isOfPark();
    }

    @Override
    int getChanges()
    {
        return planning.getPark().getChanges();
    }

    @Override
    int getRevision()
    {
        return planning.getRevision();
    }

    @Override
    void show(Season days, Light light)
    {
        view.update(planning.getPark(), days.getPark().getToday(), light);
    }

    @Override
    void showHud(Season days, Resort resort, Command confirmed, String warning)
    {
        hud.show(planning, days, resort, confirmed, warning);
    }

    @Override
    boolean isPlacing()
    {
        return planning.isPlacing();
    }

    @Override
    boolean isStanding()
    {
        return planning.getPark().isPlaced();
    }

    @Override
    boolean isReady()
    {
        return view.isReady();
    }

    @Override
    void draw(CommandBuffer commands, Shapes shapes)
    {
        view.draw(commands, shapes, planning);
    }

    @Override
    void close()
    {
        view.close();
        super.close();
    }
}
