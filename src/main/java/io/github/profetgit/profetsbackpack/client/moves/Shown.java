package io.github.profetgit.profetsbackpack.client.moves;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A move as one picture of a player shows it in third person: what the body, the arms and the bag layer work from. */
public final class Shown {
    public final Move move;
    final float t;
    /** From the model's space to the world's, around {@link #feet}. */
    final Matrix4f model;
    final Vec3 feet;
    /** The set-down bag's frame and its block's corner, in the model's space. */
    final Matrix4f ground;
    final boolean far;
    final float walking;
    /** The carried bag's frame in the model's space, once the body is posed. */
    public final Matrix4f bag = new Matrix4f();
    public boolean posed;
    /** For the tests: how far each holding hand is from its grip, model pixels. */
    public static float handError, handErrorAt;
    /** For the tests: the carried bag's size beside the one on the ground and the one on the back; 0 is inside the two. */
    public static float sizeError;
    public static final Vector3f lastCarried = new Vector3f();

    Shown(Move move, float t, Matrix4f model, Vec3 feet, Matrix4f ground, boolean far, float walking) {
        this.move = move;
        this.t = t;
        this.model = model;
        this.feet = feet;
        this.ground = ground;
        this.far = far;
        this.walking = walking;
    }
}
