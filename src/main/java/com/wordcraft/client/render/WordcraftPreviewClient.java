package com.wordcraft.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wordcraft.config.CharsetManager;
import com.wordcraft.util.WordcraftText;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class WordcraftPreviewClient {
    private static final Map<BlockPos, PreviewData> PREVIEWS = new HashMap<>();
    private static final float GHOST_ALPHA = 0.5f;

    private WordcraftPreviewClient() {}

    public static void register() {
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
            var client = Minecraft.getInstance();
            var level = client.level;
            if (level == null || PREVIEWS.isEmpty()) {
                return;
            }
            Vec3 cameraPos = context.worldState().cameraRenderState.pos;
            if (cameraPos == null) {
                cameraPos = client.gameRenderer.getMainCamera().position();
            }
            PoseStack matrices = context.matrices();
            matrices.pushPose();
            matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);
            BlockRenderDispatcher blockRenderer = client.getBlockRenderer();
            var bufferSource = client.renderBuffers().bufferSource();
            MultiBufferSource consumers = new GhostBufferSource(bufferSource, GHOST_ALPHA);

            for (Map.Entry<BlockPos, PreviewData> entry : PREVIEWS.entrySet()) {
                BlockPos pos = entry.getKey();
                if (pos == null) {
                    continue;
                }
                PreviewData data = entry.getValue();
                if (data == null || data.word == null || data.word.isEmpty()) {
                    continue;
                }
                double distSq = pos.distToCenterSqr(cameraPos.x, cameraPos.y, cameraPos.z);
                if (distSq > 128 * 128) {
                    continue;
                }
                renderGhostWord(level, blockRenderer, consumers, matrices, pos, data);
            }
            bufferSource.endBatch(RenderTypes.translucentMovingBlock());
            matrices.popPose();
        });
    }

    public static void setPreview(BlockPos pos, String word, String blockId, int direction2d) {
        if (pos == null) {
            return;
        }
        if (word == null || word.isEmpty()) {
            PREVIEWS.remove(pos);
            return;
        }
        BlockState blockState = WordcraftText.blockStateFromId(blockId);
        Direction direction = Direction.from2DDataValue(direction2d);
        PREVIEWS.put(pos, new PreviewData(word, blockState, direction));
    }

    public static void clearPreview(BlockPos pos) {
        if (pos != null) {
            PREVIEWS.remove(pos);
        }
    }

    private static void renderGhostWord(net.minecraft.client.multiplayer.ClientLevel level, BlockRenderDispatcher blockRenderer, MultiBufferSource consumers, PoseStack matrices, BlockPos base, PreviewData data) {
        int stepX = data.direction.getStepX();
        int stepZ = data.direction.getStepZ();
        int offsetX = 0;
        BlockPos origin = base.above();
        for (char c : data.word.toCharArray()) {
            boolean[][] pattern = CharsetManager.getPattern(c);
            if (pattern != null) {
                for (int row = 0; row < WordcraftText.CHAR_HEIGHT; row++) {
                    for (int col = 0; col < WordcraftText.CHAR_WIDTH; col++) {
                        if (!pattern[row][col]) {
                            continue;
                        }
                        int distance = offsetX + col;
                        BlockPos target = origin.offset(stepX * distance, WordcraftText.CHAR_HEIGHT - 1 - row, stepZ * distance);
                        int light = LevelRenderer.getLightColor(level, target);
                        matrices.pushPose();
                        matrices.translate(target.getX(), target.getY(), target.getZ());
                        blockRenderer.renderSingleBlock(data.blockState, matrices, consumers, light, OverlayTexture.NO_OVERLAY);
                        matrices.popPose();
                    }
                }
            }
            offsetX += WordcraftText.CHAR_WIDTH + WordcraftText.CHAR_SPACING;
        }
    }

    private record PreviewData(String word, BlockState blockState, Direction direction) {}

    private static final class GhostBufferSource implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private final int alpha;

        private GhostBufferSource(MultiBufferSource delegate, float alpha) {
            this.delegate = delegate;
            this.alpha = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer getBuffer(RenderType renderType) {
            return new AlphaVertexConsumer(delegate.getBuffer(RenderTypes.translucentMovingBlock()), alpha);
        }
    }

    private static final class AlphaVertexConsumer implements com.mojang.blaze3d.vertex.VertexConsumer {
        private final com.mojang.blaze3d.vertex.VertexConsumer delegate;
        private final int alpha;

        private AlphaVertexConsumer(com.mojang.blaze3d.vertex.VertexConsumer delegate, int alpha) {
            this.delegate = delegate;
            this.alpha = alpha;
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer addVertex(float x, float y, float z) {
            return delegate.addVertex(x, y, z);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setColor(int r, int g, int b, int a) {
            return delegate.setColor(r, g, b, alpha);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setColor(int color) {
            return delegate.setColor((color & 0x00FFFFFF) | (alpha << 24));
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv(float u, float v) {
            return delegate.setUv(u, v);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv1(int u, int v) {
            return delegate.setUv1(u, v);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setUv2(int u, int v) {
            return delegate.setUv2(u, v);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setNormal(float x, float y, float z) {
            return delegate.setNormal(x, y, z);
        }

        @Override
        public com.mojang.blaze3d.vertex.VertexConsumer setLineWidth(float width) {
            return delegate.setLineWidth(width);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad quad, float r, float g, float b, float a, int packedLight, int packedOverlay) {
            delegate.putBulkData(pose, quad, r, g, b, alpha / 255f, packedLight, packedOverlay);
        }

        @Override
        public void putBulkData(PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad quad, float[] brightness, float r, float g, float b, float a, int[] lights, int packedOverlay) {
            delegate.putBulkData(pose, quad, brightness, r, g, b, alpha / 255f, lights, packedOverlay);
        }
    }
}
