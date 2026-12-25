package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.client.Curve;

/**
 * Every number of the set-down and take-up moves, in seconds on a leather bag's clock. Bag keys are
 * {t, x, y, z, yaw, pitch, roll}. In third person in model pixels (x to the wearer's left, y down, -z ahead), in first
 * person in blocks from the eye (x right, y up, -z ahead). Hands are {t, how much, kind, a, b, c}: on the bag (a: out
 * to the hand's side in half widths, b: up in bag heights, c: back to front), on the torso, or a place before the eye.
 */
final class Clips {
    static final float DOWN_END = 0.56F, DOWN_LENGTH = 0.80F, UP_END = 0.55F, UP_LENGTH = 0.86F;
    static final float RUSH = 0.09F;
    static final int BAG = 0, TORSO = 1, VIEW = 2;

    // ------------------------------------------------------------ third person

    static final float[][] DOWN_PATH = {
        {0.10F, -2.5F, 6, 6.5F, -12, -3, 0},
        {0.20F, -10.5F, 10.5F, 1, -75, 0, 8},
        {0.30F, -5, 9, -10.5F, -28, 6, 4},
        {0.39F, -1, 12.5F, -11.5F, -6, 15, 0}};
    static final float[][] UP_PATH = {
        {0.26F, -0.5F, 12, -11.5F, -5, 14, 0},
        {0.35F, -7, 8, -8, -40, 2, 10},
        {0.45F, -10.5F, 4, 2, -72, -6, 14}};

    static final Curve DOWN_BEND = new Curve(0, 0, 0.09F, -0.06F, 0.2F, 0.08F, 0.30F, 0.2F, 0.39F, 0.42F, 0.52F, 0.86F, 0.58F, 0.9F, 0.69F, 0.3F, 0.80F, 0);
    static final Curve DOWN_BEND_FAR = new Curve(0, 0, 0.09F, -0.06F, 0.2F, 0.02F, 0.30F, 0.12F, 0.38F, 0.22F, 0.47F, 0.5F, 0.58F, 0.45F, 0.80F, 0);
    static final Curve DOWN_TWIST = new Curve(0, 0, 0.08F, 0.28F, 0.19F, 0.48F, 0.30F, 0.1F, 0.40F, -0.04F, 0.55F, 0);
    static final Curve DOWN_DIP = new Curve(0, 0, 0.26F, 0, 0.37F, 1.6F, 0.46F, 0.5F, 0.57F, 1.2F, 0.70F, -0.2F, 0.80F, 0);
    static final Curve UP_BEND = new Curve(0, 0, 0.11F, 0.84F, 0.15F, 0.86F, 0.26F, 0.3F, 0.34F, 0, 0.44F, -0.1F, 0.57F, 0.16F, 0.68F, -0.05F, 0.86F, 0);
    static final Curve UP_TWIST = new Curve(0, 0, 0.14F, -0.05F, 0.28F, 0.05F, 0.43F, 0.48F, 0.55F, 0.08F, 0.65F, -0.1F, 0.86F, 0);
    static final Curve UP_DIP = new Curve(0, 0, 0.11F, 1.6F, 0.28F, -0.2F, 0.52F, -0.4F, 0.60F, 1.5F, 0.72F, -0.35F, 0.86F, 0);
    static final Curve DOWN_LOOK = new Curve(0, 0, 0.18F, 0.3F, 0.34F, 1, 0.58F, 1, 0.80F, 0);
    static final Curve UP_LOOK = new Curve(0, 0, 0.08F, 1, 0.22F, 0.8F, 0.40F, 0, 0.86F, 0);

