package com.mochiv2.client;

import com.mochiv2.client.render.MochiFxRenderer;
import com.mochiv2.entity.MochiEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Điểm vào phía client: phím, mạng, HUD, M1, renderer mesh 3D. (Mixin biến hình bánh xe: mixin/client.) */
public class MochiClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MochiKeys.register();
        ClientNetworking.register();
        MochiHud.register();
        MochiM1.register();
        EntityRendererRegistry.register(MochiEntities.FX, MochiFxRenderer::new);

        // Vận tốc lăn phải đặt TRƯỚC bước di chuyển của tick nên dùng START_CLIENT_TICK
        ClientTickEvents.START_CLIENT_TICK.register(MochiRollClient::tick);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientMochiState.tick();
            ClientRollState.tick(client);
            ClientFx.tick();
            MochiKeys.tick(client);
        });
    }
}
