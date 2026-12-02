package dev.wildcatter.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/**
 * One point of a shock's arc channel ({@link dev.wildcatter.WildcatterParticles#ARC_CHANNEL}): a blue-white spark a quarter to two fifths
 * of a block across, at full brightness whatever the light round it, gone in two or three ticks. A line of them is the arc.
 */
public class ArcChannelParticle extends SingleQuadParticle {
	ArcChannelParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z, sprites.get(level.getRandom()));
		this.xd = 0;
		this.yd = 0;
		this.zd = 0;
		this.hasPhysics = false;
		this.gravity = 0;
		this.lifetime = 2 + random.nextInt(2);
		this.quadSize = 0.125F + random.nextFloat() * 0.075F;   // half the quad's side: 0.25 to 0.4 m across
		this.roll = random.nextFloat() * (float) Math.PI * 2;
		this.oRoll = roll;
		setColor(0.85F, 0.93F, 1.0F);
		setAlpha(1.0F);
	}

	@Override
	public void tick() {
		super.tick();
		setAlpha(1.0F - 0.5F * age / lifetime);
	}

	@Override
	protected int getLightCoords(float partialTick) {
		return 0xF000F0;
	}

	@Override
	protected Layer getLayer() {
		return Layer.TRANSLUCENT;
	}

	public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
				RandomSource random) {
			return new ArcChannelParticle(level, x, y, z, sprites);
		}
	}
}
