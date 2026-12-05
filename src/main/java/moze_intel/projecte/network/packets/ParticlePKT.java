package moze_intel.projecte.network.packets;

import net.minecraft.client.Minecraft;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import moze_intel.projecte.network.codec.ParticleList;

/**
 * Spawns one or more particles of one kind on the client. To send several particles from one place in the code, use
 * {@link moze_intel.projecte.network.ParticleBatch}.
 */
public class ParticlePKT implements IMessage {

    private ParticleList particles;

    public ParticlePKT() {}

    public ParticlePKT(String name, double x, double y, double z) {
        this(name, x, y, z, 0, 0, 0);
    }

    public ParticlePKT(String name, double x, double y, double z, double velX, double velY, double velZ) {
        particles = new ParticleList(name);
        particles.add(x, y, z, velX, velY, velZ);
    }

    /**
     * @param particles Must not be changed anymore, the packet is written later and maybe more than once.
     */
    public ParticlePKT(ParticleList particles) {
        this.particles = particles;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        particles = ParticleList.read(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        particles.write(buffer);
    }

    public static class Handler implements IMessageHandler<ParticlePKT, IMessage> {

        @Override
        public IMessage onMessage(final ParticlePKT message, MessageContext ctx) {
            ParticleList particles = message.particles;

            for (int i = 0; i < particles.size(); i++) {
                Minecraft.getMinecraft().theWorld.spawnParticle(
                    particles.getName(),
                    particles.getX(i),
                    particles.getY(i),
                    particles.getZ(i),
                    particles.getVelX(i),
                    particles.getVelY(i),
                    particles.getVelZ(i));
            }
            return null;
        }
    }
}
