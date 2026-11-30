package com.ac.richui.core.result;

import java.util.UUID;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * 使用 UUID 生成结果引用的默认实现。
 */
public final class UuidResultReferenceGenerator implements ResultReferenceGenerator {
    private final Supplier<UUID> uuids;

    public UuidResultReferenceGenerator() {
        this(UUID::randomUUID);
    }

    UuidResultReferenceGenerator(Supplier<UUID> uuids) {
        this.uuids = Objects.requireNonNull(uuids);
    }
    /**
     * 生成带 result_ 前缀的新结果引用。
     */
    @Override
    public ResultReference next() {
        return new ResultReference("result_" + uuids.get());
    }
}
