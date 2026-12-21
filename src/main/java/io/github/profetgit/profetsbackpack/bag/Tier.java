package io.github.profetgit.profetsbackpack.bag;

/** The three bag sizes: one, three and six rows. */
public enum Tier {
    LEATHER("leather_backpack", 1, 1, BagDims.LEATHER),
    IRON("iron_backpack", 3, 2, BagDims.IRON),
    NETHERITE("netherite_backpack", 6, 4, BagDims.NETHERITE);

    public final String id;
    public final int rows;
    public final int gadgetSlots;
    public final BagDims dims;

    Tier(String id, int rows, int gadgetSlots, BagDims dims) {
        this.id = id;
        this.rows = rows;
        this.gadgetSlots = gadgetSlots;
        this.dims = dims;
    }

    public int size() {
        return rows * 9;
    }
}
