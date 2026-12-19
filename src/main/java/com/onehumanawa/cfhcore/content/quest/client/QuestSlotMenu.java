package com.onehumanawa.cfhcore.content.quest.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import com.onehumanawa.cfhcore.content.quest.QuestBook;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Goal;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Kind;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;
import com.onehumanawa.cfhcore.content.quest.QuestBook.Reward;

/** One icon menu owns a snapshot until its picker closes or its change is submitted. */
final class QuestSlotMenu {
	private final QuestScreen page;
	private final Quest q;
	private final boolean objective;
	private final int index, x, y;
	private final String revision = QuestClient.revision;
	private final List<Goal> goals;
	private final List<Reward> rewards;

	QuestSlotMenu(QuestScreen page, Quest q, boolean objective, int index, int x, int y) {
		this.page = page;
		this.q = q;
		this.objective = objective;
		this.index = index;
		this.x = x;
		this.y = y;
		goals = new ArrayList<>(q.goals());
		rewards = new ArrayList<>(q.rewards());
	}

	void open() {
		if (index < 0) {
			if (objective) {
				types();
			} else {
				page.menuAt(x, y, QuestPage.t("rewards.tab"));
				if (rewards.size() < QuestBook.MAX_REWARDS) {
					page.option("items", () -> page.items(x, y, item -> {
						rewards.add(new Reward(item, 1));
						apply();
					}));
				}
				if (q.xp() == 0) {
					page.option("xp", this::experience);
				}
			}
			return;
		}
		if (!objective && index == rewards.size()) {
			page.menuAt(x, y, QuestPage.t("xp.value", q.xp()));
			page.option("xp", this::experience);
			page.option("delete", () -> commit(q.icon(), 0));
			return;
		}
		if (objective) {
			var goal = goals.get(index);
			page.menuAt(x, y, goal.type() == Kind.CHECK ? QuestPage.t("check") : QuestPage.target(goal));
		} else {
			page.menuAt(x, y, QuestPage.icon(rewards.get(index).item()).getHoverName());
		}
		int size = objective ? goals.size() : rewards.size();
		if (index > 0) {
			page.option("slot.left", () -> move(-1));
		}
		if (index + 1 < size) {
			page.option("slot.right", () -> move(1));
		}
		if (objective) {
			Goal goal = goals.get(index);
			if (goal.type() != Kind.CHECK) {
				page.option("slot.target", () -> choose(goal.type()));
			}
			if (!goal.type().single()) {
				page.option("amount", () -> amount(goal.count(), count -> {
					goals.set(index, new Goal(goal.type(), goal.target(), count));
					apply();
				}));
			}
			page.option("slot.type", this::types);
			if (goal.type().item() && !goal.target().startsWith("#")) {
				page.option("slot.icon", () -> commit(goal.target(), q.xp()));
			}
		} else {
			Reward reward = rewards.get(index);
			page.option("slot.item", () -> page.items(x, y, key -> {
				rewards.set(index, new Reward(key, reward.count()));
				apply();
			}));
			page.option("amount", () -> amount(reward.count(), count -> {
				rewards.set(index, new Reward(reward.item(), count));
				apply();
			}));
			page.option("slot.icon", () -> commit(reward.item(), q.xp()));
		}
		if (!objective || size > 1) {
			page.option("delete", () -> {
				(objective ? goals : rewards).remove(index);
				apply();
			});
		}
	}

	private void move(int delta) {
		Collections.swap(objective ? goals : rewards, index, index + delta);
		apply();
	}

	private void types() {
		page.menuAt(x, y, QuestPage.t("goals"));
		for (Kind type : Kind.values()) {
			page.option(QuestPage.kind(type), () -> choose(type));
		}
	}

	private void choose(Kind type) {
		Goal previous = index < 0 ? null : goals.get(index);
		Consumer<String> replace = key -> {
			int count = previous == null || type.single() ? 1 : previous.count();
			var goal = new Goal(type, key, count);
			if (index < 0) {
				goals.add(goal);
			} else {
				goals.set(index, goal);
			}
			apply();
		};
		if (type == Kind.CHECK) {
			replace.accept("");
		} else if (type == Kind.SIGNAL || type == Kind.ADVANCEMENT) {
			String initial = previous != null && previous.type() == type ? previous.target() : "";
			page.slotInput(x, y, "target", initial, replace);
		} else if (previous != null && previous.type().item() && type.item() && previous.type() != type) {
			replace.accept(previous.target());
		} else {
			page.targets(x, y, 210, type, replace);
		}
	}

	private void experience() {
		amount(Math.max(1, q.xp()), value -> commit(q.icon(), value));
	}

	private void amount(int current, Consumer<Integer> change) {
		page.slotInput(x, y, "amount", Integer.toString(current), text -> {
			try {
				change.accept(Integer.parseInt(text));
			} catch (NumberFormatException e) {
				page.notice("error.count", QuestPage.RED);
			}
		});
	}

	private void apply() {
		commit(q.icon(), q.xp());
	}

	private void commit(String icon, int xp) {
		try {
			QuestBook.require(revision.equals(QuestClient.revision) && QuestPage.view().editor()
				&& q.equals(QuestClient.book.get(q.id())), "stale");
			var next = new Quest(q.id(), q.chapter(), q.title(), q.description(), icon, q.x(), q.y(),
				q.requires(), goals, rewards, xp, q.frame());
			if (!next.equals(q)) {
				page.save(next);
			}
		} catch (IllegalArgumentException e) {
			page.notice("error." + e.getMessage(), QuestPage.RED);
		}
	}
}
