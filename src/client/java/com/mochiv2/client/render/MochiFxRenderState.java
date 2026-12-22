package com.mochiv2.client.render;

import net.minecraft.block.BlockState;
import net.minecraft.client.render.entity.state.EntityRenderState;

/** Dữ liệu một khung hình của thực thể hiệu ứng (hệ render mới của 1.21.9+ tách state khỏi entity). */
public class MochiFxRenderState extends EntityRenderState {
    public int kind;
    public float yaw;
    public float pitch;
    public float size;
    public float extra;
    public int maxAge;
    /** Tuổi tính bằng tick, đã nội suy theo partial tick. */
    public float ageF;
    /** BlockState của mảnh đất giả (loại DEBRIS). */
    public BlockState block;
}