    static final float[][] DOWN_LEAD = {
        {0, 0, TORSO, 4, 5, -2.8F}, {0.07F, 1, TORSO, 3.8F, 4, -3}, {0.13F, 1, TORSO, 7, 4.5F, -4},
        {0.22F, 1, BAG, 0.7F, 0.85F, 0.5F}, {0.34F, 1, BAG, 1, 0.66F, 0.9F}, {0.55F, 1, BAG, 1, 0.66F, 0.9F},
        {0.63F, 0.9F, BAG, 1, 1.0F, 0.6F}, {0.69F, 0.9F, BAG, 0.35F, 0.98F, 0.85F}, {0.80F, 0, BAG, 0.35F, 1.2F, 0.85F}};
    static final float[][] DOWN_OFF = {
        {0, 0, BAG, 1, 0.6F, 0.9F}, {0.09F, 0, BAG, 1, 0.6F, 0.9F}, {0.255F, 1, BAG, 1, 0.66F, 0.9F},
        {0.55F, 1, BAG, 1, 0.66F, 0.9F}, {0.64F, 0.7F, BAG, 1.15F, 0.95F, 0.6F}, {0.76F, 0, BAG, 1.15F, 0.95F, 0.6F}};
    static final float[][] UP_LEAD = {
        {0, 0, BAG, 1, 0.66F, 0.9F}, {0.10F, 1, BAG, 1, 0.66F, 0.9F}, {0.30F, 1, BAG, 1, 0.66F, 0.9F},
        {0.39F, 1, BAG, 0.55F, 1.0F, 0.4F}, {0.49F, 1, BAG, 0.45F, 1.0F, 0.3F}, {0.57F, 1, TORSO, 4.8F, 6.5F, -6},
        {0.66F, 1, TORSO, 5.6F, 10.2F, -3.6F}, {0.75F, 0.9F, TORSO, 5, 8.5F, -5}, {0.86F, 0, TORSO, 5, 11, -2}};
    static final float[][] UP_OFF = {
        {0, 0, BAG, 1, 0.66F, 0.9F}, {0.12F, 1, BAG, 1, 0.66F, 0.9F}, {0.32F, 1, BAG, 1, 0.6F, 0.9F},
        {0.45F, 0.5F, BAG, 1.1F, 0.4F, 0.6F}, {0.57F, 1, TORSO, 4.8F, 6.5F, -6}, {0.70F, 1, TORSO, 5.6F, 10.2F, -3.6F},
        {0.79F, 0.9F, TORSO, 5, 8.5F, -5}, {0.86F, 0, TORSO, 5, 11, -2}};

    // ------------------------------------------------------------ first person

    /** Where the bag is on its way from and to the back: behind the right shoulder, out of sight. */
    static final float[] BEHIND = {0, 0.95F, -0.75F, 0.35F, 0, 0, 0};
    /** The hands push from below, so its top comes behind and then nods through. */
    static final float[][] DOWN_VIEW = {
        {0.11F, 1.10F, -0.36F, -1.08F, 30, 0, -14},
        {0.165F, 0.80F, -0.27F, -1.26F, 22, 2, -15},
        {0.215F, 0.42F, -0.21F, -1.30F, 11, 5, -10},
        {0.30F, 0, -0.19F, -1.27F, -4, 6, 5},
        {0.385F, 0, -0.32F, -1.23F, -1, -5, -1}};
    static final float[][] UP_VIEW = {
        {0.27F, 0, -0.22F, -1.24F, 0, -5, 0},
        {0.36F, 0.36F, -0.13F, -1.30F, 7, 4, 9},
        {0.45F, 1.22F, -0.12F, -1.14F, 2, 8, -4}};

