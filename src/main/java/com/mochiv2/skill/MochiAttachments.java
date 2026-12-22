package com.mochiv2.skill;

import com.mochiv2.MochiMod;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** Dữ liệu gắn vào người chơi, tự lưu vào file world và giữ lại khi chết (Fabric Data Attachment API). */
public final class MochiAttachments {
    private MochiAttachments() {}

    public static final AttachmentType<Boolean> AWAKENED = AttachmentRegistry.create(
            MochiMod.id("awakened"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    /** Chỉ để ép class được nạp (và AWAKENED được đăng ký) đúng lúc mod khởi tạo. */
    public static void init() {}
}
