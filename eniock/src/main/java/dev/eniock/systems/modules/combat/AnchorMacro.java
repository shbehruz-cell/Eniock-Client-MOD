/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock.systems.modules.combat;

import dev.eniock.events.bus.EventHandler;
import dev.eniock.events.world.TickEvent;
import dev.eniock.settings.*;
import dev.eniock.systems.modules.Categories;
import dev.eniock.systems.modules.Module;
import dev.eniock.utils.player.FindItemResult;
import dev.eniock.utils.player.InvUtils;
import dev.eniock.utils.world.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A one-shot respawn-anchor macro. Bind it to a key: each press places a respawn anchor at the
 * block you are looking at, charges it with glowstone, then detonates it. Turns itself back off
 * once the sequence finishes.
 */
public class AnchorMacro extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> stepDelay = sgGeneral.add(new IntSetting.Builder()
        .name("step-delay").description("Ticks to wait between place, charge and detonate.").defaultValue(1).range(0, 10).sliderMax(5).build());
    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate").description("Rotate server-side towards the anchor.").defaultValue(true).build());
    private final Setting<Boolean> swing = sgGeneral.add(new BoolSetting.Builder()
        .name("swing").description("Swing your hand for each step.").defaultValue(true).build());
    private final Setting<Boolean> chatInfo = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-info").description("Tell you in chat when it can't run (no anchor/glowstone, no target).").defaultValue(true).build());

    private enum Stage {PLACE, CHARGE, DETONATE}

    private Stage stage;
    private BlockPos pos;
    private int wait;

    public AnchorMacro() {
        super(Categories.Combat, "anchor-macro", "One key: place an anchor, charge it, detonate it.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.level == null) {
            toggle();
            return;
        }
        // target: the block face we are looking at, otherwise the block in front at feet level
        BlockPos target = null;
        if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            target = bhr.getBlockPos().relative(bhr.getDirection());
        }
        if (target == null) {
            if (chatInfo.get()) error("Mo'ljal yo'q — blokka qarab turing.");
            toggle();
            return;
        }
        if (!InvUtils.findInHotbar(Items.RESPAWN_ANCHOR).found()) {
            if (chatInfo.get()) error("Hotbarda respawn anchor yo'q.");
            toggle();
            return;
        }
        pos = target;
        stage = Stage.PLACE;
        wait = 0;
    }

    @Override
    public void onDeactivate() {
        stage = null;
        pos = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || stage == null || pos == null) return;
        if (wait-- > 0) return;
        wait = stepDelay.get();

        BlockHitResult bhr = new BlockHitResult(Vec3.atCenterOf(pos), BlockUtils.getDirection(pos), pos, true);

        switch (stage) {
            case PLACE -> {
                FindItemResult anchor = InvUtils.findInHotbar(Items.RESPAWN_ANCHOR);
                if (!anchor.found()) {
                    toggle();
                    return;
                }
                BlockUtils.place(pos, anchor, rotate.get(), 50, swing.get(), false, true);
                stage = Stage.CHARGE;
            }
            case CHARGE -> {
                BlockState state = mc.level.getBlockState(pos);
                if (state.getBlock() != Blocks.RESPAWN_ANCHOR) {
                    toggle(); // place failed
                    return;
                }
                FindItemResult glow = InvUtils.findInHotbar(Items.GLOWSTONE);
                if (!glow.found()) {
                    if (chatInfo.get()) error("Hotbarda glowstone yo'q.");
                    toggle();
                    return;
                }
                InvUtils.swap(glow.slot(), true);
                BlockUtils.interact(bhr, InteractionHand.MAIN_HAND, swing.get());
                InvUtils.swapBack();
                stage = Stage.DETONATE;
            }
            case DETONATE -> {
                // detonate with something other than glowstone selected so we don't keep charging
                FindItemResult notGlow = InvUtils.findInHotbar(item -> !item.getItem().equals(Items.GLOWSTONE));
                if (notGlow.found()) InvUtils.swap(notGlow.slot(), true);
                BlockUtils.interact(bhr, InteractionHand.MAIN_HAND, swing.get());
                if (notGlow.found()) InvUtils.swapBack();
                toggle(); // done
            }
        }
    }
}
