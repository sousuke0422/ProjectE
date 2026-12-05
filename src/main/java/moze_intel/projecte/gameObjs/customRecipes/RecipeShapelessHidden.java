package moze_intel.projecte.gameObjs.customRecipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import net.minecraft.block.Block;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import moze_intel.projecte.gameObjs.ObjHandler;
import moze_intel.projecte.gameObjs.items.KleinStar;

// This is literally just ShapelessOreRecipe, unchanged. NEI doesn't auto-pick up shapeless recipes registered this way,
// thus hiding those recipes from the Shapeless Recipes list.
public class RecipeShapelessHidden implements IRecipe {

    private static final ShapelessMatch.Slots<InventoryCrafting, ItemStack> GRID_SLOTS = new ShapelessMatch.Slots<InventoryCrafting, ItemStack>() {

        @Override
        public int size(InventoryCrafting grid) {
            return grid.getSizeInventory();
        }

        @Override
        public ItemStack get(InventoryCrafting grid, int slot) {
            return grid.getStackInSlot(slot);
        }
    };

    private static final ShapelessMatch.Ingredients<Object, ItemStack> ORE_INGREDIENTS = new ShapelessMatch.Ingredients<Object, ItemStack>() {

        @SuppressWarnings("unchecked")
        @Override
        public boolean accepts(Object ingredient, ItemStack stack) {
            if (ingredient instanceof ItemStack) {
                return OreDictionary.itemMatches((ItemStack) ingredient, stack, false);
            }

            if (ingredient instanceof ArrayList) {
                ArrayList<ItemStack> ores = (ArrayList<ItemStack>) ingredient;
                for (int i = 0, size = ores.size(); i < size; i++) {
                    if (OreDictionary.itemMatches(ores.get(i), stack, false)) {
                        return true;
                    }
                }
            }

            return false;
        }
    };

    private ItemStack output = null;
    private ArrayList<Object> input = new ArrayList<Object>();

    public RecipeShapelessHidden(Block result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }

    public RecipeShapelessHidden(Item result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }

    public RecipeShapelessHidden(ItemStack result, Object... recipe) {
        output = result.copy();
        for (Object in : recipe) {
            if (in instanceof ItemStack) {
                input.add(((ItemStack) in).copy());
            } else if (in instanceof Item) {
                input.add(new ItemStack((Item) in));
            } else if (in instanceof Block) {
                input.add(new ItemStack((Block) in));
            } else if (in instanceof String) {
                input.add(OreDictionary.getOres((String) in));
            } else {
                String ret = "Invalid shapeless ore recipe: ";
                for (Object tmp : recipe) {
                    ret += tmp + ", ";
                }
                ret += output;
                throw new RuntimeException(ret);
            }
        }
    }

    @SuppressWarnings("unchecked")
    RecipeShapelessHidden(ShapelessRecipes recipe, Map<ItemStack, String> replacements) {
        output = recipe.getRecipeOutput();

        for (ItemStack ingred : ((List<ItemStack>) recipe.recipeItems)) {
            Object finalObj = ingred;
            for (Entry<ItemStack, String> replace : replacements.entrySet()) {
                if (OreDictionary.itemMatches(replace.getKey(), ingred, false)) {
                    finalObj = OreDictionary.getOres(replace.getValue());
                    break;
                }
            }
            input.add(finalObj);
        }
    }

    /**
     * Returns the size of the recipe area
     */
    @Override
    public int getRecipeSize() {
        return input.size();
    }

    @Override
    public ItemStack getRecipeOutput() {
        return output;
    }

    /**
     * Returns an Item that is the result of this recipe
     */
    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack result = output.copy();

        // A crafted Klein Star keeps the EMC of the stars it was made of. The shared recipe output is left alone.
        if (result.getItem() == ObjHandler.kleinStars) {
            double storedEMC = 0;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack != null && stack.getItem() == ObjHandler.kleinStars) {
                    storedEMC += KleinStar.getEmc(stack);
                }
            }

            if (!result.hasTagCompound()) {
                result.setTagCompound(new NBTTagCompound());
            }
            KleinStar.setEmc(result, storedEMC);
        }

        return result;
    }

    /**
     * Used to check if a recipe matches current crafting inventory
     */
    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return ShapelessMatch.matches(input, inv, GRID_SLOTS, ORE_INGREDIENTS);
    }

    /**
     * Returns the input for this recipe, any mod accessing this value should never manipulate the values in this array
     * as it will effect the recipe itself.
     *
     * @return The recipes input vales.
     */
    public ArrayList<Object> getInput() {
        return this.input;
    }
}
