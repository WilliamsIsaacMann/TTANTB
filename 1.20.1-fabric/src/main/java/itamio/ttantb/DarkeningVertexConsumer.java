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
    public VertexConsumer vertex(double x, double y, double z) {
        delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer vertex(float x, float y, float z) {
        delegate.vertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) {
        delegate.color((int) (r * shade), (int) (g * shade), (int) (b * shade), a);
        return this;
    }

    @Override
    public VertexConsumer color(float r, float g, float b, float a) {
        delegate.color(r * shade, g * shade, b * shade, a);
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        delegate.uv(u, v);
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        delegate.overlayCoords(u, v);
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        delegate.uv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        delegate.normal(x, y, z);
        return this;
    }

    @Override
    public void endVertex() {
        delegate.endVertex();
    }

    @Override
    public void defaultColor(int r, int g, int b, int a) {
        delegate.defaultColor((int) (r * shade), (int) (g * shade), (int) (b * shade), a);
    }

    @Override
    public void unsetDefaultColor() {
        delegate.unsetDefaultColor();
    }
}
