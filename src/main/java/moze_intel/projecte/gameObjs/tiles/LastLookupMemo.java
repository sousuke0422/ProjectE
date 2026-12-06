package moze_intel.projecte.gameObjs.tiles;

/**
 * Remembers the answer of the most recent yes/no lookup, keyed by an item (compared by identity) and a damage value.
 * Meant for loops over an inventory, where neighbouring slots usually hold the same item. It holds one entry and is
 * cleared by its owner, so it never outlives the loop it serves.
 * <p>
 * Knows nothing about Minecraft, so it can be tested on its own.
 */
public final class LastLookupMemo {

    private Object item;
    private int damage;
    private boolean value;

    /** @return true if the remembered answer belongs to this key */
    public boolean holds(Object item, int damage) {
        return item != null && this.item == item && this.damage == damage;
    }

    public void store(Object item, int damage, boolean value) {
        this.item = item;
        this.damage = damage;
        this.value = value;
    }

    /** @return the remembered answer; only meaningful after {@link #holds} returned true or {@link #store} ran */
    public boolean value() {
        return value;
    }

    public void clear() {
        item = null;
    }
}
