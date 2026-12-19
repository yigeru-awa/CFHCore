package com.onehumanawa.cfhcore.compat.iris.client;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import com.google.common.collect.ImmutableList;

/**
 * Per-pipeline history for the default Unbound r5.10.1 Overworld programs.
 * Composite writes both reflection outputs and composite6 writes TAA at every pixel.
 * No other pass writes these attachments. Swapping their roles after final therefore
 * preserves the next frame's inputs without copying pixels. Never rotate colortex4,
 * which also receives partial terrain writes from multiple framebuffers.
 */
public final class IrisHistory {
	private static final String SHA512 = "a4dd92aad49c96db70c12e5958febb45aea39db9d05705b9e7cab564c3e24c7b"
		+ "41ed39ce900a955747f2505728198b996320117429a26854781ec47264dbad02";
	private static final int OUTPUT_MASK = (1 << 1) | (1 << 2) | (1 << 7);
	private final Output[] outputs = new Output[8];

	/** Match the local archive once at load. Renaming it is safe, editing its programs is not. */
	public static boolean isUnbound(Path root) {
		try {
			URI uri = root.toUri();
			if (!"jar".equals(uri.getScheme())) {
				return false;
			}
			String path = uri.getRawSchemeSpecificPart();
			int split = path.lastIndexOf("!/");
			if (split < 0 || !path.substring(split).matches("!/shaders/?")) {
				return false;
			}
			URI archive = URI.create(path.substring(0, split));
			if (!"file".equals(archive.getScheme())) {
				return false;
			}
			Path file = Path.of(archive);
			if (Files.size(file) != 567670L) {
				return false;
			}
			MessageDigest digest = MessageDigest.getInstance("SHA-512");
			try (var stream = Files.newInputStream(file)) {
				byte[] buffer = new byte[16384];
				for (int count; (count = stream.read(buffer)) != -1;) {
					digest.update(buffer, 0, count);
				}
			}
			return SHA512.equals(HexFormat.of().formatHex(digest.digest()));
		} catch (IOException | NoSuchAlgorithmException | RuntimeException ignored) {
			return false;
		}
	}

	/** Iris rebuilds both composite framebuffers on resize. Capture the new writable slots each time. */
	public void record(int[] layout, int slot, Object target, Object framebuffer) {
		if (layout.length != 2 || !(target instanceof Pair pair) || !(framebuffer instanceof Framebuffer fb)) {
			return;
		}
		if ((layout[0] == 7 && layout[1] == 1) || (layout[0] == 3 && layout[1] == 2 && slot == 1)) {
			outputs[layout[slot]] = new Output(pair, fb, slot);
		}
	}

	/** Only take over a complete, verified set. All other swaps retain Iris's original order. */
	public ImmutableList<?> remainingCopies(ImmutableList<?> copies) {
		ImmutableList.Builder<Object> remaining = ImmutableList.builder();
		int found = 0;
		for (Object copy : copies) {
			if (!(copy instanceof Copy pass)) {
				return copies;
			}
			int index = pass.cfhcore$target();
			if (index == 1 || index == 2 || index == 7) {
				if (outputs[index] == null || (found & (1 << index)) != 0) {
					return copies;
				}
				found |= 1 << index;
			} else {
				remaining.add(copy);
			}
		}
		return found == OUTPUT_MASK ? remaining.build() : copies;
	}

	/** The sampler suppliers resolve the current texture IDs lazily on the next draw. */
	public void rotate() {
		outputs[1].rotate();
		outputs[2].rotate();
		outputs[7].rotate();
	}

	private record Output(Pair target, Framebuffer framebuffer, int slot) {
		void rotate() {
			framebuffer.cfhcore$attach(slot, target.cfhcore$rotate());
		}
	}

	public interface Pack {
		boolean cfhcore$isUnbound();
	}

	public interface Programs {
		boolean cfhcore$canRotate();
	}

	public interface Targets {
		IrisHistory cfhcore$history();
		void cfhcore$unusedDepth(String name);
	}

	public interface Pair {
		int cfhcore$rotate();
	}

	public interface Framebuffer {
		void cfhcore$attach(int slot, int texture);
	}

	public interface Copy {
		int cfhcore$target();
	}
}
