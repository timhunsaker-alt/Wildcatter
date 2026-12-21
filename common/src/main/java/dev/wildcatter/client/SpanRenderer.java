package dev.wildcatter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.wildcatter.Tuning;
import dev.wildcatter.block.InsulatorBlock;
import dev.wildcatter.block.InsulatorBlockEntity;
import dev.wildcatter.block.ConductorColours;
import dev.wildcatter.block.ServiceDrop;
import dev.wildcatter.circuit.Conductor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the overhead spans between insulators as sagging lines, in the conductor's colour in the world's standard (docs/thin-wires-plan.md,
 * DECIDED T5 (c)). The lower end of each span draws it.
 *
 * A low-voltage service drop (block/ServiceDrop: a neutral span with one or two hot spans between the same two places) is drawn as one
 * twisted bundle from the neutral's end: the bare aluminium messenger along the neutral's sag, each insulated hot wound round it and
 * breaking out to its own insulator over the last half metre at each end. Drawing only: every span stays its own conductor.
 */
public class SpanRenderer implements BlockEntityRenderer<InsulatorBlockEntity, SpanRenderer.State> {
	public static class State extends BlockEntityRenderState {
		/** The polylines to draw, in block units from this block: x, y, z per point. */
		final List<float[]> lines = new ArrayList<>();
		final List<int[]> colours = new ArrayList<>();
		final List<Float> widths = new ArrayList<>();
	}

	private static final float[] GAUGE_WIDTH = {1.0F, 1.35F, 1.7F, 2.1F};
	/** The bundle (docs/thin-wires-plan.md §6b, proposed): each hot's centre this far from the messenger's, in metres (half the 25.9 mm bundle plus a strand's lay). */
	public static final double HELIX_RADIUS = 0.03;
	/** One full turn of the hots round the messenger every this many metres. */
	public static final double LAY = 0.6;
	/** Over this many metres at each end the hots leave the bundle for their own insulators. */
	public static final double BREAKOUT = 0.5;

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(InsulatorBlockEntity entity, State state, float partialTick, Vec3 cameraPos,
			ModelFeatureRenderer.CrumblingOverlay breakProgress) {
		BlockEntityRenderState.extractBase(entity, state, breakProgress);
		state.lines.clear();
		state.colours.clear();
		state.widths.clear();
		ConductorColours.Colours colours = ConductorColours.Colours.active();
		Conductor conductor = entity.conductor();
		int color = ConductorColours.rgb(colours, conductor);
		BlockPos here = entity.getBlockPos();
		Level level = entity.getLevel();
		double hereY = InsulatorBlock.conductorY(entity.getBlockState());
		for (InsulatorBlockEntity.Span span : entity.spans()) {
			if (here.asLong() >= span.other().asLong()) {
				continue;
			}
			double thereY = level != null ? InsulatorBlock.conductorY(level.getBlockState(span.other())) : hereY;
			float width = (span.covered() ? 4.0F : 2.5F) * GAUGE_WIDTH[span.size().gauge().ordinal()];
			if (level != null && (conductor == Conductor.A || conductor == Conductor.B) && ServiceDrop.bundled(level, conductor, here, span.other(), span.tier())) {
				continue;   // drawn in its neutral's bundle
			}
			List<ServiceDrop.Run> hots = level != null && conductor == Conductor.N ? ServiceDrop.hots(level, here, span.other(), span.tier()) : List.of();
			double[] from = {0.5, hereY, 0.5};
			double[] to = {span.other().getX() - here.getX() + 0.5, span.other().getY() - here.getY() + thereY, span.other().getZ() - here.getZ() + 0.5};
			if (hots.isEmpty()) {
				add(state, sag(from, to, span.length(), Math.max(14, span.length() / 3)), color, width);
				continue;
			}
			// the service drop: the bare messenger, and each hot wound round it
			int segments = Math.max(14, (int) Math.ceil(span.length() / (LAY / 8)));
			double[][] messenger = sag(from, to, span.length(), segments);
			add(state, messenger, ConductorColours.BARE_ALUMINIUM, width);
			for (int k = 0; k < hots.size(); k++) {
				ServiceDrop.Run hot = hots.get(k);
				boolean straight = near(hot.a(), here);
				int[] start = straight ? hot.a() : hot.b();
				int[] end = straight ? hot.b() : hot.a();
				double[] hFrom = end(level, start, here);
				double[] hTo = end(level, end, here);
				double[][] own = sag(hFrom, hTo, span.length(), segments);
				double phase = hots.size() == 1 ? 0 : Math.PI * k;
				add(state, wound(messenger, own, span.length(), phase), ConductorColours.rgb(colours, hot.conductor()), width);
			}
		}
		// leads down to a cutout or a pole transformer: drawn from the insulator, slack
		for (InsulatorBlockEntity.Lead lead : entity.leads()) {
			double there = level != null && level.getBlockEntity(lead.to()) instanceof dev.wildcatter.block.LeadEnd end ? end.leadY() : 0.9;
			double[] from = {0.5, hereY, 0.5};
			double[] to = {lead.to().getX() - here.getX() + 0.5, lead.to().getY() - here.getY() + there, lead.to().getZ() - here.getZ() + 0.5};
			int length = Math.max(4, lead.length() * 2);
			add(state, sag(from, to, length, Math.max(14, length / 3)), color, (lead.covered() ? 4.0F : 2.5F) * GAUGE_WIDTH[lead.size().gauge().ordinal()]);
		}
	}

