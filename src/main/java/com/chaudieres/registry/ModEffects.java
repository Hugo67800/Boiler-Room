package com.chaudieres.registry;

import com.chaudieres.ChaudieresMod;
import com.chaudieres.effect.WarmthEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(BuiltInRegistries.MOB_EFFECT, ChaudieresMod.MODID);

    public static final DeferredHolder<MobEffect, WarmthEffect> WARMTH = EFFECTS.register("warmth", WarmthEffect::new);

    private ModEffects() {}
}
