package workshop;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

/** Soft trousers follow the existing humanoid bones, so the waist never follows a single leg. */
final class LegCoverage {
    static void add(PartDefinition root) {
        // The waistband caps the lower torso, including the optional player jacket.
        root.getChild("body").addOrReplaceChild("wa_pelvis",CubeListBuilder.create()
            .texOffs(192,110).addBox(-4.5f,9.4f,-2.5f,9,3,5,
                new CubeDeformation(-.19f,.04f,-.19f)),PartPose.ZERO);
        // Cover the vanilla pants overlay (4x12x4 plus .25 deformation).
        // Slightly different depth avoids coincident visible surfaces where the thighs meet.
        for (boolean left : new boolean[]{false,true}) {
            root.getChild(left?"left_leg":"right_leg").addOrReplaceChild("wa_liner",CubeListBuilder.create()
                .texOffs(220,100).addBox(-2.5f,-.5f,-2.5f,5,13,5,
                    new CubeDeformation(-.23f,-.22f,left?-.235f:-.24f)),PartPose.ZERO);
        }
    }
    private LegCoverage() {}
}
