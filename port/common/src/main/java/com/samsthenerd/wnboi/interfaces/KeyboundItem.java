package com.samsthenerd.wnboi.interfaces;

import com.samsthenerd.wnboi.screen.AbstractContextWheelScreen;
import com.samsthenerd.wnboi.utils.KeybindUtils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public interface KeyboundItem{
    // override this if you want to use a different keybinding
    // see KeybindUtils.DEFAULT_KEYBINDING for an example of how to make a new one
    @OnlyIn(Dist.CLIENT)
    public default KeyMapping getKeyBinding(){
        return KeybindUtils.DEFAULT_KEYBINDING;
    }

    // needs to return the relevant instance of the screen. so make a new one or grab the current one if it's already open
    // can check with (Minecraft.getInstance().gui.screen() instanceof YourContextWheelScreen) 
    @OnlyIn(Dist.CLIENT)
    public AbstractContextWheelScreen getScreen();

    // checks if the screen is open. the default impl may not work depending on how you implement getScreen()
    @OnlyIn(Dist.CLIENT)
    public default boolean screenIsOpen(){
        return Minecraft.getInstance().gui.screen() == getScreen();
    }

    @OnlyIn(Dist.CLIENT)
    public default void openScreen(){
        Minecraft.getInstance().gui.setScreen(getScreen());
    }
}
