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
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.TownHud;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.season.Site;
import com.b3dgs.snowcracy.town.Cell;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownEditor;
import com.b3dgs.snowcracy.town.TownPlanning;
import com.b3dgs.snowcracy.town.TownProblem;
import com.b3dgs.snowcracy.townview.TownView;
import com.b3dgs.snowcracy.viewer.Workers;

/**
 * The town of the resort: its streets and its buildings.
 */
final class TownScreen extends InnerScreen
{
    /** Draws the town. */
    private final TownView view;
    /** The buttons and the panels. */
    private final TownHud hud;
    /** What the player does in the town, <code>null</code> before it was seen. */
    private TownPlanning planning;
    /** The snow groomers. */
    private Fleet fleet;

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
    TownScreen(GameContext context,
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
             new TownView(context.getOptions().shaders(), context.getRenderer().getTextureStore(), workers),
             new TownHud(context.getOptions().shaders(),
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
     * @param view Draws the town.
     * @param hud The buttons and the panels.
     */
    private TownScreen(GameContext context, InputState input, Soundscape sounds, TownView view, TownHud hud)
    {
        super(context, input, sounds, view.getCamera(), hud);
        this.view = view;
        this.hud = hud;
    }

    /**
     * Get what the player does in the town.
     * 
     * @return The planning, <code>null</code> before the town was seen.
     */
    TownPlanning getPlanning()
    {
        return planning;
    }

    /**
     * Get what draws the town.
     * 
     * @return The view.
     */
    TownView getView()
    {
        return view;
    }

    @Override
    boolean enter(Season days)
    {
        fleet = days.getOperation().getCare().getFleet();
        final TownEditor town = days.getTownEditor();
        final boolean other = planning == null || planning.getTown() != town;
        if (other)
        {
            planning = new TownPlanning(town);
        }
        view.getLife().clear();
        return other;
    }

    @Override
    void live(Season days, double stepSeconds)
    {
        view.getMoment().read(days);
        view.getLife().update(planning.getTown(), view.getMoment(), stepSeconds);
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
            case ROAD, RUN -> planning.chooseRoad();
            case REMOVE -> planning.remove(days.getRules().calendar().works().contains(days.getDate()));
            case UNDO -> planning.undo();
            case BUDGET, SCHOOL -> toggleCard(command);
            case GROOMER_BUY -> buy(days);
            case GROOMER_SELL ->
            {
                fleet.sell();
                days.refresh();
            }
            default -> done = choose(command.getStructure());
        }
        return done;
    }

    /**
     * Buy a snow groomer, or tell why it cannot be.
     * 
     * @param days The days.
     */
    private void buy(Season days)
    {
        if (fleet.buy())
        {
            days.refresh();
        }
        else
        {
            planning.refuse(fleet.hasPlace() ? TownProblem.MONEY : TownProblem.NO_GARAGE);
        }
    }

    /**
     * Take a building in hand.
     * 
     * @param structure The building, <code>null</code> for a button of something else.
     * @return <code>true</code> if there is one.
     */
    private boolean choose(StructureType structure)
    {
        if (structure != null)
        {
            planning.choose(structure);
        }
        return structure != null;
    }

    @Override
    boolean isOwn(Command command)
    {
        return command.isOfTown();
    }

    @Override
    int getChanges()
    {
        return planning.getTown().getChanges() + fleet.getChanges();
    }

    @Override
    int getRevision()
    {
        return planning.getRevision();
    }

    @Override
    void show(Season days, Light light)
    {
        final Site site = days.getSites().town();
        view.update(planning.getTown(), days.getSnowpack().getDepth(site.altitude(), site.exposure()), light);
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
        return true;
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
