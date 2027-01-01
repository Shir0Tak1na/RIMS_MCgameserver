package io.github.shir0tak1na.rims.core;

/**
 * Size of one loaded structure template in blocks, read through {@link LoadedTemplate#size()}.
 *
 * <p>Split out of the Minecraft-facing code so a unit test can describe a template without a
 * server, and so the {@code blocks=} counter of a {@link BuildReport} has one obvious source. The
 * legacy colour templates carry air as well as coloured concrete, so {@link #volume()} is the
 * volume the template covers, not its non-air block count.</p>
 *
 * @param x width in blocks, never negative
 * @param y height in blocks, never negative
 * @param z depth in blocks, never negative
 */
record TemplateSize(int x, int y, int z) {
    /** Size of a slot whose template could not be read, so no volume is known. */
    static final TemplateSize ZERO = new TemplateSize(0, 0, 0);

    TemplateSize {
        if (x < 0 || y < 0 || z < 0) {
            throw new IllegalArgumentException("a template size must not be negative, got "
                    + x + "x" + y + "x" + z);
        }
    }

    /** Volume in blocks, {@code x * y * z}; {@code 0} for {@link #ZERO}. */
    int volume() {
        return x * y * z;
    }

    /** {@code 5x3x5}, the shape the mapgen log lines use. */
    String describe() {
        return x + "x" + y + "x" + z;
    }
}
