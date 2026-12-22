package com.mochiv2.entity;

import com.mochiv2.MochiMod;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

public final class MochiEntities {
    private MochiEntities() {}

    private static final RegistryKey<EntityType<?>> FX_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, MochiMod.id("fx"));

    public static final EntityType<MochiFxEntity> FX = Registry.register(
            Registries.ENTITY_TYPE,
            FX_KEY,
            EntityType.Builder.create(MochiFxEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5f, 0.5f)
                    .maxTrackingRange(10)      // 10 chunk
                    .trackingTickInterval(1)   // gửi vị trí mỗi tick để đạn bay mượt
                    .disableSaving()
                    .disableSummon()
                    .build(FX_KEY));

    public static void register() {}
}
