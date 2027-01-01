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

import java.util.EnumSet;
import java.util.Set;

import com.b3dgs.snowcracy.economy.Budget;
import com.b3dgs.snowcracy.hud.Command;
import com.b3dgs.snowcracy.operation.Orders;
import com.b3dgs.snowcracy.planning.BlastTool;
import com.b3dgs.snowcracy.planning.Planning;
import com.b3dgs.snowcracy.resort.Lift;
import com.b3dgs.snowcracy.resort.Run;
import com.b3dgs.snowcracy.road.CarPark;
import com.b3dgs.snowcracy.season.Season;

/**
 * Does what the player asks for the work taken over from the game, and with the bank.
 */
final class ManualControl
{
    /** What is asked for what is selected. */
    private static final Set<Command> ASKED = EnumSet.of(Command.GROOMED, Command.OVERHAULED, Command.BLAST_FIRE);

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
        final boolean asking = ASKED.contains(command) || command.getOrder() != null;
        final boolean given = command.getAutomation() != null;
        final boolean done = asking || given || command.isMoney() || command.isAnswer();
        if (given)
        {
            season.toggle(command.getAutomation());
        }
        else if (command.isAnswer())
        {
            answer(command, season);
        }
        else if (asking)
        {
            order(command, planning, season.getOperation().getOrders());
            fire(command, planning, season);
            season.refresh();
        }
        else if (done)
        {
            pay(command, season);
            season.refresh();
        }
        return done;
    }

    /**
     * Answer to what happens. The lifts, the runs and the visitors follow at once.
     * 
     * @param command The answer.
     * @param season The days, changed.
     */
    private static void answer(Command command, Season season)
    {
        if (command == Command.EVENT_ACT)
        {
            season.getEvents().act();
        }
        else
        {
            season.getEvents().leave();
        }
        season.refresh();
    }

    /**
     * Change the price of the lifts, the loan, the pay of the people hired, the car parks or the shuttles.
     * 
     * @param command The command.
     * @param season The days, changed.
     */
    private static void pay(Command command, Season season)
    {
        final Budget budget = season.getBudget();
        switch (command)
        {
            case CHEAPER -> budget.changeFare(-1);
            case DEARER -> budget.changeFare(1);
            case PAY_LESS -> season.getStaff().changePay(-1);
            case PAY_MORE -> season.getStaff().changePay(1);
            case BORROW -> budget.getTreasury().borrow();
            case REPAY -> budget.getTreasury().repay();
            default -> drive(command, season);
        }
    }

    /**
     * Change the car parks or the shuttles.
     * 
     * @param command What the player asks.
     * @param season The days, changed.
     */
    private static void drive(Command command, Season season)
    {
        switch (command)
        {
            case SHUTTLES_LESS -> season.getRoad().changeShuttles(-1);
            case SHUTTLES_MORE -> season.getRoad().changeShuttles(1);
            case VALLEY_LESS -> season.getRoad().change(CarPark.VALLEY, -1);
            case VALLEY_MORE -> season.getRoad().change(CarPark.VALLEY, 1);
            case HEIGHTS_LESS -> season.getRoad().change(CarPark.HEIGHTS, -1);
            default -> season.getRoad().change(CarPark.HEIGHTS, 1);
        }
    }

    /**
     * Have the selected blasting line drop its charges.
     * 
     * @param command What the player asked.
     * @param planning What is selected.
     * @param season The season.
     */
    private static void fire(Command command, Planning planning, Season season)
    {
        if (command == Command.BLAST_FIRE && BlastTool.getSelected(planning) != null)
        {
            season.getBlasts().fire(planning.getSelection().index());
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
