package moze_intel.projecte.integration.NEI;

import java.awt.*;
import java.util.Map.Entry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.utils.MetaBlock;
import moze_intel.projecte.utils.WorldTransmutations;

public class NEIWorldTransmuteHandler extends TemplateRecipeHandler {

    private static String name = StatCollector.translateToLocal("pe.nei.worldtransmute");
    private static String id = "worldTransmutation";

    @Override
    public String getRecipeName() {
        return name;
    }

    @Override
    public String getGuiTexture() {
        return "projecte:textures/gui/nei.png";
    }

    public class CachedTransmutationRecipe extends CachedRecipe {

        // Built once per recipe: NEI asks for these every frame. A block with a real meta gives a single item, so
        // there is no permutation for NEI to switch on the shared stacks, and this handler never moves them.
        private final PositionedStack ingredient;
        private final PositionedStack result;
        private final PositionedStack philosStone;
        public boolean sneaking;

        public CachedTransmutationRecipe(MetaBlock in, boolean sneak) {
            sneaking = sneak;
            MetaBlock output = WorldTransmutations.getWorldTransmutation(in, sneaking);

            ingredient = new PositionedStack(in.toItemStack(), 22, 23);
            result = new PositionedStack(output.toItemStack(), 128, 23);
            philosStone = new PositionedStack(new ItemStack(ObjHandler.philosStone), 60, 23);
        }

        @Override
        public PositionedStack getIngredient() {
            return ingredient;
        }

        @Override
        public PositionedStack getResult() {
            return result;
        }

        @Override
        public PositionedStack getOtherStack() {
            return philosStone;
        }

    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (outputId.equals(id) && getClass() == NEIWorldTransmuteHandler.class) {
            for (Entry<MetaBlock, MetaBlock[]> entry : WorldTransmutations.MAP.entrySet()) {
                if (entry != null) {
                    if (entry.getValue()[0] != null) arecipes.add(new CachedTransmutationRecipe(entry.getKey(), false));
                    if (entry.getValue()[1] != null) arecipes.add(new CachedTransmutationRecipe(entry.getKey(), true));
                }
            }
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        for (Entry<MetaBlock, MetaBlock[]> entry : WorldTransmutations.MAP.entrySet()) {
            if (NEIServerUtils.areStacksSameTypeCrafting(entry.getValue()[0].toItemStack(), result)) {
                if (entry != null && entry.getValue() != null)
                    arecipes.add(new CachedTransmutationRecipe(entry.getKey(), false));
            } else if (NEIServerUtils.areStacksSameTypeCrafting(entry.getValue()[1].toItemStack(), result)) {
                if (entry != null && entry.getValue() != null)
                    arecipes.add(new CachedTransmutationRecipe(entry.getKey(), true));
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        for (Entry<MetaBlock, MetaBlock[]> entry : WorldTransmutations.MAP.entrySet()) {
            if (NEIServerUtils.areStacksSameTypeCrafting(
                entry.getKey()
                    .toItemStack(),
                ingredient)) {
                if (entry != null) {
                    if (entry.getValue()[0] != null) arecipes.add(new CachedTransmutationRecipe(entry.getKey(), false));
                    if (entry.getValue()[1] != null) arecipes.add(new CachedTransmutationRecipe(entry.getKey(), true));
                }
            }
        }
    }

    @Override
    public void drawForeground(int recipe) {
        String sneak = StatCollector.translateToLocal("key.sneak");

        CachedTransmutationRecipe r = (CachedTransmutationRecipe) arecipes.get(recipe);

        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        if (r.sneaking) fr.drawString(sneak, 70, 40, 0);

    }

    @Override
    public void loadTransferRects() {
        this.transferRects.add(new TemplateRecipeHandler.RecipeTransferRect(new Rectangle(83, 23, 25, 10), id));
    }

}
