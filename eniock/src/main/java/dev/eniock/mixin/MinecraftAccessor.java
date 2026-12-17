/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Accessor("missTime")
    int eniock$getMissTime();

    @Accessor("missTime")
    void eniock$setMissTime(int value);

    @Invoker("startAttack")
    boolean eniock$startAttack();

    @Invoker("startUseItem")
    void eniock$startUseItem();
}
