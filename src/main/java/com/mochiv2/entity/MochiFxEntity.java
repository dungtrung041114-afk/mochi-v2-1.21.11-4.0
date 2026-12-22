package com.mochiv2.entity;

import com.mochiv2.skill.AimUtil;
import com.mochiv2.skill.Combat;
import com.mochiv2.skill.MissileBlast;
import com.mochiv2.skill.MochiState;
import com.mochiv2.skill.SkillRegistry;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/**
 * Thực thể "hiệu ứng" dùng chung cho mọi chiêu: một loại (kind) + vài số thực đồng bộ qua DataTracker,
 * client vẽ mesh 3D tương ứng (xem client/render/FxModels). Hầu hết chỉ sống vài tick rồi tự biến mất.
 * Riêng CHARGE_SPHERE (bám tay người chơi) và MISSILE (đạn đấm, tự bay + va chạm) có logic ở server.
 */
public class MochiFxEntity extends Entity {
    public static final int DONUT_PUNCH = 0;  // vòng donut + cánh tay Haki (M1)
    public static final int CHARGE_SPHERE = 1; // khối cầu bột tụ lực (Z)
    public static final int MISSILE = 2;       // cú đấm tên lửa (Z)
    public static final int FIREBALL = 3;      // cầu lửa nổ
    public static final int PUDDLE = 4;        // vũng/hồ bột trắng dẹt
    public static final int DOME = 5;          // vòm sóng bột (X)
    public static final int SPIKE = 6;         // gai bột (X)
    public static final int SHOCK_RING = 7;    // vòng sóng áp lực sát đất
    public static final int TOWER = 9;         // một cột gai khổng lồ cao hơn 10 block, quanh thân có gai nhỏ (X)
    public static final int CLOTHESLINE = 10;  // dây bột + chùy gai quay quanh người dùng (C)
    public static final int BOLTS = 11;        // sét Haki đen viền trắng tỏa trên mặt đất (C)
    public static final int DEBRIS = 12;       // khối đất/đá 3D giả lấy từ BlockState mặt đất
    public static final int SPIRE = 8;         // cụm gai bột đâm từ đất (X): 1 gai giữa cao + nhiều gai cong xung quanh

