package com.example.nova.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class Cosmetics extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static boolean halo = true;
    static boolean cape = true;
    static boolean wings = false;

    // Uses Minecraft's own block textures, so no image files are needed
    private static final ResourceLocation GOLD = new ResourceLocation("textures/block/gold_block.png");
    private static final ResourceLocation PURPLE = new ResourceLocation("textures/block/purple_wool.png");
    private static final ResourceLocation WHITE = new ResourceLocation("textures/block/white_wool.png");

    private final ModelPart haloPart = part(CubeListBuilder.create()
            .addBox(-5, -12, -5, 10, 1, 1).addBox(-5, -12, 4, 10, 1, 1)
            .addBox(-5, -12, -4, 1, 1, 8).addBox(4, -12, -4, 1, 1, 8));
    private final ModelPart capePart = part(CubeListBuilder.create().addBox(-5, 0, 2.2f, 10, 16, 1));

    private final ModelPart wingsPart = part(CubeListBuilder.create()
            .addBox(-14, -2, 3.5f, 12, 3, 1).addBox(-12, 1, 3.5f, 10, 3, 1).addBox(-9, 4, 3.5f, 7, 3, 1)
            .addBox(2, -2, 3.5f, 12, 3, 1).addBox(2, 1, 3.5f, 10, 3, 1).addBox(2, 4, 3.5f, 7, 3, 1));

    private Cosmetics(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ModelPart part(CubeListBuilder cubes) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("main", cubes, PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("main");
    }

    static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerRenderer player) helper.register(new Cosmetics(player));
        });
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbAmount, float tickDelta, float age, float headYaw, float headPitch) {
        if (player != Minecraft.getInstance().player || player.isInvisible()) return;
        if (halo) draw(pose, buffers, light, getParentModel().head, haloPart, GOLD);
        if (cape) draw(pose, buffers, light, getParentModel().body, capePart, PURPLE);
        if (wings) draw(pose, buffers, light, getParentModel().body, wingsPart, WHITE);
    }

    private void draw(PoseStack pose, MultiBufferSource buffers, int light, ModelPart follow,
                      ModelPart item, ResourceLocation texture) {
        pose.pushPose();
        follow.translateAndRotate(pose);
        item.render(pose, buffers.getBuffer(RenderType.entitySolid(texture)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
