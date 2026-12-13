package org.fastfilter.utils;

/**
 * FemAlloy: minimal stand-in for the {@code fastfilter_java} Hash helper.
 *
 * <p>The upstream extension sources use {@code org.fastfilter.utils.Hash} from the
 * {@code io.github.fastfilter.fastfilter_java:fastfilter} artifact, which is not
 * available on the Maven repositories this module resolves against. Only the two
 * methods below are used, so a self-consistent implementation is provided here.
 */
public final class Hash {

    private Hash() {
    }

    /** FNV-1a with a seed, matching the usage in the romanizer dictionary. */
    public static long hash64(long value, long seed) {
        long hash = 0xcbf29ce484222325L ^ seed;
        for (int i = 0; i < 8; i++) {
            hash ^= (value >>> (i * 8)) & 0xffL;
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    /** Maps a 32-bit hash to {@code [0, n)} with the multiply-shift method. */
    public static int reduce(int hash, int n) {
        return (int) (((hash & 0xffffffffL) * n) >>> 32);
    }
}
