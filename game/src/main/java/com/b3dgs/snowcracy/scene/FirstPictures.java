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

import com.b3dgs.lionengine.resources.Resources;
import com.b3dgs.snowcracy.atmosphere.WeatherImages;
import com.b3dgs.snowcracy.crowd.PictureFiles;
import com.b3dgs.snowcracy.hud.ButtonPictures;
import com.b3dgs.snowcracy.numeric.Pause;

/**
 * What the scene shows on any area, read on a loading worker before the first one, so that neither the first frame nor
 * the one that shows the first map waits for it.
 * 
 * @param weather The pictures of the weather.
 * @param buttons The icons of the buttons.
 * @param crowd The skiers, the cars and the torches.
 */
record FirstPictures(WeatherImages weather, ButtonPictures buttons, PictureFiles crowd)
{
    /**
     * Read the files.
     * 
     * @param resources The game resources.
     * @return The pictures.
     */
    static FirstPictures read(Resources resources)
    {
        final Pause pause = new Pause();
        return new FirstPictures(WeatherImages.read(resources, pause),
                                 ButtonPictures.read(resources, pause),
                                 new PictureFiles(resources, CrowdLayer.getFiles(), pause));
    }
}
