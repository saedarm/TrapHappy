package com.saedarm.traphappy.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.saedarm.traphappy.Sim;
import com.saedarm.traphappy.TrapHappy;

public class Launcher {
    public static void main(String[] args) {
        for (String a : args) if (a.equals("--sim")) { Sim.main(new String[]{"200"}); return; }
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Trap Happy");
        int w = 1600, h = 900;
        String size = System.getProperty("size");
        if (size != null && size.contains("x")) { w = Integer.parseInt(size.split("x")[0]); h = Integer.parseInt(size.split("x")[1]); }
        c.setWindowedMode(w, h);
        c.setHdpiMode(HdpiMode.Pixels);
        c.useVsync(true);
        c.setForegroundFPS(144);
        c.setBackBufferConfig(8, 8, 8, 8, 24, 0, 4);
        for (String a : args) if (a.equals("--fullscreen")) c.setFullscreenMode(Lwjgl3ApplicationConfiguration.getDisplayMode());
        new Lwjgl3Application(new TrapHappy(args), c);
    }
}