	private static boolean near(int[] p, BlockPos q) {
		return Math.abs(p[0] - q.getX()) <= ServiceDrop.REACH && Math.abs(p[1] - q.getY()) <= ServiceDrop.REACH && Math.abs(p[2] - q.getZ()) <= ServiceDrop.REACH;
	}

	/** An insulator's conductor point, in block units from {@code here}. */
	private static double[] end(Level level, int[] at, BlockPos here) {
		BlockPos pos = new BlockPos(at[0], at[1], at[2]);
		return new double[] {at[0] - here.getX() + 0.5, at[1] - here.getY() + InsulatorBlock.conductorY(level.getBlockState(pos)), at[2] - here.getZ() + 0.5};
	}

	/** A span's points: straight between its ends, less its sag (a parabola, Tuning#SPAN_SAG of its length at the middle). */
	static double[][] sag(double[] from, double[] to, int length, int segments) {
		double sag = Tuning.SPAN_SAG * length;
		double[][] out = new double[segments + 1][];
		for (int i = 0; i <= segments; i++) {
			double t = i / (double) segments;
			out[i] = new double[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t - sag * 4.0 * t * (1 - t), from[2] + (to[2] - from[2]) * t};
		}
		return out;
	}

	/**
	 * A hot wound round the messenger: at each point the messenger's, plus {@link #HELIX_RADIUS} turned {@link #LAY} per turn round its
	 * line, blended into the hot's own sag over {@link #BREAKOUT} at each end so it reaches its own insulator.
	 */
	static double[][] wound(double[][] messenger, double[][] own, int length, double phase) {
		int n = messenger.length;
		double[][] out = new double[n][];
		for (int i = 0; i < n; i++) {
			double t = i / (double) (n - 1);
			double[] p = messenger[i];
			double[] q = messenger[Math.min(n - 1, i + 1)];
			double[] r = messenger[Math.max(0, i - 1)];
			double[] tan = norm(new double[] {q[0] - r[0], q[1] - r[1], q[2] - r[2]});
			double[] up = Math.abs(tan[1]) > 0.95 ? new double[] {1, 0, 0} : new double[] {0, 1, 0};
			double[] u = norm(cross(tan, up));
			double[] v = cross(tan, u);
			double theta = 2 * Math.PI * t * length / LAY + phase;
			double[] wound = new double[3];
			for (int k = 0; k < 3; k++) {
				wound[k] = p[k] + HELIX_RADIUS * (Math.cos(theta) * u[k] + Math.sin(theta) * v[k]);
			}
			double s = Math.min(1, Math.min(t, 1 - t) * length / BREAKOUT);
			s = s * s * (3 - 2 * s);
			out[i] = new double[3];
			for (int k = 0; k < 3; k++) {
				out[i][k] = own[i][k] + (wound[k] - own[i][k]) * s;
			}
		}
		return out;
	}

	private static double[] cross(double[] a, double[] b) {
		return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	private static double[] norm(double[] a) {
		double len = Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
		return len < 1e-9 ? new double[] {1, 0, 0} : new double[] {a[0] / len, a[1] / len, a[2] / len};
	}

	private static void add(State state, double[][] points, int color, float width) {
		float[] flat = new float[points.length * 3];
		for (int i = 0; i < points.length; i++) {
			flat[i * 3] = (float) points[i][0];
			flat[i * 3 + 1] = (float) points[i][1];
			flat[i * 3 + 2] = (float) points[i][2];
		}
		state.lines.add(flat);
		state.colours.add(new int[] {color});
		state.widths.add(width);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.lines.isEmpty()) {
			return;
		}
		collector.submitCustomGeometry(poseStack, RenderTypes.LINES, (pose, vertices) -> {
			for (int l = 0; l < state.lines.size(); l++) {
				float[] pts = state.lines.get(l);
				int color = state.colours.get(l)[0];
				float width = state.widths.get(l);
				for (int i = 3; i < pts.length; i += 3) {
					float lx = pts[i] - pts[i - 3];
					float ly = pts[i + 1] - pts[i - 2];
					float lz = pts[i + 2] - pts[i - 1];
					float len = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
					if (len < 1e-6F) {
						continue;
					}
					float ux = lx / len;
					float uy = ly / len;
					float uz = lz / len;
					vertices.addVertex(pose, pts[i - 3], pts[i - 2], pts[i - 1]).setColor(color).setNormal(pose, ux, uy, uz).setLineWidth(width);
					vertices.addVertex(pose, pts[i], pts[i + 1], pts[i + 2]).setColor(color).setNormal(pose, ux, uy, uz).setLineWidth(width);
				}
			}
		});
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	/** NeoForge culls by this box, one block unless it is given: this draws well past its own block. No @Override: only NeoForge has it. */
	public net.minecraft.world.phys.AABB getRenderBoundingBox(InsulatorBlockEntity entity) {
		return WildcatterClient.EVERYWHERE;
	}

	@Override
	public int getViewDistance() {
		return 320;
	}

	@Override
	public boolean shouldRender(InsulatorBlockEntity entity, Vec3 cameraPos) {
		return true;
	}
}
