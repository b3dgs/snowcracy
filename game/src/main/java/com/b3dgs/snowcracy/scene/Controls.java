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

import com.b3dgs.lionengine.input.Action;
import com.b3dgs.lionengine.input.Bindings;
import com.b3dgs.lionengine.input.BindingsBuilder;
import com.b3dgs.lionengine.input.GamepadButton;
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.Key;
import com.b3dgs.lionengine.input.PointerButton;
import com.b3dgs.snowcracy.hud.Command;

/**
 * The actions of the player on the map and what triggers them. Each command has its action.
 */
final class Controls
{
    /** Uses what is under the pointer. */
    static final Action CLICK = Action.digital(0, "click");
    /** Goes one step back. */
    static final Action CANCEL = Action.digital(1, "cancel");
    /** Shows what is on the left. */
    static final Action LEFT = Action.digital(2, "left");
    /** Shows what is on the right. */
    static final Action RIGHT = Action.digital(3, "right");
    /** Shows what is over. */
    static final Action UP = Action.digital(4, "up");
    /** Shows what is under. */
    static final Action DOWN = Action.digital(5, "down");
    /** Starts the game that is prepared. */
    static final Action CONFIRM = Action.digital(6, "confirm");
    /** The number of the first action of a command. */
    private static final int FIRST = 7;
    /** The commands. */
    private static final Command[] COMMANDS = Command.values();
    /** The actions of the commands, in their order. */
    private static final Action[] ACTIONS = createActions();

    /**
     * Create the actions of the commands.
     * 
     * @return The actions.
     */
    private static Action[] createActions()
    {
        final Action[] actions = new Action[COMMANDS.length];
        for (int i = 0; i < actions.length; i++)
        {
            actions[i] = Action.digital(FIRST + i, "command" + i);
        }
        return actions;
    }

    /**
     * Create the bindings.
     * 
     * @return The bindings.
     */
    static Bindings createBindings()
    {
        return new BindingsBuilder().bind(CLICK, PointerButton.LEFT)
                                    .bind(CANCEL, Key.ESCAPE, PointerButton.RIGHT, GamepadButton.B)
                                    .bind(CONFIRM, Key.ENTER, Key.NUMPAD_ENTER, GamepadButton.A)
                                    .bind(getAction(Command.CLOSER),
                                          Key.EQUAL,
                                          Key.NUMPAD_ADD,
                                          PointerButton.WHEEL_UP,
                                          GamepadButton.RIGHT_SHOULDER)
                                    .bind(getAction(Command.FARTHER),
                                          Key.MINUS,
                                          Key.NUMPAD_SUBTRACT,
                                          PointerButton.WHEEL_DOWN,
                                          GamepadButton.LEFT_SHOULDER)
                                    .bind(getAction(Command.LEFTWARD), Key.PAGE_UP)
                                    .bind(getAction(Command.RIGHTWARD), Key.PAGE_DOWN)
                                    .bind(getAction(Command.ACROSS), Key.X)
                                    .bind(LEFT, Key.LEFT, GamepadButton.DPAD_LEFT)
                                    .bind(RIGHT, Key.RIGHT, GamepadButton.DPAD_RIGHT)
                                    .bind(UP, Key.UP, GamepadButton.DPAD_UP)
                                    .bind(DOWN, Key.DOWN, GamepadButton.DPAD_DOWN)
                                    .bind(getAction(Command.LIFT), Key.L)
                                    .bind(getAction(Command.RUN), Key.R)
                                    .bind(getAction(Command.CANNONS), Key.C)
                                    .bind(getAction(Command.NORDIC), Key.G)
                                    .bind(getAction(Command.REMOVE), Key.DELETE, Key.BACKSPACE)
                                    .bind(getAction(Command.UNDO), Key.U)
                                    .bind(getAction(Command.TOWN), Key.T)
                                    .bind(getAction(Command.SNOWPARK), Key.F)
                                    .bind(getAction(Command.VISITORS), Key.V)
                                    .bind(getAction(Command.BUDGET), Key.B)
                                    .bind(getAction(Command.STAFF), Key.W)
                                    .bind(getAction(Command.ACCESS), Key.P)
                                    .bind(getAction(Command.STAMPS), Key.K)
                                    .bind(getAction(Command.SCHOOL), Key.E)
                                    .bind(getAction(Command.RULES), Key.A)
                                    .bind(getAction(Command.SOUND), Key.M)
                                    .bind(getAction(Command.NEW), Key.N, GamepadButton.Y)
                                    .bind(getAction(Command.EXIT), Key.Q)
                                    .bind(getAction(Command.SUGGESTED), Key.DIGIT_0)
                                    .bind(getAction(Command.GREEN), Key.DIGIT_1)
                                    .bind(getAction(Command.BLUE), Key.DIGIT_2)
                                    .bind(getAction(Command.RED), Key.DIGIT_3)
                                    .bind(getAction(Command.BLACK), Key.DIGIT_4)
                                    .bind(getAction(Command.ROUTE), Key.I)
                                    .bind(getAction(Command.PAUSE), Key.SPACE, GamepadButton.START)
                                    .bind(getAction(Command.SLOW), Key.DIGIT_5)
                                    .bind(getAction(Command.MEDIUM), Key.DIGIT_6)
                                    .bind(getAction(Command.FAST), Key.DIGIT_7)
                                    .bind(getAction(Command.FASTEST), Key.DIGIT_8)
                                    .bind(getAction(Command.DAY), Key.D)
                                    .bind(getAction(Command.SEASON), Key.S)
                                    .build();
    }

    /**
     * Get the command the player asked in this step without a button of the screen.
     * 
     * @param input The input.
     * @return The command, <code>null</code> for none.
     */
    static Command getPressed(InputState input)
    {
        for (int i = 0; i < ACTIONS.length; i++)
        {
            if (!COMMANDS[i].isButtonOnly() && input.wasPressed(ACTIONS[i]))
            {
                return COMMANDS[i];
            }
        }
        return null;
    }

    /**
     * Get the action of a command.
     * 
     * @param command The command.
     * @return The action.
     */
    static Action getAction(Command command)
    {
        return ACTIONS[command.ordinal()];
    }

    /**
     * Private constructor.
     */
    private Controls()
    {
        throw new UnsupportedOperationException();
    }
}
