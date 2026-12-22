package com.mochiv2;

import com.mochiv2.command.MochiCommands;
import com.mochiv2.entity.MochiEntities;
import com.mochiv2.item.MochiItems;
import com.mochiv2.network.MochiNetworking;
import com.mochiv2.skill.MochiAttachments;
import com.mochiv2.skill.MochiServerEvents;
import net.fabricmc.api.ModInitializer;
import net.minecraft.util.Identifier;

/** Điểm vào chung (server + client). Mọi thứ đăng ký ở đây theo đúng thứ tự phụ thuộc. */
public class MochiMod implements ModInitializer {
    public static final String MOD_ID = "mochi";

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        MochiAttachments.init();            // dữ liệu lưu theo người chơi (đã thức tỉnh hay chưa)
        MochiItems.register();              // vật phẩm Awakened Dough Fruit
        MochiEntities.register();           // thực thể hiệu ứng (donut, đạn, hồ bột...)
        MochiNetworking.registerPayloads(); // khai báo gói tin C2S / S2C
        MochiNetworking.registerServerReceivers();
        MochiCommands.register();           // /mochi give | clear | reset
        MochiServerEvents.register();       // tick, né đòn, ngắt kết nối
    }
}
