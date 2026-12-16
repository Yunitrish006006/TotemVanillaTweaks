package dev.totem.vanillatweaks.mixin.client;

import dev.totem.vanillatweaks.TotemVanillaTweaksClient;
import dev.totem.vanillatweaks.client.ContainerSortClient;
import dev.totem.vanillatweaks.network.SortBackpackPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    @Unique
    private Slot totemVanillaTweaks$hoveredSlot() {
        SlotWidget widget = getHoveredSlot();
        return widget == null ? null : widget.slot();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void totemVanillaTweaks$handleContainerKey(
            KeyEvent event,
            CallbackInfoReturnable<Boolean> callback
    ) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        boolean editingText = screen.getFocused() instanceof EditBox editBox && editBox.isFocused();

        if (editingText) {
            if (Minecraft.getInstance().options.keyInventory.matches(event)) {
                callback.setReturnValue(true);
            }
            return;
        }

        if (TotemVanillaTweaksClient.sortBackpackKey().matches(event)) {
            if (ContainerSortClient.requestSortForScreen(screen, totemVanillaTweaks$hoveredSlot())) callback.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void totemVanillaTweaks$handleSortMouse(
            MouseButtonEvent event,
            boolean over,
            CallbackInfoReturnable<Boolean> callback
    ) {
        if (TotemVanillaTweaksClient.sortBackpackKey().matchesMouse(event)) {
            if (ContainerSortClient.requestSortForScreen((AbstractContainerScreen<?>) (Object) this, totemVanillaTweaks$hoveredSlot()))
                callback.setReturnValue(true);
        }
    }
}
