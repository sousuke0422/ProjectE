package moze_intel.projecte.gameObjs.entity;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.world.World;

import moze_intel.projecte.utils.WorldHelper;

public class EntityHomingArrow extends EntityArrow {

    private static final int DW_TARGET_ID = 31;
    private static final int NO_TARGET = -1;

    private int newTargetCooldown = 0;

    // Scratch space for the steering result, to avoid allocating every tick
    private final double[] heading = new double[3];

    public EntityHomingArrow(World world) {
        super(world);
    }

    public EntityHomingArrow(World world, EntityLivingBase par2, float par3) {
        super(world, par2, par3);
    }

    @Override
    public void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_TARGET_ID, NO_TARGET); // Target entity id
    }

    @Override
    public void onUpdate() {
        onEntityUpdate();

        this.canBePickedUp = 0;

        boolean inGround = WorldHelper.isArrowInGround(this);
        boolean homingAge = this.ticksExisted > 3;

        // Looked up once per tick, and again only after the watched target id has been changed
        EntityLiving target = homingAge ? getTarget() : null;
        if (!worldObj.isRemote && homingAge) {
            if (target != null && (!target.isEntityAlive() || inGround)) {
                dataWatcher.updateObject(DW_TARGET_ID, NO_TARGET);
                target = getTarget();
            }

            if (target == null && !inGround && newTargetCooldown <= 0) {
                if (findNewTarget()) {
                    target = getTarget();
                }
            } else {
                newTargetCooldown--;
            }
        }

        if (homingAge && target != null && !inGround) {
            this.worldObj.spawnParticle(
                "flame",
                this.posX + this.motionX / 4.0D,
                this.posY + this.motionY / 4.0D,
                this.posZ + this.motionZ / 4.0D,
                -this.motionX / 2,
                -this.motionY / 2 + 0.2D,
                -this.motionZ / 2);
            this.worldObj.spawnParticle(
                "flame",
                this.posX + this.motionX / 4.0D,
                this.posY + this.motionY / 4.0D,
                this.posZ + this.motionZ / 4.0D,
                -this.motionX / 2,
                -this.motionY / 2 + 0.2D,
                -this.motionZ / 2);

            // Rotate our motion towards the vector that points straight from the arrow to the target
            HomingArrowMath.steer(
                this.motionX,
                this.motionY,
                this.motionZ,
                target.posX - posX,
                target.boundingBox.minY + target.height - posY,
                target.posZ - posZ,
                heading);

            // Tell mc to adjust our rotation accordingly
            setThrowableHeading(heading[0], heading[1], heading[2], 1.0F, 0);
            super.onUpdate();

            // old homing code (sucks)
            // double d5 = target.posX - this.posX;
            // double d6 = target.boundingBox.minY + target.height - this.posY;
            // double d7 = target.posZ - this.posZ;
            //
            // this.setThrowableHeading(d5, d6, d7, 0.1F, 0.0F);
            // super.onUpdate();
        } else {
            super.onUpdate();
        }
    }

    /**
     * Targets the nearest living entity in range, if there is one.
     *
     * @return whether the watched target id was set
     */
    private boolean findNewTarget() {
        List<EntityLiving> candidates = worldObj
            .getEntitiesWithinAABB(EntityLiving.class, this.boundingBox.expand(8, 8, 8));
        EntityLiving nearest = HomingArrowMath.nearest(candidates, new HomingArrowMath.DistanceSq<EntityLiving>() {

            @Override
            public double of(EntityLiving candidate) {
                return EntityHomingArrow.this.getDistanceSqToEntity(candidate);
            }
        });

        if (nearest != null) {
            dataWatcher.updateObject(DW_TARGET_ID, nearest.getEntityId());
        }

        newTargetCooldown = 5;
        return nearest != null;
    }

    private EntityLiving getTarget() {
        return ((EntityLiving) worldObj.getEntityByID(dataWatcher.getWatchableObjectInt(DW_TARGET_ID)));
    }
}
