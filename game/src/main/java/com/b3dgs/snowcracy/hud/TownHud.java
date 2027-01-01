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
import com.b3dgs.lionengine.render.TextureStore;
import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.audio.Volumes;
import com.b3dgs.snowcracy.fleet.Fleet;
import com.b3dgs.snowcracy.overlay.Fonts;
import com.b3dgs.snowcracy.resort.Resort;
import com.b3dgs.snowcracy.season.Season;
import com.b3dgs.snowcracy.town.Structure;
import com.b3dgs.snowcracy.town.StructureType;
import com.b3dgs.snowcracy.town.TownPlanning;

/**
 * The buttons and the panels over the town: its streets and its buildings.
 */
public final class TownHud extends InnerHud
{
    /** The text of the panel. */
    private final TownText lines;
    /** The text of the card. */
    private final TownCardText card;
    /** What the player does. */
    private TownPlanning planning;
    /** The snow groomers. */
    private Fleet fleet;

    /**
     * Create the buttons and the panels.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param volumes The volumes.
     * @param exit Whether there is a button that ends the game.
     */
    public TownHud(Resources resources,
                   TextureStore textures,
                   Fonts fonts,
                   StringTable strings,
                   Volumes volumes,
                   boolean exit)
    {
        this(resources, textures, fonts, strings, volumes, exit, new TownCardText(strings));
    }

    /**
     * Create the buttons and the panels with a card.
     * 
     * @param resources The game resources.
     * @param textures The textures of the renderer.
     * @param fonts The fonts.
     * @param strings The texts.
     * @param volumes The volumes.
     * @param exit Whether there is a button that ends the game.
     * @param card The text of the card.
     */
    private TownHud(Resources resources, // CHECKSTYLE IGNORE LINE: ParameterNumber|TrailingComment
                    TextureStore textures,
                    Fonts fonts,
                    StringTable strings,
                    Volumes volumes,
                    boolean exit,
                    TownCardText card)
    {
        super(resources,
              textures,
              fonts,
              strings,
              volumes,
              new Content(Command.getTownTools(exit), Command.BUILDINGS, card));
        this.card = card;
        lines = new TownText(strings);
    }

    /**
     * Show what the player does, and the day.
     * 
     * @param current What the player does in the town.
     * @param season The days.
     * @param resort The resort.
     * @param confirmed The command to ask again before it is done, <code>null</code> for none.
     * @param warning The key of a warning, <code>null</code> for none.
     */
    public void show(TownPlanning current, Season season, Resort resort, Command confirmed, String warning)
    {
        planning = current;
        fleet = season.getOperation().getCare().getFleet();
        show(season, resort, confirmed, warning);
    }

    @Override
    List<String> getLines(Season season, Resort resort, String warning)
    {
        return lines.getLines(planning, season, resort, warning);
    }

    @Override
    boolean isPlacing()
    {
        return planning.isPlacing();
    }

    @Override
    boolean isHeld(Command command)
    {
        return command == Command.ROAD && planning.isRoad()
               || command.getStructure() != null && command.getStructure() == planning.getType();
    }

    @Override
    boolean isOn(Command command)
    {
        return switch (command)
        {
            case REMOVE -> planning.getSelected() != null;
            case UNDO -> planning.getTown().isUndoable();
            case GROOMER_BUY -> fleet.isBuyable();
            case GROOMER_SELL -> fleet.getCount() > 0;
            default -> true;
        };
    }

    @Override
    boolean isPresent(Command command)
    {
        final Structure selected = planning.getSelectedStructure();
        // One is sold from its garage.
        return command != Command.GROOMER_SELL
               || selected != null && selected.type() == StructureType.GROOMER_GARAGE;
    }

    @Override
    void read(Season season)
    {
        card.read(planning, season);
    }
}