    /**
     * Hands are {t, kind, a, b, c, up, in, roll}: a place on the bag (a: 1 is its side, 0 its middle; b: 1 is its top; c: 0
     * is its back, 1 its front) or before the eye, and how the arm comes to it, in degrees: how steeply it points up, how far to
     * the middle, and the wrist (0: thumb up, 90: palm down).
     */
    static final float[][] VIEW_DOWN_LEAD = {
        {0, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54},
        {0.05F, VIEW, 0.92F, -0.40F, -0.92F, 32, -6, 44},
        {0.11F, BAG, 1.10F, 0.18F, 1.02F, 44, 12, 14}, {0.55F, BAG, 1.10F, 0.18F, 1.02F, 44, 12, 14},
        {0.585F, BAG, 1.16F, 0.12F, 1.02F, 42, 10, 18}, {0.64F, VIEW, 0.64F, -0.43F, -1.12F, 37, -6, 48},
        {0.80F, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54}};
    static final float[][] VIEW_DOWN_OFF = {
        {0.15F, VIEW, 0.60F, -1.0F, -0.85F, 50, 0, 40},
        {0.28F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8}, {0.565F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8},
        {0.60F, BAG, 1.12F, 0.21F, 1.00F, 45, 4, 12}, {0.66F, VIEW, 0.60F, -0.52F, -1.08F, 40, 2, 40},
        {0.78F, VIEW, 0.66F, -1.0F, -0.85F, 50, 0, 50}};
    /** Tossed away: the open hands swing on, down and apart. */
    static final float[][] VIEW_TOSS_LEAD = {
        {0, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54},
        {0.05F, VIEW, 0.92F, -0.40F, -0.92F, 32, -6, 44},
        {0.11F, BAG, 1.10F, 0.18F, 1.02F, 44, 12, 14}, {0.41F, BAG, 1.10F, 0.18F, 1.02F, 44, 12, 14},
        {0.46F, VIEW, 0.36F, -0.20F, -1.36F, 34, 6, 34}, {0.55F, VIEW, 0.62F, -0.44F, -1.18F, 30, -10, 62},
        {0.66F, VIEW, 0.75F, -0.51F, -1.05F, 32, -26, 56}, {0.80F, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54}};
    static final float[][] VIEW_TOSS_OFF = {
        {0.15F, VIEW, 0.60F, -1.0F, -0.85F, 50, 0, 40},
        {0.28F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8}, {0.41F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8},
        {0.47F, VIEW, 0.34F, -0.24F, -1.34F, 36, 4, 32}, {0.57F, VIEW, 0.62F, -0.56F, -1.14F, 32, -8, 60},
        {0.70F, VIEW, 0.70F, -1.0F, -0.90F, 44, -8, 60}};
    static final float[][] VIEW_UP_LEAD = {
        {0, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54},
        {0.09F, BAG, 1.10F, 0.18F, 1.02F, 44, 12, 14}, {0.45F, BAG, 1.10F, 0.18F, 1.02F, 40, 8, 20},
        {0.51F, VIEW, 1.35F, -0.34F, -0.95F, 44, 10, 30},
        {0.59F, VIEW, 0.76F, -0.33F, -0.96F, 56, 8, 22}, {0.64F, VIEW, 0.79F, -0.50F, -0.93F, 47, 5, 32},
        {0.70F, VIEW, 0.775F, -0.42F, -0.95F, 52, 6, 27}, {0.75F, VIEW, 0.78F, -0.43F, -0.96F, 50, 2, 32},
        {0.86F, VIEW, 0.73F, -0.47F, -1.05F, 33, -26, 54}};
    static final float[][] VIEW_UP_OFF = {
        {0.01F, VIEW, 0.66F, -1.0F, -0.85F, 50, 0, 40},
        {0.115F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8}, {0.28F, BAG, 1.05F, 0.27F, 1.00F, 48, 3, 8},
        {0.345F, VIEW, 0.36F, -0.66F, -1.02F, 40, 20, 30}, {0.42F, VIEW, 0.66F, -1.0F, -0.85F, 50, 0, 40},
        {0.52F, VIEW, 0.84F, -0.86F, -0.93F, 56, 6, 20},
        {0.61F, VIEW, 0.76F, -0.33F, -0.96F, 56, 8, 22}, {0.66F, VIEW, 0.79F, -0.50F, -0.93F, 47, 5, 32},
        {0.72F, VIEW, 0.775F, -0.42F, -0.95F, 52, 6, 27}, {0.775F, VIEW, 0.78F, -0.43F, -0.96F, 50, 2, 32},
        {0.86F, VIEW, 0.66F, -1.0F, -0.85F, 50, 0, 50}};
    /** How far from the eye a hand goes for the bag, and after one that was tossed away. */
    static final float REACH = 1.95F, FOLLOW = 1.5F;
    /** The wrists follow the bag's tilt this much, this late. */
    static final float WRIST = 0.7F, WRIST_LATE = 0.035F;
    /** How far each hand is in the move; before and after it is the game's own hand, or out of sight. */
    static final Curve DOWN_LEAD_IN = new Curve(0, 0, 0.07F, 1, 0.64F, 1, 0.80F, 0);
    static final Curve UP_LEAD_IN = new Curve(0, 0, 0.07F, 1, 0.75F, 1, 0.86F, 0);
    /** The straps: 1 in the fists, 0 let go and gone over the shoulder. The other hand does it all this much later. */
    static final Curve UP_STRAPS = new Curve(0.49F, 0, 0.57F, 1, 0.725F, 1, 0.785F, 0);
    static final Curve UP_SLACK = new Curve(0.50F, 0.8F, 0.58F, 0.9F, 0.64F, 0, 0.70F, 0.45F, 0.74F, 0.7F, 0.785F, 0.2F);
    static final float OFF_LATE = 0.02F;

    /** Hands with something in them make room: 1 is out of sight. */
    static final Curve DOWN_SINK = new Curve(0, 0, 0.09F, 1, 0.61F, 1, 0.75F, 0);
    static final Curve UP_SINK = new Curve(0, 0, 0.07F, 1, 0.70F, 1, 0.82F, 0);
    /** How far the bag on the ground is matched to the world's own field of view. */
    static final Curve DOWN_MATCH = new Curve(0, 0, 0.36F, 0, 0.54F, 1);
    static final Curve UP_MATCH = new Curve(0, 1, 0.11F, 1, 0.30F, 0);

    // ------------------------------------------------------------ the bag itself

    static final Curve DOWN_SHAPE = new Curve(0, 1, 0.30F, 1, 0.37F, 0.94F, 0.46F, 1.05F, 0.56F, 1);
    static final Curve UP_SHAPE = new Curve(0, 1, 0.08F, 1, 0.12F, 0.91F, 0.19F, 1.06F, 0.30F, 1.02F, 0.40F, 1, 0.55F, 1);
    static final Curve DOWN_TONGUE = new Curve(0, 0, 0.30F, 0, 0.37F, -0.05F, 0.43F, 0.35F, 0.50F, -0.03F, 0.56F, 0);
    static final Curve UP_TONGUE = new Curve(0, 0, 0.09F, 0, 0.16F, 0.5F, 0.25F, -0.05F, 0.33F, 0.12F, 0.42F, 0);

    private Clips() {}
}
