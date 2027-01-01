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
import com.b3dgs.lionengine.input.InputState;
import com.b3dgs.lionengine.input.PinchGesture;
import com.b3dgs.lionengine.input.PointerFilter;
import com.b3dgs.lionengine.input.TouchGesture;
import com.b3dgs.lionengine.platform.Platform;
import com.b3dgs.snowcracy.hud.Hud;
import com.b3dgs.snowcracy.viewer.Movable;

/**
 * Moves the map or the town under the hand of the player: by dragging it, with two fingers, or with the keys. A press
 * that drags nothing is a click on it.
 */
final class MapHand
{
    /** How far the pointer goes before the map follows it, in pixels: a click is never quite still. */
    private static final double SLOP = 6;
    /** A press as long as this one is still a click, in seconds. */
    private static final double LONG = 3600;
    /** The speed of the keys, in shares of the display per second. */
    private static final double SPEED = 0.9;
    /** What one finger or the mouse does. */
    private final TouchGesture touch = new TouchGesture(SLOP, LONG, TouchGesture.DEFAULT_SWIPE_SPEED);
    /** What two fingers do. */
    private final PinchGesture pinch = new PinchGesture();
    /** The camera. */
    private final Movable camera;
    /** Tells which pointers are on the map. */
    private final PointerFilter free;

    /**
     * Create the hand.
     * 
     * @param camera The camera to move.
     * @param free Tells which pointers are on the map, and not on a button.
     */
    MapHand(Movable camera, PointerFilter free)
    {
        super();
        this.camera = camera;
        this.free = free;
    }

    /**
     * Follow the player.
     * 
     * @param input What the player asks.
     * @param stepSeconds The duration of the step, in seconds.
     * @param height The height of the display, in pixels.
     */
    void update(InputState input, double stepSeconds, double height)
    {
        touch.update(input, free, stepSeconds);
        pinch.update(input, free);
        if (pinch.isActive())
        {
            camera.drag(pinch.getMoveX(), pinch.getMoveY());
            camera.pinch(pinch.getScale(), pinch.getCenterX(), pinch.getCenterY());
        }
        else
        {
            camera.release();
            camera.drag(touch.getMoveX(), touch.getMoveY());
        }
        final double move = SPEED * stepSeconds * height;
        camera.drag((getHeld(input, Controls.LEFT) - getHeld(input, Controls.RIGHT)) * move,
                    (getHeld(input, Controls.UP) - getHeld(input, Controls.DOWN)) * move);
    }

    /**
     * Tell the camera what the player looks at: the pointer if it is on the map, else the middle of the display.
     * 
     * @param input What the player asks.
     * @param platform The display.
     */
    void look(InputState input, Platform platform)
    {
        if (input.isPointerInside(0) && free.accept(0))
        {
            camera.look(input.getPointerX(0), input.getPointerY(0));
        }
        else
        {
            camera.look(platform.getLogicalWidth() / 2.0, platform.getLogicalHeight() / 2.0);
        }
    }

    /**
     * Look closer or from farther, around what the player looks at.
     * 
     * @param steps The levels, negative to look from farther.
     */
    void zoom(int steps)
    {
        camera.zoom(steps, camera.getFocusX(), camera.getFocusY());
    }

    /**
     * Tell whether the player clicked on the map.
     * 
     * @return <code>true</code> at the end of a press that dragged nothing.
     */
    boolean wasClicked()
    {
        return touch.wasTapped();
    }

    /**
     * Tell whether the player holds the map: the pointer shows nothing on it then.
     * 
     * @return <code>true</code> while the map follows the pointer or the fingers.
     */
    boolean isMoving()
    {
        return touch.isDragging() || pinch.isActive();
    }

    /**
     * Light the button under the pointer, unless it holds the map.
     * 
     * @param input What the player asks.
     * @param hud The buttons and the panel.
     * @param seconds The duration of the step, in seconds.
     */
    void light(InputState input, Hud hud, double seconds)
    {
        if (input.isPointerInside(0) && !isMoving())
        {
            hud.light(input.getPointerX(0), input.getPointerY(0), seconds);
        }
        else
        {
            hud.unlight();
        }
    }

    /**
     * Get the column of the last press.
     * 
     * @return The column, in pixels.
     */
    double getX()
    {
        return touch.getX();
    }

    /**
     * Get the line of the last press.
     * 
     * @return The line, in pixels.
     */
    double getY()
    {
        return touch.getY();
    }

    /**
     * Get whether an action is held, as a number.
     * 
     * @param input What the player asks.
     * @param action The action.
     * @return 1 if it is, else 0.
     */
    private static int getHeld(InputState input, Action action)
    {
        return input.isDown(action) ? 1 : 0;
    }
}
