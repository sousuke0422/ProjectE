package moze_intel.projecte.playerData;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants;

import com.google.common.collect.Lists;

import moze_intel.projecte.emc.EMCMapper;
import moze_intel.projecte.utils.EMCHelper;
import moze_intel.projecte.utils.ItemHelper;

public class TransmutationProps implements IExtendedEntityProperties {

    private final EntityPlayer player;

    private double transmutationEmc;
    private List<ItemStack> knowledge = Lists.newArrayList();
    private boolean knowledgeChanged = true;
    private int prunedKnowledgeSize;
    private int prunedEmcGeneration;
    private int prunedEmcSize;
    private ItemStack[] inputLocks = new ItemStack[9];
    public static final String PROP_NAME = "ProjectETransmutation";

    public static void register(EntityPlayer player) {
        player.registerExtendedProperties(PROP_NAME, new TransmutationProps(player));
    }

    public static TransmutationProps getDataFor(EntityPlayer player) {
        return ((TransmutationProps) player.getExtendedProperties(PROP_NAME));
    }

    public TransmutationProps(EntityPlayer player) {
        this.player = player;
    }

    public ItemStack[] getInputLocks() {
        return inputLocks;
    }

    public void setInputLocks(ItemStack[] inputLocks) {
        this.inputLocks = inputLocks;
    }

    protected double getTransmutationEmc() {
        return transmutationEmc;
    }

    protected void setTransmutationEmc(double transmutationEmc) {
        this.transmutationEmc = transmutationEmc;
    }

    protected List<ItemStack> getKnowledge() {
        if (isStalePruneNeeded()) {
            pruneStaleKnowledge();
        }
        return knowledge;
    }

    /**
     * Makes the next {@link #getKnowledge()} check every known item for EMC again. Needed after changes to the
     * knowledge that may have brought in items without EMC.
     */
    protected void markKnowledgeChanged() {
        knowledgeChanged = true;
    }

    /**
     * Which items have EMC only changes with the EMC map, so the knowledge has to be scanned again only when the map
     * or the knowledge itself changed since the last scan. The size checks also catch changes made directly to the
     * EMC map or to the list handed out by {@link #getKnowledge()}.
     */
    private boolean isStalePruneNeeded() {
        return knowledgeChanged || knowledge.size() != prunedKnowledgeSize
            || EMCMapper.getGeneration() != prunedEmcGeneration
            || EMCMapper.emc.size() != prunedEmcSize;
    }

    private void pruneDuplicateKnowledge() {
        ItemHelper.compactItemListNoStacksize(knowledge);
        for (ItemStack s : knowledge) {
            if (s.stackSize > 1) {
                s.stackSize = 1;
            }
        }
    }

    private void pruneStaleKnowledge() {
        // Read before scanning, so a change of the EMC map during the scan leads to another scan.
        int emcGeneration = EMCMapper.getGeneration();
        int emcSize = EMCMapper.emc.size();

        List<ItemStack> kept = null;
        for (int i = 0; i < knowledge.size(); i++) {
            ItemStack stack = knowledge.get(i);
            if (EMCHelper.doesItemHaveEmc(stack)) {
                if (kept != null) {
                    kept.add(stack);
                }
            } else if (kept == null) {
                kept = Lists.newArrayList(knowledge.subList(0, i));
            }
        }
        if (kept != null) {
            // Same list instance, callers of getKnowledge() may hold on to it.
            knowledge.clear();
            knowledge.addAll(kept);
        }

        knowledgeChanged = false;
        prunedKnowledgeSize = knowledge.size();
        prunedEmcGeneration = emcGeneration;
        prunedEmcSize = emcSize;
    }

    protected NBTTagCompound saveForPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setDouble("transmutationEmc", transmutationEmc);

        pruneStaleKnowledge();
        NBTTagList knowledgeWrite = new NBTTagList();
        for (ItemStack i : knowledge) {
            NBTTagCompound tag = i.writeToNBT(new NBTTagCompound());
            knowledgeWrite.appendTag(tag);
        }

        NBTTagList inputLockWrite = ItemHelper.toIndexedNBTList(inputLocks);
        compound.setTag("knowledge", knowledgeWrite);
        compound.setTag("inputlocks", inputLockWrite);
        return compound;
    }

    public void readFromPacket(NBTTagCompound compound) {
        transmutationEmc = compound.getDouble("transmutationEmc");

        NBTTagList list = compound.getTagList("knowledge", Constants.NBT.TAG_COMPOUND);
        knowledge.clear();
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack item = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
            if (item != null) {
                knowledge.add(item);
            }
        }
        markKnowledgeChanged();

        NBTTagList list2 = compound.getTagList("inputlocks", Constants.NBT.TAG_COMPOUND);
        inputLocks = ItemHelper.copyIndexedNBTToArray(list2, new ItemStack[9]);
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        NBTTagCompound properties = new NBTTagCompound();
        properties.setDouble("transmutationEmc", transmutationEmc);

        pruneStaleKnowledge();
        NBTTagList knowledgeWrite = new NBTTagList();
        for (ItemStack i : knowledge) {
            NBTTagCompound tag = i.writeToNBT(new NBTTagCompound());
            knowledgeWrite.appendTag(tag);
        }

        NBTTagList inputLockWrite = ItemHelper.toIndexedNBTList(inputLocks);
        properties.setTag("knowledge", knowledgeWrite);
        properties.setTag("inputlock", inputLockWrite);
        compound.setTag(PROP_NAME, properties);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        NBTTagCompound properties = compound.getCompoundTag(PROP_NAME);

        transmutationEmc = properties.getDouble("transmutationEmc");

        NBTTagList list = properties.getTagList("knowledge", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack item = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
            if (item != null) {
                knowledge.add(item);
            }
        }
        pruneDuplicateKnowledge();
        markKnowledgeChanged();
        NBTTagList list2 = properties.getTagList("inputlock", Constants.NBT.TAG_COMPOUND);
        inputLocks = ItemHelper.copyIndexedNBTToArray(list2, new ItemStack[9]);
    }

    @Override
    public void init(Entity entity, World world) {}
}
