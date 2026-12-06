package com.onehumanawa.cfhcore.content.interfaceui.client;

/** Frame-rate independent channels for the title selection bar, wash and type. Render-thread confined. */
public final class DSPMainMenuButton {
	private float bar;
	private float wash;
	private float type = .6F;
	private long previousMillis = -1;

	public void frame(long now, boolean over, boolean pressed, boolean reducedMotion) {
		float dt = previousMillis < 0 ? 0 : Math.clamp((now - previousMillis) * .001F, 0F, .25F);
		previousMillis = now;
		float target = over ? 1F : 0F;
		float typeTarget = over ? (pressed ? .65F : .7F) : .6F;
		bar = reducedMotion ? target : approach(bar, target, 15F, dt);
		wash = reducedMotion ? target : approach(wash, target, 10F, dt);
		type = reducedMotion ? typeTarget : approach(type, typeTarget, 30F, dt);
	}

	static float approach(float value, float target, float speed, float seconds) {
		if (Math.abs(target - value) < .00001F) {
			return target;
		}
		float weight = seconds <= .01F ? speed * seconds : 1F - (float) Math.pow(1F - .01F * speed, seconds * 100F);
		return value + (target - value) * weight;
	}

	float bar() {
		return bar;
	}

	float barX() {
		return -20F + 17F * bar;
	}

	float barHeight() {
		return 30F + 16F * bar;
	}

	float wash() {
		return wash;
	}

	float type() {
		return type;
	}
}
