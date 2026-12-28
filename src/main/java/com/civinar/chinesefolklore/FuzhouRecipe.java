package com.civinar.chinesefolklore;

import static com.civinar.chinesefolklore.Fuzhou.*;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Paper, ink and brush are common to all patterns. Datapacks supply the catalyst and result. */
record FuzhouRecipe(Ingredient catalyst, ItemStack result) implements Recipe<FuzhouRecipe.Input> {
    record Input(Container slots) implements RecipeInput {
        public int size() { return 4; }
        public ItemStack getItem(int n) { return slots.getItem(n); }
    }
    @Override public boolean matches(Input in, Level level) {
        return in.getItem(0).is(PAPER.get()) && in.getItem(1).is(INK.get()) && catalyst.test(in.getItem(2))
                && in.getItem(3).is(BRUSH.get()) && in.getItem(3).getDamageValue() < in.getItem(3).getMaxDamage();
    }
    @Override public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(PAPER.get()), Ingredient.of(INK.get()), catalyst, Ingredient.of(BRUSH.get()));
    }
    @Override public boolean canCraftInDimensions(int w, int h) { return w * h >= 4; }
    @Override public ItemStack assemble(Input in, HolderLookup.Provider registries) { return result.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result; }
    @Override public RecipeType<?> getType() { return RECIPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
    @Override public boolean isSpecial() { return true; }
    static final class Serializer implements RecipeSerializer<FuzhouRecipe> {
        private static final MapCodec<FuzhouRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("catalyst").forGetter(FuzhouRecipe::catalyst),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FuzhouRecipe::result)).apply(i, FuzhouRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, FuzhouRecipe> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, FuzhouRecipe::catalyst, ItemStack.STREAM_CODEC, FuzhouRecipe::result, FuzhouRecipe::new);
        public MapCodec<FuzhouRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf, FuzhouRecipe> streamCodec() { return STREAM; }
    }
}
