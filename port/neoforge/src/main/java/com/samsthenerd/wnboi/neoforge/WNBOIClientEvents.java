package com.samsthenerd.wnboi.neoforge;

import com.samsthenerd.wnboi.WNBOI;
import com.samsthenerd.wnboi.utils.KeybindUtils;
import com.samsthenerd.wnboi.utils.WheelMesh;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = WNBOI.MOD_ID, value = Dist.CLIENT)
final class WNBOIClientEvents {
    @SubscribeEvent
    static void register(RegisterKeyMappingsEvent event) {
        WheelMesh.setSubmitter(NeoForgeWheelMesh::submit);
        KeybindUtils.forEach((key, handler) -> event.register(key));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        KeybindUtils.forEach((key, handler) -> handler.run(key, client));
    }
}
