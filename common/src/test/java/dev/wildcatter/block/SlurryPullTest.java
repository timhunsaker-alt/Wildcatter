package dev.wildcatter.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import dev.wildcatter.fluid.Product;
import dev.wildcatter.fluid.Run;
import dev.wildcatter.fluid.SlurryAssay;
import dev.wildcatter.fluid.SlurryHold;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** A pull of slurry off one run, with stand-in source nodes. */
class SlurryPullTest {
	private static final String GALENA = "wildcatter:galena";

	/** A source that puts one slurry on its pipe from a {@link SlurryHold}. */
	private static final class Source implements FluidNode, Assayed {
		final SlurryHold hold = new SlurryHold();
		final Product product;

		Source(Product product, double kg, double galena) {
			this.product = product;
			hold.offer(product, kg, SlurryAssay.of(Map.of(GALENA, galena)));
		}

		Source(Product product, SlurryAssay assay, double kg) {
			this.product = product;
			hold.offer(product, kg, assay);
		}

		@Override
		public Product offers(BlockPos cell, Direction side) {
			return product;
		}

		@Override
		public double available(BlockPos cell, Direction side, Product p, Pull pull) {
			return hold.held(p);
		}

		@Override
		public double take(BlockPos cell, Direction side, Product p, double max, Pull pull) {
			return hold.give(p, max);
		}

		@Override
		public SlurryAssay assayOf(Product p) {
			return hold.assayOf(p);
		}
	}

	private static Lines.Line run(FluidNode... nodes) {
		List<Lines.Port> ports = new java.util.ArrayList<>();
		for (int i = 0; i < nodes.length; i++) {
			ports.add(new Lines.Port(nodes[i], new BlockPos(i, 0, 0), Direction.UP));
		}
		return new Lines.Line(Set.of(BlockPos.ZERO), ports, Run.of(List.of(Product.FINES_SLURRY)));
	}

	@Test
	void aPullCarriesTheAssayOfItsSource() {
		Source a = new Source(Product.FINES_SLURRY, 1000, 0.04);
		Slurry.Taken got = Slurry.take(run(a), Product.FINES_SLURRY, 250, null);
		assertEquals(250, got.kg(), 1e-9);
		assertEquals(0.04, got.assay().get(GALENA), 1e-12);
		assertEquals(750, a.hold.held(Product.FINES_SLURRY), 1e-9);
	}

	@Test
	void twoSourcesBlendByTheKgEachGave() {
		Source rich = new Source(Product.FINES_SLURRY, 300, 0.04);
		Source lean = new Source(Product.FINES_SLURRY, 100, 0.00);
		assertEquals("galena 4.00 %", Slurry.describe(run(lean, rich)), "the meter reads the first source that holds minerals");
		Slurry.Taken got = Slurry.take(run(rich, lean), Product.FINES_SLURRY, 400, null);
		assertEquals(400, got.kg(), 1e-9);
		assertEquals(0.03, got.assay().get(GALENA), 1e-12);
	}

	@Test
	void eachSourceIsToldBeforeTheBlend() {
		Source plain = new Source(Product.FINES_SLURRY, SlurryAssay.EMPTY, 100);
		Source marked = new Source(Product.FINES_SLURRY, SlurryAssay.of(Map.of(SlurryAssay.SOLIDS, 0.60)), 300);
		double[] solids = {0};
		List<Double> parts = new java.util.ArrayList<>();
		Slurry.Taken got = Slurry.take(run(marked, plain), Product.FINES_SLURRY, 400, null, part -> {
			parts.add(part.kg());
			solids[0] += part.kg() * part.assay().solids(0.40);
		});
		assertEquals(400, got.kg(), 1e-9);
		assertEquals(List.of(300.0, 100.0), parts);
		assertEquals(300 * 0.60 + 100 * 0.40, solids[0], 1e-9, "each at its own share: 60 % marked, 40 % for the one that does not say");
		assertEquals(0.45, got.assay().get(SlurryAssay.SOLIDS), 1e-12, "the blend alone would read 45 %, 180 kg: the unmarked tonnes as water");
	}

	@Test
	void aPullerNeverDrawsFromItself() {
		Source self = new Source(Product.FINES_SLURRY, 100, 0.04);
		assertEquals(0, Slurry.take(run(self), Product.FINES_SLURRY, 50, self).kg());
		assertNull(Slurry.describe(new Lines.Line(Set.of(), List.of(), Run.EMPTY)));
	}
}
