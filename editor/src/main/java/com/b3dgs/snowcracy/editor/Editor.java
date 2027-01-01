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
package com.b3dgs.snowcracy.editor;

import com.b3dgs.lionengine.editor.EditorExtension;
import com.b3dgs.lionengine.editor.EditorRegistry;
import com.b3dgs.lionengine.editor.swing.SwingLauncher;
import com.b3dgs.snowcracy.Game;
import com.b3dgs.snowcracy.avalanche.AvalancheRules;
import com.b3dgs.snowcracy.calendar.Calendar;
import com.b3dgs.snowcracy.economy.BudgetRules;
import com.b3dgs.snowcracy.economy.CannonCosts;
import com.b3dgs.snowcracy.economy.LiftCosts;
import com.b3dgs.snowcracy.evening.EveningRules;
import com.b3dgs.snowcracy.events.EventRules;
import com.b3dgs.snowcracy.goals.GoalRules;
import com.b3dgs.snowcracy.maintenance.MaintenanceRules;
import com.b3dgs.snowcracy.nordic.NordicRules;
import com.b3dgs.snowcracy.operation.OperationRules;
import com.b3dgs.snowcracy.operation.WorkRules;
import com.b3dgs.snowcracy.road.RoadRules;
import com.b3dgs.snowcracy.season.BlastRules;
import com.b3dgs.snowcracy.snowmaking.SnowmakingRules;
import com.b3dgs.snowcracy.snowpark.ParkRules;
import com.b3dgs.snowcracy.staff.StaffRules;
import com.b3dgs.snowcracy.town.TownRules;
import com.b3dgs.snowcracy.visitors.VisitorRules;
import com.b3dgs.snowcracy.weather.Climate;

/**
 * The editor launcher of the game: the desktop editor of the engine, its window or its command line, with the
 * extension of the engine and this one, which gives the resource root of the game ({@link Game#RESOURCES}), its
 * playtest hook ({@link FirstScenePlaytest}) and the formats of what the days follow. Register here what the game
 * adds: its actions, trait factories and formats.
 */
public final class Editor implements EditorExtension
{
    /**
     * Open the editor window on the data folders given, or on none, when a display is there; otherwise run a command
     * of the editor with the extension of the game, then exit with its code.
     * 
     * @param args The data folders of the window, or the command ({@code validate}, {@code serve}, {@code playtest},
     *            {@code help}...) and its arguments.
     */
    public static void main(String[] args) // CHECKSTYLE IGNORE LINE: TrailingComment|UncommentedMain
    {
        SwingLauncher.run(args, new Editor());
    }

    /**
     * Create the extension of the game.
     */
    public Editor()
    {
        super();
    }

    @Override
    public void register(EditorRegistry registry)
    {
        registry.addRoot(Game.RESOURCES);
        registry.addFormat(Calendar.FORMAT, Calendar.SCHEMA, file -> Calendar.read(file.root()));
        registry.addFormat(Climate.FORMAT, Climate.SCHEMA, file -> Climate.read(file.root()));
        registry.addFormat(AvalancheRules.FORMAT, AvalancheRules.SCHEMA, file -> AvalancheRules.read(file.root()));
        registry.addFormat(OperationRules.FORMAT, OperationRules.SCHEMA, file -> OperationRules.read(file.root()));
        registry.addFormat(WorkRules.FORMAT, WorkRules.SCHEMA, file -> WorkRules.read(file.root()));
        registry.addFormat(MaintenanceRules.FORMAT,
                           MaintenanceRules.SCHEMA,
                           file -> MaintenanceRules.read(file.root()));
        registry.addFormat(EveningRules.FORMAT, EveningRules.SCHEMA, file -> EveningRules.read(file.root()));
        registry.addFormat(EventRules.FORMAT, EventRules.SCHEMA, file -> EventRules.read(file.root()));
        registry.addFormat(SnowmakingRules.FORMAT, SnowmakingRules.SCHEMA, file -> SnowmakingRules.read(file.root()));
        registry.addFormat(RoadRules.FORMAT, RoadRules.SCHEMA, file -> RoadRules.read(file.root()));
        registry.addFormat(StaffRules.FORMAT, StaffRules.SCHEMA, file -> StaffRules.read(file.root()));
        registry.addFormat(VisitorRules.FORMAT, VisitorRules.SCHEMA, file -> VisitorRules.read(file.root()));
        registry.addFormat(BudgetRules.FORMAT, BudgetRules.SCHEMA, file -> BudgetRules.read(file.root()));
        registry.addFormat(GoalRules.FORMAT, GoalRules.SCHEMA, file -> GoalRules.read(file.root()));
        registry.addFormat(CannonCosts.FORMAT, CannonCosts.SCHEMA, file -> CannonCosts.read(file.root()));
        registry.addFormat(LiftCosts.FORMAT, LiftCosts.SCHEMA, file -> LiftCosts.read(file.root()));
        registry.addFormat(TownRules.FORMAT, TownRules.SCHEMA, file -> TownRules.read(file.root()));
        registry.addFormat(ParkRules.FORMAT, ParkRules.SCHEMA, file -> ParkRules.read(file.root()));
        registry.addFormat(NordicRules.FORMAT, NordicRules.SCHEMA, file -> NordicRules.read(file.root()));
        registry.addFormat(BlastRules.FORMAT, BlastRules.SCHEMA, file -> BlastRules.read(file.root()));
        registry.setPlaytest(new FirstScenePlaytest());
    }
}
