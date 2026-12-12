package com.onehumanawa.cfhcore.compat.iris;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

import net.neoforged.fml.ModList;

/** Queries Iris' public API only on the client, without linking it into the mod. */
public final class IrisSkyOwnership {
	private static final MethodHandle ACTIVE_PACK = findQuery();
	private static boolean queryFailed;

	private IrisSkyOwnership() {
	}

	public static boolean isShaderPackActive() {
		if (!ModList.get().isLoaded("iris")) {
			return false;
		}
		if (ACTIVE_PACK == null || queryFailed) {
			return true;
		}
		try {
			return (boolean) ACTIVE_PACK.invokeExact();
		} catch (RuntimeException | LinkageError exception) {
			// Unknown Iris state: do not draw over a renderer we can't identify.
			queryFailed = true;
			return true;
		} catch (Error error) {
			throw error;
		} catch (Throwable exception) {
			queryFailed = true;
			return true;
		}
	}

	private static MethodHandle findQuery() {
		if (!ModList.get().isLoaded("iris")) {
			return null;
		}
		try {
			Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			Object instance = lookup.findStatic(api, "getInstance", MethodType.methodType(api)).invoke();
			return lookup.findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
		} catch (Error error) {
			if (error instanceof LinkageError) {
				return null;
			}
			throw error;
		} catch (Throwable exception) {
			return null;
		}
	}
}
