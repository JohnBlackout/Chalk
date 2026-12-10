package io.github.mortuusars.chalk.integration.jei;

import io.github.mortuusars.chalk.Chalk;
import io.github.mortuusars.chalk.world.item.ChalkItem;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@JeiPlugin
public class ChalkJeiPlugin implements IModPlugin {
    private static final ResourceLocation ID = Chalk.resource("jei_plugin");

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return ID;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        // Dyed chalks are different subtypes (each color shows up separately).
        registration.registerSubtypeInterpreter(VanillaTypes.ITEM_STACK, Chalk.Items.CHALK.get(),
              (stack, context) -> ChalkItem.hasCustomColor(stack)
                    ? Integer.toHexString(ChalkItem.getColor(stack, 0xFFFFFF))
                    : IIngredientSubtypeInterpreter.NONE);
    }

    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime jeiRuntime) {
        // Chalk 1.x per-color chalks are only kept so old items convert. Hide them from JEI.
        List<ItemStack> oldChalks = Chalk.Items.CHALKS.values().stream()
              .map(RegistryObject::get)
              .map(ItemStack::new)
              .toList();
        if (!oldChalks.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, oldChalks);
        }
    }
}
