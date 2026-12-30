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

import com.b3dgs.snowcracy.calendar.Rhythm;
import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.season.Season;

/**
 * Does what the player asks for the work taken over from the game, and with the bank.
 */
final class ManualControl
{
    /**
     * Do a command, if it is about this.
     * 
     * @param command The command.
     * @param planning What the player is doing.
     * @param season The days, changed.
     * @return <code>false</code> if it is about something else.
     */
    static boolean execute(Command command, Planning planning, Season season)
    {
        final boolean asking = command == Command.GROOMED || command == Command.OVERHAULED
                               || command.getOrder() != null;
        final boolean done = asking || command.getAutomation() != null || command.isMoney();
        if (command.getAutomation() != null)
        {
            season.toggle(command.getAutomation());
        }
        else if (asking)
        {
            order(command, planning, season.getOperation().getOrders());
            season.refresh();
        }
        else if (done)
        {
            pay(command, season.getBudget());
            season.refresh();
        }
        return done;
    }

    /**
     * Change how fast the days pass.
     * 
     * @param command The rhythm or the speed.
     * @param season The days.
     */
    static void pace(Command command, Season season)
    {
        switch (command)
        {
            case DAY -> season.setRhythm(Rhythm.DAY);
            case SEASON -> season.setRhythm(Rhythm.SEASON);
            default -> season.setSpeed(command.getSpeed());
        }
    }

    /**
     * Change the price of the lifts or the loan.
     * 
     * @param command The command.
     * @param budget The money, changed.
     */
    private static void pay(Command command, Budget budget)
    {
        switch (command)
        {
            case CHEAPER -> budget.changeFare(-1);
            case DEARER -> budget.changeFare(1);
            case BORROW -> budget.getTreasury().borrow();
            default -> budget.getTreasury().repay();
        }
    }

    /**
     * Ask something of the lift or of the run that is selected.
     * 
     * @param command The command.
     * @param planning What the player is doing.
     * @param orders The orders, changed.
     */
    private static void order(Command command, Planning planning, Orders orders)
    {
        final Lift lift = planning.getSelectedLift();
        final Run run = planning.getSelectedRun();
        if (lift != null && command.getOrder() != null)
        {
            orders.setLift(planning.getEditor().getResort(), lift, command.getOrder());
        }
        else if (run != null && command.getOrder() != null)
        {
            orders.setRun(run, command.getOrder());
        }
        else if (lift != null && command == Command.OVERHAULED)
        {
            orders.toggleOverhaul(planning.getEditor().getResort(), lift);
        }
        else if (run != null && command == Command.GROOMED)
        {
            orders.toggleGrooming(run);
        }
    }

    /**
     * Private constructor.
     */
    private ManualControl()
    {
        throw new UnsupportedOperationException();
    }
}
