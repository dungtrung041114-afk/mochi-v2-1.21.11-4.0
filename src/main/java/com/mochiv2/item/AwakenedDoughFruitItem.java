package com.mochiv2.item;

import com.mochiv2.skill.MochiAbility;
import com.mochiv2.skill.MochiState;
import com.mochiv2.util.MochiUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Trái Mochi V2: bấm chuột phải để "ăn" -> thức tỉnh năng lực (lưu vĩnh viễn theo người chơi). */
public class AwakenedDoughFruitItem extends Item {
    public AwakenedDoughFruitItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        // Client chỉ cần vung tay; mọi quyết định nằm ở server
        if (!(user instanceof ServerPlayerEntity player)) {
            return ActionResult.SUCCESS;
        }
        if (MochiState.get(player).active) {
            MochiUtil.actionBar(player, Text.translatable("message.mochi.already_awakened"));
            return ActionResult.FAIL;
        }
        MochiAbility.awaken(player);
        user.getStackInHand(hand).decrementUnlessCreative(1, user);
        return ActionResult.SUCCESS;
    }
}
