package com.onehumanawa.cfhcore;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.ClassNode;

/** Inspect symbolic references in descriptors, annotations and method bodies without defining a game class. */
final class ArchiveClasses extends Remapper {
	private static final String ROOT = "com/onehumanawa/cfhcore/";
	private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
	private final Set<String> dependencies = new HashSet<>();

	private ArchiveClasses() {
		super(Opcodes.ASM9);
	}

	@Override
	public String map(String name) {
		dependencies.add(name);
		return name;
	}

	static void check(ZipFile game, ZipEntry entry, Set<String> mixins) throws IOException {
		var links = new ArchiveClasses();
		var node = new ClassNode();
		try (var input = game.getInputStream(entry)) {
			var reader = new ClassReader(input);
			reader.accept(new ClassRemapper(node, links), ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
		}
		if (!node.name.startsWith(ROOT) || !entry.getName().equals(node.name + ".class")) {
			throw new AssertionError("Unexpected class path " + entry.getName());
		}
		if (node.invisibleAnnotations != null && node.invisibleAnnotations.stream().anyMatch(a -> MIXIN.equals(a.desc))) {
			if (!mixins.remove(entry.getName())) {
				throw new AssertionError("Unregistered mixin " + node.name);
			}
		}
		boolean common = commonCode(node.name);
		for (String target : links.dependencies) {
			if (target.startsWith(ROOT) && game.getEntry(target + ".class") == null) {
				throw new AssertionError("Missing class " + target + " referenced by " + node.name);
			}
			if (common && clientCode(target) && !clientBootstrap(node.name, target)) {
				throw new AssertionError("Client reference in common code " + node.name + " -> " + target);
			}
			if (!node.name.startsWith(ROOT + "compat/") && optionalApi(target)) {
				throw new AssertionError("Optional API outside compatibility code " + node.name + " -> " + target);
			}
		}
	}

	private static boolean commonCode(String name) {
		// The ports use upstream side annotations and guarded registration instead of a uniform package layout.
		return !name.contains("/client/") && !name.startsWith(ROOT + "content/slate/")
			&& !name.startsWith(ROOT + "content/worldgen/") && !name.startsWith(ROOT + "foundation/ctm/");
	}

	private static boolean clientBootstrap(String owner, String target) {
		// The sole direct call to the client entry point is guarded by the physical distribution.
		return owner.equals(ROOT + "CFHCore") && target.equals(ROOT + "client/CFHClient");
	}

	private static boolean clientCode(String name) {
		return name.startsWith("net/minecraft/client/") || name.startsWith("net/neoforged/neoforge/client/")
			|| name.startsWith(ROOT) && name.contains("/client/");
	}

	private static boolean optionalApi(String name) {
		return name.startsWith("dev/emi/") || name.startsWith("mezz/jei/")
			|| name.startsWith("net/caffeinemc/mods/sodium/") || name.startsWith("net/irisshaders/iris/")
			|| name.startsWith("com/possible_triangle/sliceanddice/");
	}
}