    private static final TrackedData<Integer> KIND = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> MAX_AGE = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Float> FX_YAW = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> FX_PITCH = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> SIZE = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> EXTRA = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.FLOAT);

    private static final TrackedData<BlockState> DEBRIS_STATE = DataTracker.registerData(MochiFxEntity.class, TrackedDataHandlerRegistry.BLOCK_STATE);

    /** Tuổi riêng (tick) đếm độc lập ở server và client. */
    private int life;

    // --- chỉ dùng ở server ---
    private UUID ownerUuid;
    private Vec3d motion = Vec3d.ZERO;
    private float damage;
    private float blastRadius;
    private double traveled;
    private double maxRange;
    private boolean landed;
    private double groundY;

    public MochiFxEntity(EntityType<? extends MochiFxEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(KIND, 0);
        builder.add(MAX_AGE, 20);
        builder.add(FX_YAW, 0f);
        builder.add(FX_PITCH, 0f);
        builder.add(SIZE, 1f);
        builder.add(EXTRA, 0f);
        builder.add(DEBRIS_STATE, Blocks.DIRT.getDefaultState());
    }

    // ---------- Cấu hình (gọi trước khi spawn) ----------

    public void setup(int kind, float yaw, float pitch, float size, float extra, int maxAge) {
        dataTracker.set(KIND, kind);
        dataTracker.set(FX_YAW, yaw);
        dataTracker.set(FX_PITCH, pitch);
        dataTracker.set(SIZE, size);
        dataTracker.set(EXTRA, extra);
        dataTracker.set(MAX_AGE, maxAge);
    }

    public void setOwner(UUID uuid) {
        this.ownerUuid = uuid;
    }

    public void launch(Vec3d velocityPerTick, float damage, float blastRadius, double maxRange) {
        this.motion = velocityPerTick;
        this.damage = damage;
        this.blastRadius = blastRadius;
        this.maxRange = maxRange;
    }

    public void setDebrisState(BlockState state) { dataTracker.set(DEBRIS_STATE, state); }
    public BlockState getDebrisState() { return dataTracker.get(DEBRIS_STATE); }

    /** Mảnh đất văng: bay theo vận tốc ban đầu, rơi xuống mặt đất ở độ cao groundY rồi nằm yên. */
    public void launchDebris(Vec3d velocityPerTick, double groundY) {
        this.motion = velocityPerTick;
        this.groundY = groundY;
    }

    public int getKind() { return dataTracker.get(KIND); }
    public int getMaxAge() { return dataTracker.get(MAX_AGE); }
    public float getFxYaw() { return dataTracker.get(FX_YAW); }
    public float getFxPitch() { return dataTracker.get(FX_PITCH); }
    public float getSize() { return dataTracker.get(SIZE); }
    public float getExtra() { return dataTracker.get(EXTRA); }
    public int getLife() { return life; }

    // ---------- Tick ----------

    @Override
    public void tick() {
        super.tick();
        life++;
        if (getEntityWorld().isClient()) return;

        ServerWorld world = (ServerWorld) getEntityWorld();
        switch (getKind()) {
            case CHARGE_SPHERE -> tickChargeSphere(world);
            case MISSILE -> tickMissile(world);
            case DEBRIS -> tickDebris();
            default -> { }
        }
        if (!isRemoved() && life >= getMaxAge()) {
            discard();
        }
    }

    /** Khối cầu bám tay chủ nhân, to dần theo thời gian tụ lực; biến mất khi thả phím. */
    private void tickChargeSphere(ServerWorld world) {
        ServerPlayerEntity owner = ownerUuid == null ? null : world.getServer().getPlayerManager().getPlayer(ownerUuid);
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        MochiState state = MochiState.get(owner);
        if (!state.active || state.holdSkill != 0) {
            discard();
            return;
        }
        float frac = Math.min(1f, state.holdTicks / (float) SkillRegistry.get(0).maxHoldTicks);
        setPosition(AimUtil.handPos(owner));
        dataTracker.set(EXTRA, frac);
    }

    private void tickDebris() {
        if (getExtra() >= 1f || landed) return; // mode 1 (vòng miệng hố) chỉ là hoạt ảnh phía client
        Vec3d p = new Vec3d(getX(), getY(), getZ()).add(motion);
        motion = new Vec3d(motion.x * 0.985, motion.y - 0.05, motion.z * 0.985);
        if (motion.y < 0 && p.y <= groundY + 0.3) {
            p = new Vec3d(p.x, groundY + 0.3, p.z);
            landed = true;
            motion = Vec3d.ZERO;
        }
        setPosition(p);
    }

    /** Đạn đấm: bay thẳng, raycast block + thực thể mỗi tick, nổ khi chạm hoặc hết tầm. */
    private void tickMissile(ServerWorld world) {
        Vec3d start = new Vec3d(getX(), getY(), getZ());
        Vec3d end = start.add(motion);

        // Va chạm địa hình
        BlockHitResult blockHit = world.raycast(new RaycastContext(
                start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        Vec3d limit = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getPos();

        // Va chạm thực thể sống (bỏ qua chủ nhân)
        LivingEntity directHit = null;
        double best = start.squaredDistanceTo(limit);
        Box sweep = new Box(start, limit).expand(1.2);
        for (Entity e : world.getOtherEntities(this, sweep)) {
            if (!(e instanceof LivingEntity living) || !living.isAlive() || e.isSpectator()) continue;
            if (e.getUuid().equals(ownerUuid)) continue;
            Optional<Vec3d> hit = e.getBoundingBox().expand(0.4).raycast(start, limit);
            if (hit.isPresent()) {
                double d = start.squaredDistanceTo(hit.get());
                if (d <= best) {
                    best = d;
                    directHit = living;
                    limit = hit.get();
                }
            }
        }

        // Vệt lửa + bột phía sau đạn
        world.spawnParticles(ParticleTypes.FLAME, start.x, start.y, start.z, 4, 0.12, 0.12, 0.12, 0.02);
        world.spawnParticles(ParticleTypes.CLOUD, start.x, start.y, start.z, 3, 0.15, 0.15, 0.15, 0.01);

        traveled += motion.length();
        boolean hitSomething = directHit != null || blockHit.getType() != HitResult.Type.MISS;
        if (hitSomething || traveled >= maxRange) {
            setPosition(limit);
            ServerPlayerEntity owner = ownerUuid == null ? null : world.getServer().getPlayerManager().getPlayer(ownerUuid);
            MissileBlast.explode(world, owner, this, limit, damage, blastRadius, directHit);
            discard();
            return;
        }
        setPosition(end);
    }

    // ---------- Thực thể không tương tác, không lưu ----------

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readCustomData(ReadView view) { }

    @Override
    protected void writeCustomData(WriteView view) { }
}
