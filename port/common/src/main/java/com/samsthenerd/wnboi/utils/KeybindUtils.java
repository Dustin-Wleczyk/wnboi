package com.samsthenerd.wnboi.utils;

import com.mojang.blaze3d.platform.InputConstants;
import com.samsthenerd.wnboi.interfaces.KeyboundItem;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class KeybindUtils {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("wnboi","wheel"));
    public static final KeyMapping DEFAULT_KEYBINDING = new KeyMapping("key.wnboi.default_context",
        InputConstants.Type.KEYBOARD, InputConstants.KEY_V, CATEGORY);
    private static final Map<KeyMapping, KeybindHandler> HANDLERS = new LinkedHashMap<>();

    static { registerKeybinds(); }

    public static void handleKeyboundItems(KeyMapping keyBinding, Minecraft client) {
        if (!keyBinding.isDown() || client.player == null || client.gui.screen() != null) return;
        if (client.player.getMainHandItem().getItem() instanceof KeyboundItem main && main.getKeyBinding() == keyBinding) {
            main.openScreen();
        } else if (client.player.getOffhandItem().getItem() instanceof KeyboundItem off && off.getKeyBinding() == keyBinding) {
            off.openScreen();
        }
    }

    public static void registerKeybinds() {
        registerKeybind(DEFAULT_KEYBINDING, KeybindUtils::handleKeyboundItems);
    }

    public static void registerKeybind(KeyMapping keyBinding, KeybindHandler handler) {
        HANDLERS.put(keyBinding, handler);
    }

    public static void forEach(java.util.function.BiConsumer<KeyMapping, KeybindHandler> method) {
        HANDLERS.forEach(method);
    }

    @FunctionalInterface
    public interface KeybindHandler {
        void run(KeyMapping keyBinding, Minecraft client);
    }
}
