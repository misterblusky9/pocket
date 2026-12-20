package com.misterblusky9.pocket.item;

import com.misterblusky9.pocket.PocketSized;
import com.misterblusky9.pocket.compat.create.DeployerInternals;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import com.simibubi.create.content.kinetics.deployer.DeployerRecipeSearchEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = PocketSized.MOD_ID)
public final class DeployerSealing {
    private enum Action { SEAL, CUT }

    public static final class Marker implements Recipe<RecipeInput> {
        @Override public boolean matches(RecipeInput input, Level level) { return false; }
        @Override public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
        @Override public boolean canCraftInDimensions(int width, int height) { return false; }
        @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
        @Override public boolean isSpecial() { return true; }
        @Override public RecipeSerializer<?> getSerializer() { return null; }
        @Override public RecipeType<?> getType() { return null; }
    }

    private static final RecipeHolder<Marker> MARKER = new RecipeHolder<>(
            ResourceLocation.fromNamespaceAndPath(PocketSized.MOD_ID, "deployer_case_seal"), new Marker());

    @SubscribeEvent
    public static void onRecipeSearch(DeployerRecipeSearchEvent event) {
        if (action(event.getBlockEntity(), event.getInventory().getItem(0)) == null) return;
        event.addRecipe(() -> Optional.of(MARKER), 200);
    }

    public static boolean claimsWhilePunching(DeployerBlockEntity deployer, ItemStack box) {
        return DeployerInternals.punching(deployer) && action(deployer, box) != null;
    }

    public static boolean sealable(ItemStack box) {
        return box != null && box.getItem() instanceof PocketCaseItem && PocketCaseItem.isFilled(box);
    }

    public static boolean cuts(Player player, ItemStack box, boolean punching) {
        CaseSeal seal = PocketCaseItem.caseSeal(box);
        return punching && seal != null && seal.canCut(player) && player.getMainHandItem().is(ModItems.POCKET_KNIFE.get());
    }

    private static @Nullable Action action(DeployerBlockEntity deployer, ItemStack box) {
        DeployerFakePlayer player = deployer.getPlayer();
        if (player == null || !sealable(box)) return null;
        if (!PocketCaseItem.isSealed(box)) return PocketSeal.appliedBy(player.getMainHandItem()) != null ? Action.SEAL : null;
        return cuts(player, box, DeployerInternals.punching(deployer)) ? Action.CUT : null;
    }

    public static void apply(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler,
                             DeployerBlockEntity deployer) {
        if (!(deployer.getLevel() instanceof ServerLevel level)) return;
        Action action = action(deployer, transported.stack);
        if (action == null) return;
        DeployerFakePlayer player = deployer.getPlayer();
        ItemStack held = player.getMainHandItem();

        PocketSeal glue = action == Action.SEAL ? PocketSeal.appliedBy(held) : PocketCaseItem.seal(transported.stack);
        transported.clearFanProcessingData();
        TransportedItemStack result = transported.copy();
        result.stack = transported.stack.copyWithCount(1);
        PocketCaseItem.setSeal(result.stack, action == Action.SEAL ? CaseSeal.by(player, glue) : null);
        TransportedItemStack left = transported.copy();
        left.stack.shrink(1);
        handler.handleProcessingOnItem(transported, TransportedResult.convertToAndLeaveHeld(List.of(result), left));

        held.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        BlockPos below = deployer.getBlockPos().below(2);
        AABB spot = new AABB(below.getX() + 0.25D, below.getY() + 0.8D, below.getZ() + 0.25D,
                below.getX() + 0.75D, below.getY() + 1.2D, below.getZ() + 0.75D);
        if (action == Action.SEAL) PocketedSubLevelSealHandler.sealEffect(level, spot, below, glue);
        else PocketedSubLevelSealHandler.cutEffect(level, spot, below, glue);
        deployer.notifyUpdate();
    }

    private DeployerSealing() {}
}
