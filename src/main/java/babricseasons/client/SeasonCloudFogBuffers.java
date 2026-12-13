package babricseasons.client;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * LWJGL 2.x buffer helpers for the cloud-only GL fog override.
 *
 * LWJGL's GL11.glGetFloat(...) binding performs a conservative BufferChecks
 * validation and requires room for 16 floats regardless of the queried pname.
 * GL_FOG_COLOR itself contains only four floats, so after the query we narrow
 * the buffer to those four components before passing it back to glFog(...).
 */
public final class SeasonCloudFogBuffers {
    public static final int GL_QUERY_FLOAT_CAPACITY = 16;
    public static final int COLOR_COMPONENTS = 4;

    private SeasonCloudFogBuffers() {
    }

    public static FloatBuffer newQueryBuffer() {
        return newDirectFloatBuffer(GL_QUERY_FLOAT_CAPACITY);
    }

    public static FloatBuffer newColorBuffer() {
        return newDirectFloatBuffer(COLOR_COMPONENTS);
    }

    public static FloatBuffer prepareForQuery(FloatBuffer buffer) {
        buffer.clear();
        if (buffer.remaining() < GL_QUERY_FLOAT_CAPACITY) {
            throw new IllegalArgumentException("GL float query buffer must have at least 16 remaining floats");
        }
        return buffer;
    }

    public static FloatBuffer prepareQueriedColor(FloatBuffer buffer) {
        buffer.position(0);
        buffer.limit(COLOR_COMPONENTS);
        return buffer;
    }

    public static FloatBuffer putColor(FloatBuffer buffer, float red, float green, float blue, float alpha) {
        buffer.clear();
        buffer.put(red).put(green).put(blue).put(alpha);
        buffer.flip();
        return buffer;
    }

    private static FloatBuffer newDirectFloatBuffer(int floats) {
        return ByteBuffer.allocateDirect(floats * Float.BYTES)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
    }
}
