package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;

/** The three bag sizes: one, three and six rows (unless the pack says otherwise). Never more gadget slots than there are gadgets: each fits once per bag. */
public enum Tier {
    LEATHER("leather_backpack", 1, BagDims.LEATHER),
    IRON("iron_backpack", 3, BagDims.IRON),
    NETHERITE("netherite_backpack", 6, BagDims.NETHERITE);

    /** How much bigger than its model the bag is, worn and set down; past 1.33 the netherite one leaves its block. */
    public static final float SIZE = 1.3F;

    public final String id;
    public final int gadgetSlots;
    public final BagDims dims;

    Tier(String id, int gadgetSlots, BagDims dims) {
        this.id = id;
        this.gadgetSlots = gadgetSlots;
        this.dims = dims;
    }

    /** Rows a new bag has here; the pack may change them. A bag that already holds more keeps its rows, {@link BagContainer#rows}. */
    public int rows() {
        return Config.rows(this);
    }
}
