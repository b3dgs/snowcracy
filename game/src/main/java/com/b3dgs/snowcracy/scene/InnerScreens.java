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

import com.b3dgs.snowcracy.evening.Act;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.hud.Folds;
import com.b3dgs.snowcracy.season.Season;

/**
 * The places seen from close in place of the map, one at a time: the town and the snowpark.
 * 
 * @param town The town.
 * @param park The snowpark.
 */
record InnerScreens(TownScreen town, ParkScreen park)
{
    /**
     * Get the place shown.
     * 
     * @return Its screen, <code>null</code> for the map.
     */
    InnerScreen getOpen()
    {
        final InnerScreen other = park.isOpen() ? park : null;
        return town.isOpen() ? town : other;
    }

    /**
     * Find the place a button shows. A snowpark without a run is placed first.
     * 
     * @param command The command of the button: {@link Command#PARK_MOVE} places the park on another run.
     * @param season The days.
     * @return Its screen, <code>null</code> to place the snowpark on a run.
     */
    InnerScreen find(Command command, Season season)
    {
        final boolean placed = park.isOpen() || season.getPark().getEditor().getSite() != null;
        final InnerScreen other = command == Command.SNOWPARK && placed ? park : null;
        return command == Command.TOWN ? town : other;
    }

    /**
     * Get the altitude of the place shown.
     * 
     * @param season The days.
     * @return The altitude, in meters, not a number on the map.
     */
    double getAltitude(Season season)
    {
        if (park.isOpen())
        {
            return season.getPark().getAltitude();
        }
        return town.isOpen() ? season.getSites().town().altitude() : Double.NaN;
    }

    /**
     * Let the time pass in the place shown.
     * 
     * @param place Its screen.
     * @param season The days.
     * @param stepSeconds The duration of the step, in seconds.
     * @return <code>true</code> if the bank closes the resort in this step.
     */
    boolean pass(InnerScreen place, Season season, double stepSeconds)
    {
        final boolean lost = season.getBudget().isLost();
        // The torches are not seen from the streets, and nothing is from the snowpark.
        season.getEvening().watch(town.isOpen() ? Act.FIREWORKS : null);
        season.update(stepSeconds, place.isPlacing());
        return season.getBudget().isLost() && !lost;
    }

    /**
     * Set the keys told by the explanations of the buttons.
     * 
     * @param keys Gives the name of the key of a button.
     */
    void setKeys(KeyNames keys)
    {
        town.setKeys(keys);
        park.setKeys(keys);
    }

    /**
     * Set the parts of the interface that the player hides.
     * 
     * @param folds The parts.
     */
    void setFolds(Folds folds)
    {
        town.setFolds(folds);
        park.setFolds(folds);
    }

    /**
     * Give the places the size of the frame.
     */
    void fit()
    {
        town.fit();
        park.fit();
    }

    /**
     * Go back to the map.
     */
    void leave()
    {
        town.leave();
        park.leave();
    }

    /**
     * Release the pictures.
     */
    void close()
    {
        town.close();
        park.close();
    }
}
