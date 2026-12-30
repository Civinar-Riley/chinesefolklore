package com.civinar.chinesefolklore;

import java.util.function.Supplier;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Reuse ordinary shapeless recipes while rejecting carried container contents. */
final class EmptyStorageRecipe extends ShapelessRecipe {
    static final Supplier<RecipeSerializer<EmptyStorageRecipe>> SERIALIZER=Fuzhou.SERIALIZERS.register("empty_storage_crafting",Serializer::new);
    static void register() {}
    EmptyStorageRecipe(ShapelessRecipe recipe) {super(recipe.getGroup(),recipe.category(),recipe.getResultItem(null),recipe.getIngredients());}
    static boolean empty(ItemStack stack) {
        if(stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyStream().findAny().isPresent())return false;
        var data=stack.get(DataComponents.BLOCK_ENTITY_DATA);
        return data==null || data.copyTag().getList("Items",10).isEmpty();
    }
    @Override public boolean matches(CraftingInput input,Level level) {return input.items().stream().allMatch(EmptyStorageRecipe::empty) && super.matches(input,level);}
    @Override public RecipeSerializer<?> getSerializer() {return SERIALIZER.get();}
    private static final class Serializer implements RecipeSerializer<EmptyStorageRecipe> {
        @Override public MapCodec<EmptyStorageRecipe> codec() {return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(EmptyStorageRecipe::new,r->r);}
        @Override public StreamCodec<RegistryFriendlyByteBuf,EmptyStorageRecipe> streamCodec() {return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(EmptyStorageRecipe::new,r->r);}
    }
}
