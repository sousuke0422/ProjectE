package moze_intel.projecte.utils;

/**
 * Keeps the stored EMC of an item in memory while an area operation runs, so the item's NBT is read once before and
 * written once after instead of once per block. The arithmetic is the same, step by step, as changing the NBT value
 * directly.
 */
public final class EmcLedger {

    private double stored;
    private boolean changed;

    public EmcLedger(double stored) {
        this.stored = stored;
    }

    /** Adds EMC, keeping the result between zero and {@code max}. */
    public void add(long amount, double max) {
        double result = stored + amount;
        stored = result < 0 ? 0 : (result > max ? max : result);
        changed = true;
    }

    /** Removes EMC without a lower limit: the caller checks beforehand that enough is left. */
    public void remove(long amount) {
        stored = stored - amount;
        changed = true;
    }

    /** Whether the stored EMC covers the amount. Asking before every removal keeps the value from going negative. */
    public boolean canPay(long amount) {
        return stored >= amount;
    }

    public double getStored() {
        return stored;
    }

    /** Whether anything was added or removed, i.e. whether the value has to be written back. */
    public boolean hasChanged() {
        return changed;
    }
}
