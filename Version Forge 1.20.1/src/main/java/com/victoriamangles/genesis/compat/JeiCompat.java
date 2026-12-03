package com.victoriamangles.genesis.compat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.victoriamangles.genesis.GenesisMod;
import com.victoriamangles.genesis.core.GenesisIds;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JEI display of the machine recipes (optional, loaded by JEI only). Data: assets/genesis/jei_recipes.json. */
@JeiPlugin
public class JeiCompat implements IModPlugin {

    public record Row(List<ItemStack> inputs, ItemStack result, Integer temp) {}

    private static final String[] MACHINES = {"centrifuge", "incubator", "dna_analyser", "dna_breeder",
            "military_warheads_table", "galenica_table"};
    private final Map<String, RecipeType<Row>> types = new LinkedHashMap<>();

    public JeiCompat() {
        for (String m : MACHINES)
            // der Warheads-Tisch gehört zum Add-on und fehlt ohne dieses
            if (ForgeRegistries.ITEMS.containsKey(ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, m))) types.put(m, RecipeType.create(GenesisIds.MODID, m, Row.class));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        types.forEach((machine, type) -> registration.addRecipeCategories(new Category(gui, machine, type)));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Map<String, List<Row>> rows = load();
        types.forEach((machine, type) -> registration.addRecipes(type, rows.getOrDefault(machine, List.of())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        types.forEach((machine, type) -> registration.addRecipeCatalyst(stack(GenesisIds.MODID + ":" + machine, 1), type));
    }

    private static ItemStack stack(String id, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(id)), count);
    }

    private static Map<String, List<Row>> load() {
        Map<String, List<Row>> out = new LinkedHashMap<>();
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(GenesisIds.MODID, "jei_recipes.json");
        try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("recipes")) {
                JsonObject o = e.getAsJsonObject();
                List<ItemStack> in = new ArrayList<>();
                for (JsonElement i : o.getAsJsonArray("inputs"))
                    in.add(stack(i.getAsJsonObject().get("item").getAsString(), i.getAsJsonObject().get("count").getAsInt()));
                ItemStack result = stack(o.get("result").getAsString(), o.get("count").getAsInt());
                if (result.isEmpty() || in.stream().anyMatch(ItemStack::isEmpty)) continue;
                out.computeIfAbsent(o.get("machine").getAsString(), k -> new ArrayList<>()).add(new Row(in, result,
                        o.has("temp") ? o.get("temp").getAsInt() : null));
            }
        } catch (Exception ex) {
            GenesisMod.LOGGER.warn("JEI recipes not readable", ex);
        }
        return out;
    }

    private static final class Category implements IRecipeCategory<Row> {
        private final RecipeType<Row> type;
        private final Component title;
        private final IDrawable background, icon;

        Category(IGuiHelper gui, String machine, RecipeType<Row> type) {
            this.type = type;
            this.title = Component.translatable("block.genesis." + machine);
            this.background = gui.createBlankDrawable(130, 34);
            this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, stack(GenesisIds.MODID + ":" + machine, 1));
        }

        @Override public RecipeType<Row> getRecipeType() { return type; }
        @Override public Component getTitle() { return title; }
        @SuppressWarnings("removal")
        @Override public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Row row, IFocusGroup focuses) {
            for (int i = 0; i < row.inputs().size(); i++)
                builder.addSlot(RecipeIngredientRole.INPUT, 1 + i * 18, 1).addItemStack(row.inputs().get(i));
            builder.addSlot(RecipeIngredientRole.OUTPUT, 109, 1).addItemStack(row.result());
        }

        @Override
        public void draw(Row row, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            g.drawString(Minecraft.getInstance().font, "->", 86, 6, 0xFF404040, false);
            if (row.temp() != null) g.drawString(Minecraft.getInstance().font, row.temp() + " °C", 1, 23, 0xFF404040, false);
        }
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: JEI-Anzeige der Maschinen-Rezepte (1.20.1)
 */
