package dev.wildcatter.mc;

/**
 * The Minecraft line this jar is built for. Each line has its own copy under common/src/mc26_x; code that differs between lines
 * lives beside it in dev.wildcatter.mc, and the shared code calls it (MULTIVERSION-PLAN.md in the workspace root).
 */
public final class McLine {
	public static final String LINE = "26.1";

	private McLine() {
	}
}
