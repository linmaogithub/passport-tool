package com.passport.enhanced;

/**
 * Configuration options for write operations.
 * Use Builder pattern to create instances.
 */
public class WriteOptions {

    private final boolean verifyAfterWrite;
    private final boolean createIfMissing;
    private final boolean forceOverwrite;
    private final boolean verbose;

    private WriteOptions(Builder builder) {
        this.verifyAfterWrite = builder.verifyAfterWrite;
        this.createIfMissing = builder.createIfMissing;
        this.forceOverwrite = builder.forceOverwrite;
        this.verbose = builder.verbose;
    }

    public boolean isVerifyAfterWrite() {
        return verifyAfterWrite;
    }

    public boolean isCreateIfMissing() {
        return createIfMissing;
    }

    public boolean isForceOverwrite() {
        return forceOverwrite;
    }

    public boolean isVerbose() {
        return verbose;
    }

    /**
     * Get default options.
     * @return WriteOptions with defaults: verify=false, createIfMissing=true,
     *         forceOverwrite=false, verbose=false
     */
    public static WriteOptions defaults() {
        return new Builder().build();
    }

    /**
     * Get options for safe write (verify enabled).
     * @return WriteOptions with verify=true
     */
    public static WriteOptions safeWrite() {
        return new Builder().verifyAfterWrite(true).build();
    }

    /**
     * Get options for batch write (silent, no verify).
     * @return WriteOptions with verify=false, verbose=false
     */
    public static WriteOptions batchWrite() {
        return new Builder().verifyAfterWrite(false).verbose(false).build();
    }

    @Override
    public String toString() {
        return "WriteOptions{" +
                "verifyAfterWrite=" + verifyAfterWrite +
                ", createIfMissing=" + createIfMissing +
                ", forceOverwrite=" + forceOverwrite +
                ", verbose=" + verbose +
                '}';
    }

    /**
     * Builder for WriteOptions.
     */
    public static class Builder {
        private boolean verifyAfterWrite = false;
        private boolean createIfMissing = true;
        private boolean forceOverwrite = false;
        private boolean verbose = false;

        /**
         * Enable verification after write (read back and compare).
         */
        public Builder verifyAfterWrite(boolean verify) {
            this.verifyAfterWrite = verify;
            return this;
        }

        /**
         * Enable auto-create file if missing.
         */
        public Builder createIfMissing(boolean create) {
            this.createIfMissing = create;
            return this;
        }

        /**
         * Enable force overwrite (replace existing data).
         */
        public Builder forceOverwrite(boolean force) {
            this.forceOverwrite = force;
            return this;
        }

        /**
         * Enable verbose logging.
         */
        public Builder verbose(boolean verbose) {
            this.verbose = verbose;
            return this;
        }

        /**
         * Build WriteOptions instance.
         */
        public WriteOptions build() {
            return new WriteOptions(this);
        }
    }
}