/*
 * This file is part of Eniock (https://github.com/shbehruz-cell/Eniock-Client-MOD).
 * Licensed under the GNU General Public License v3.0 or later.
 */

package dev.eniock;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinErrorHandler;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** In the CI self test, turns mixin failures into warnings so every broken hook gets listed in one run. */
public class EniockMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
        if (System.getProperty("eniock.selftest") != null) Mixins.registerErrorHandlerClass(ErrorHandler.class.getName());
    }

    public static class ErrorHandler implements IMixinErrorHandler {
        @Override
        public ErrorAction onPrepareError(org.spongepowered.asm.mixin.extensibility.IMixinConfig config, Throwable th, IMixinInfo mixin, ErrorAction action) {
            System.out.println("EMIXFAIL prepare " + mixin.getName() + " : " + th.getMessage());
            return ErrorAction.WARN;
        }

        @Override
        public ErrorAction onApplyError(String targetClassName, Throwable th, IMixinInfo mixin, ErrorAction action) {
            System.out.println("EMIXFAIL apply " + mixin.getName() + " -> " + targetClassName + " : " + th.getMessage());
            return ErrorAction.WARN;
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
