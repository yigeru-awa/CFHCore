package com.onehumanawa.cfhcore.foundation.ctm;

import java.util.NoSuchElementException;
import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * Holds the block currently being rendered, so that {@link CTMBakedModel} can re-map its
 * quads according to the block's neighbours even though {@code BakedModel.getQuads}
 * itself has no world context. A {@link com.onehumanawa.cfhcore.foundation.ctm.mixin.ModelBlockRendererMixin}
 * supplies a context for models that can request connected quads during tessellation.
 * <p>
 * The stack makes it safe for a wrapped model's quads to be re-rendered from within the
 * same render pass, and keeps render threads separate.
 */
public final class CTMRenderState {

	private static final ThreadLocal<Stack> STACK = ThreadLocal.withInitial(Stack::new);

	public record Context(BlockAndTintGetter level, BlockPos pos) {}

	// CFH: only the deepest nesting allocates. The bottom frame is an empty sentinel.
	private static final class Stack {
		private Frame top = new Frame(null);
	}

	static final class Frame {
		private final Frame parent;
		private Frame child;
		BlockAndTintGetter level;
		BlockPos pos;

		private Frame(Frame parent) {
			this.parent = parent;
		}
	}

	private CTMRenderState() {}

	public static void push(BlockAndTintGetter level, BlockPos pos) {
		Stack stack = STACK.get();
		Frame top = stack.top;
		if (top.child == null) {
			top.child = new Frame(top);
		}
		top.child.level = level;
		top.child.pos = pos;
		stack.top = top.child;
	}

	public static void pop() {
		Stack stack = STACK.get();
		Frame top = stack.top;
		if (top.parent == null) {
			throw new NoSuchElementException();
		}
		// Render workers outlive chunks and worlds. Never retain a slice or its mutable position.
		top.level = null;
		top.pos = null;
		stack.top = top.parent;
	}

	@Nullable
	static Frame frame() {
		Frame top = STACK.get().top;
		return top.parent == null ? null : top;
	}

	/** Returns a stable snapshot for callers that keep the context after this block is rendered. */
	@Nullable
	public static Context current() {
		Frame frame = frame();
		return frame == null ? null : new Context(frame.level, frame.pos);
	}
}
