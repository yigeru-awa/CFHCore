package com.onehumanawa.cfhcore.earlywindow.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.neoforged.fml.earlydisplay.ColourScheme;
import net.neoforged.fml.earlydisplay.DisplayWindow;
import net.neoforged.fml.earlydisplay.RenderElement;
import net.neoforged.fml.earlydisplay.RenderElement.DisplayContext;

/**
 * FML service loaded before the game module exists. FML owns GLFW, its scheduler, the framebuffer and the
 * resource-reload overlay. Only the list of elements painted inside that framebuffer changes.
 */
public final class HorizonWindow extends DisplayWindow {
	private static final System.Logger LOG = System.getLogger(HorizonWindow.class.getName());
	private Method overlayFactory;
	private BootDisplay display;
	private volatile boolean installed;

	@Override
	public String name() {
		return "horizonos";
	}

	@Override
	public Runnable start(String minecraft, String neoForge) {
		try {
			field("colourScheme").set(this, ColourScheme.BLACK);
		} catch (ReflectiveOperationException | RuntimeException failure) {
			LOG.log(System.Logger.Level.WARNING, "Using the default FML palette", failure);
		}

		Runnable tick = super.start(minecraft, neoForge);
		try {
			var scheduler = (ScheduledExecutorService) field("renderScheduler").get(this);
			// FML 4 queues initRender with a 1 ms delay on this same single-thread executor.
			// Queue behind that task, before its first 50 ms display tick. No GL calls until paint.
			scheduler.schedule(() -> install(minecraft), 1, TimeUnit.MILLISECONDS);
		} catch (ReflectiveOperationException | RuntimeException failure) {
			LOG.log(System.Logger.Level.WARNING, "Keeping the native FML display", failure);
		}
		return tick;
	}

	private static Field field(String name) throws NoSuchFieldException {
		Field field = DisplayWindow.class.getDeclaredField(name);
		field.setAccessible(true);
		return field;
	}

	private void install(String minecraft) {
		try {
			Field elements = field("elements");
			@SuppressWarnings("unchecked")
			List<RenderElement> original = (List<RenderElement>) elements.get(this);
			if (original == null) {
				return;
			}
			display = new BootDisplay(minecraft);
			RenderElement boot = element((context, frame) -> {
				if (installed) {
					try {
						display.paint(context, getFramebufferTextureId());
						return;
					} catch (RuntimeException | LinkageError failure) {
						installed = false;
						LOG.log(System.Logger.Level.WARNING, "Restoring FML loading indicators", failure);
					}
				}
				original.removeIf(item -> !item.render(context, frame));
			});
			// DisplayWindow calls removeIf on every frame, so its list must remain mutable.
			elements.set(this, new ArrayList<>(List.of(boot)));
			installed = true;
			LOG.log(System.Logger.Level.INFO, "HorizonOS early display installed");
		} catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
			LOG.log(System.Logger.Level.WARNING, "Keeping the native FML display", failure);
		}
	}

	/** FML 4's public RenderElement constructor takes two package-private functional interfaces. */
	private static RenderElement element(BiConsumer<DisplayContext, Integer> paint)
			throws ReflectiveOperationException {
		ClassLoader loader = RenderElement.class.getClassLoader();
		Class<?> renderer = Class.forName(RenderElement.class.getName() + "$Renderer", false, loader);
		Class<?> initializer = Class.forName(RenderElement.class.getName() + "$Initializer", false, loader);
		Object draw = Proxy.newProxyInstance(loader, new Class<?>[]{renderer}, (proxy, method, args) -> {
			paint.accept((DisplayContext) args[1], (Integer) args[2]);
			return null;
		});
		Object init = Proxy.newProxyInstance(loader, new Class<?>[]{initializer}, (proxy, method, args) -> draw);
		return RenderElement.class.getConstructor(initializer).newInstance(init);
	}

	@Override
	public void addMojangTexture(int textureId) {
		if (!installed) {
			super.addMojangTexture(textureId);
		}
	}

	/** Module.addReads is caller-sensitive. The stock implementation calls it from the FML module. */
	@Override
	public void updateModuleReads(ModuleLayer layer) {
		Module neoForge = layer.findModule("neoforge").orElseThrow();
		HorizonWindow.class.getModule().addReads(neoForge);
		Class<?> type = Class.forName(neoForge, "net.neoforged.neoforge.client.loading.NeoForgeLoadingOverlay");
		try {
			overlayFactory = type.getMethod("newInstance", Supplier.class, Supplier.class, Consumer.class, DisplayWindow.class);
		} catch (NoSuchMethodException failure) {
			throw new IllegalStateException("NeoForge loading overlay factory is unavailable", failure);
		}
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> Supplier<T> loadingOverlay(Supplier<?> minecraft, Supplier<?> reload,
			Consumer<Optional<Throwable>> finish, boolean fade) {
		try {
			return (Supplier<T>) overlayFactory.invoke(null, minecraft, reload, finish, this);
		} catch (ReflectiveOperationException failure) {
			throw new IllegalStateException("Cannot create NeoForge loading overlay", failure);
		}
	}

	@Override
	public void close() {
		display = null;
		super.close();
	}
}
