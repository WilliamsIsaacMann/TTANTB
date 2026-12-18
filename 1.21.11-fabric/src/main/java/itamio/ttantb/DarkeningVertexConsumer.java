package itamio.ttantb;

import com.mojang.blaze3d.vertex.VertexConsumer;

/** Vertex consumer that multiplies every vertex colour by a fixed shade. */
public final class DarkeningVertexConsumer implements VertexConsumer {
    private final VertexConsumer delegate;
    private final float shade;

    public DarkeningVertexConsumer(VertexConsumer delegate, float shade) {
        this.delegate = delegate;
        this.shade = shade;
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        delegate.setColor((int) (r * shade), (int) (g * shade), (int) (b * shade), a);
        return this;
    }

    @Override
    public VertexConsumer setColor(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * shade);
        int g = (int) (((argb >> 8) & 0xFF) * shade);
        int b = (int) ((argb & 0xFF) * shade);
        delegate.setColor((a << 24) | (r << 16) | (g << 8) | b);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setLineWidth(float width) {
        delegate.setLineWidth(width);
        return this;
    }
}
