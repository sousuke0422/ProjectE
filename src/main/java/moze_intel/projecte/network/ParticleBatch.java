package moze_intel.projecte.network;

import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import moze_intel.projecte.network.codec.ParticleList;
import moze_intel.projecte.network.packets.ParticlePKT;

/**
 * Collects the particles of one kind that one action spawns, to send them in one packet per player instead of one
 * packet per particle.
 * <p>
 * Every particle keeps the point it is sent around: on {@link #send}, a player receives exactly the particles whose
 * point is closer than {@link #RANGE}, like with a {@link PacketHandler#sendToAllAround} per particle. Must be used
 * server side.
 */
public final class ParticleBatch {

    /** The distance the particles are sent to, the one the single packets were sent with. */
    public static final double RANGE = 32;
    /** A batch is sent on its own when it reaches this size, so a packet stays far below the size limit. */
    private static final int MAX_PARTICLES = 2048;

    private final String name;
    private final int dimension;
    private ParticleList particles;
    /** x, y, z of the point every particle is sent around */
    private double[] targets = new double[12];

    public ParticleBatch(String name, int dimension) {
        this.name = name;
        this.dimension = dimension;
        this.particles = new ParticleList(name);
    }

    /**
     * Adds a particle without velocity.
     *
     * @param targetX The point the particle is sent around, with y and z.
     */
    public void add(double x, double y, double z, double targetX, double targetY, double targetZ) {
        add(x, y, z, 0, 0, 0, targetX, targetY, targetZ);
    }

    public void add(double x, double y, double z, double velX, double velY, double velZ, double targetX, double targetY,
        double targetZ) {
        int i = particles.size() * 3;
        if (i == targets.length) {
            targets = Arrays.copyOf(targets, targets.length * 2);
        }
        targets[i] = targetX;
        targets[i + 1] = targetY;
        targets[i + 2] = targetZ;
        particles.add(x, y, z, velX, velY, velZ);

        if (particles.size() >= MAX_PARTICLES) {
            send();
        }
    }

    /**
     * Sends the particles added so far to the players in range and empties the batch.
     */
    @SuppressWarnings("unchecked")
    public void send() {
        if (particles.size() == 0) {
            return;
        }

        ParticlePKT packetForAll = null;
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && server.getConfigurationManager() != null) {
            for (EntityPlayerMP player : (List<EntityPlayerMP>) server.getConfigurationManager().playerEntityList) {
                if (player.dimension != dimension) {
                    continue;
                }

                ParticleList selected = particles.selectInRange(targets, player.posX, player.posY, player.posZ, RANGE);
                if (selected == particles) {
                    if (packetForAll == null) {
                        packetForAll = new ParticlePKT(particles);
                    }
                    PacketHandler.sendTo(packetForAll, player);
                } else if (selected != null) {
                    PacketHandler.sendTo(new ParticlePKT(selected), player);
                }
            }
        }

        // The sent list belongs to its packets now, they are written on the network thread
        particles = new ParticleList(name);
    }
}
