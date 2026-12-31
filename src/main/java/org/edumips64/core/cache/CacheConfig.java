package org.edumips64.core.cache;

import java.util.Objects;

public class CacheConfig {
    public int size, blockSize, associativity;

    public CacheConfig(int size, int blockSize, int associativity) {
        this.size = size;
        this.blockSize = blockSize;
        this.associativity = associativity;
    }

    /** Checks that the cache can be simulated: the block size and the number of
     *  sets must be powers of two, because they are used to split addresses into
     *  tag, index and block offset.
     */
    public boolean isValid() {
        if (size <= 0 || associativity <= 0 || !isPowerOfTwo(blockSize)) {
            return false;
        }
        long setSize = (long) blockSize * associativity;
        return size % setSize == 0 && isPowerOfTwo(size / setSize);
    }

    private static boolean isPowerOfTwo(long n) {
        return n > 0 && (n & (n - 1)) == 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CacheConfig that = (CacheConfig) o;
        return size == that.size &&
                blockSize == that.blockSize &&
                associativity == that.associativity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(size, blockSize, associativity);
    }

    @Override
    public String toString() {
        return "{size:" + size + ", bsize:" + blockSize + ", assoc:" + associativity + '}';
    }
}