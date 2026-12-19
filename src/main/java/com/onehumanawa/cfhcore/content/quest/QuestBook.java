package com.onehumanawa.cfhcore.content.quest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Immutable, validated dependency graph. Definitions are shared, progress belongs to a player or a team. */
public final class QuestBook {
	public static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
	public static final int MAX_TEXT = 196608;
	public static final int MAX_VIEW = 300000;
	public static final int MAX_GOALS = 8;
	public static final int MAX_REWARDS = 6;
	public static final int MAX_LINKS = 12;
	private static final Pattern ID = Pattern.compile("[a-z0-9_./-]{1,64}");
	private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
	private final Map<String, Quest> byId = new LinkedHashMap<>();
	private final Map<Kind, List<Objective>> index = new EnumMap<>(Kind.class);
	private final Map<String, List<Objective>> signals = new LinkedHashMap<>();
	private final List<Step> sorted = new ArrayList<>();
	private final Set<String> keys = new HashSet<>();
	private final String json;

	public enum Kind {
		CHECK, HAVE, SUBMIT, CRAFT, BREAK, KILL, ADVANCEMENT, VISIT, SIGNAL;

		public boolean item() {
			return this == HAVE || this == SUBMIT || this == CRAFT;
		}

		public boolean single() {
			return this == CHECK || this == ADVANCEMENT || this == VISIT;
		}
	}

	public record Goal(Kind type, String target, int count) {
		public String key(String id) {
			return id + ":" + type + ":" + target;
		}

		public int value(String id, Map<String, Integer> progress) {
			return Math.min(count, progress.getOrDefault(key(id), 0));
		}
	}

	public record Reward(String item, int count) {}

	public enum Frame {
		AUTO, CIRCLE, HEXAGON, DIAMOND, SQUARE
	}

	public record Quest(String id, String chapter, String title, String description, String icon, int x, int y,
			List<String> requires, List<Goal> goals, List<Reward> rewards, Frame frame) {
		public Quest {
			frame = frame == null ? Frame.AUTO : frame;
			requires = List.copyOf(requires);
			goals = List.copyOf(goals);
			rewards = List.copyOf(rewards);
		}

		public Quest move(int x, int y) {
			return new Quest(id, chapter, title, description, icon, x, y, requires, goals, rewards, frame);
		}

		public Quest link(List<String> parents) {
			return new Quest(id, chapter, title, description, icon, x, y, parents, goals, rewards, frame);
		}

		public boolean pays() {
			return !rewards.isEmpty();
		}

		public double fraction(Map<String, Integer> progress) {
			double sum = 0;
			for (Goal goal : goals) {
				sum += (double) goal.value(id, progress) / goal.count();
			}
			return sum / goals.size();
		}
	}

	public record Chapter(String id, String title, String subtitle, String icon) {}

	public record Plan(int version, List<Quest> quests, List<Chapter> chapters) {
		public Plan(int version, List<Quest> quests) {
			this(version, quests, null);
		}
	}

	private final Map<String, Chapter> sections = new LinkedHashMap<>();

	public List<Chapter> chapters() {
		return List.copyOf(sections.values());
	}

	public Chapter chapter(String id) {
		return sections.get(id);
	}

	public QuestBook withQuests(List<Quest> quests) {
		return new QuestBook(new Plan(1, quests, chapters()));
	}

	public QuestBook withChapters(List<Chapter> chapters) {
		return new QuestBook(new Plan(1, quests(), chapters));
	}

	private record Position(String chapter, int x, int y) {}

	// Only the definition is compiled. Completion always belongs to the current player or team.
	private record Objective(int step, Goal goal, String key) {}

	private record Step(String id, int[] parents, Objective[] objectives) {
		boolean unlocked(boolean[] done) {
			for (int parent : parents) {
				if (!done[parent]) {
					return false;
				}
			}
			return true;
		}

		boolean complete(Map<String, Integer> progress) {
			for (Objective objective : objectives) {
				if (progress.getOrDefault(objective.key, 0) < objective.goal.count) {
					return false;
				}
			}
			return true;
		}
	}

	public QuestBook(Plan plan) {
		require(plan.version == 1 && plan.quests.size() <= 512, "size");
		Set<Position> occupied = new HashSet<>();
		if (plan.chapters != null) {
			for (Chapter entry : plan.chapters) {
				require(text(entry.id, 40) && text(entry.title, 40) && entry.subtitle.length() <= 128
					&& clean(entry.subtitle) && resource(entry.icon), "fields");
				require(sections.putIfAbsent(entry.id, entry) == null, "duplicate");
			}
		}
		for (Quest q : plan.quests) {
			// Legacy books only stored chapter names on quests. Keep those names as stable keys.
			sections.putIfAbsent(q.chapter, new Chapter(q.chapter, q.chapter, "", q.icon));
			require(ID.matcher(q.id).matches() && byId.put(q.id, q) == null, "id");
			require(text(q.title, 64) && text(q.chapter, 40) && q.description.length() <= 640
				&& clean(q.description.replace("\n", "")), "fields");
			require(resource(q.icon) && q.x >= -1000 && q.x <= 1000 && q.y >= -1000 && q.y <= 1000, "fields");
			require(occupied.add(new Position(q.chapter, q.x, q.y)), "occupied");
			require(!q.goals.isEmpty() && q.goals.size() <= MAX_GOALS && q.rewards.size() <= MAX_REWARDS
				&& q.requires.size() <= MAX_LINKS, "size");
			require(new HashSet<>(q.requires).size() == q.requires.size(), "links");
			for (Goal goal : q.goals) {
				require(goal.type != null && goal.count > 0 && goal.count <= 1000000
					&& (!goal.type.single() || goal.count == 1), "count");
				String target = goal.target;
				if (goal.type.item() && target.startsWith("#")) {
					target = target.substring(1);
				}
				require(goal.type == Kind.CHECK ? target.isEmpty() : resource(target), "target");
			}
			for (Reward reward : q.rewards) {
				require(resource(reward.item) && reward.count > 0 && reward.count <= 64, "reward");
			}
		}
		Map<String, Integer> order = new LinkedHashMap<>();
		Set<String> visiting = new HashSet<>();
		for (Quest quest : byId.values()) {
			visit(quest, visiting, order);
		}
		// An event must still invoke callbacks in book order, including forward references.
		for (Quest quest : byId.values()) {
			for (Objective objective : sorted.get(order.get(quest.id)).objectives) {
				index.computeIfAbsent(objective.goal.type, ignored -> new ArrayList<>()).add(objective);
				if (objective.goal.type == Kind.SIGNAL) {
					signals.computeIfAbsent(objective.goal.target, ignored -> new ArrayList<>()).add(objective);
				}
			}
		}
		require(sections.size() <= 512, "size");
		json = JSON.toJson(new Plan(1, plan.quests, chapters()));
		require(json.length() <= MAX_TEXT, "size");
		// Progress repeats the quest ID per goal. Reserve space for claims, names and all invitations too.
		int counters = keys.stream().mapToInt(key -> key.length() + 12).sum();
		int claims = byId.keySet().stream().mapToInt(id -> id.length() + 3).sum();
		require(counters + claims + 16384 <= MAX_VIEW, "size");
	}

	private void visit(Quest quest, Set<String> visiting, Map<String, Integer> order) {
		require(quest != null, "links");
		if (order.containsKey(quest.id)) {
			return;
		}
		require(visiting.add(quest.id), "cycle");
		int[] parents = new int[quest.requires.size()];
		for (int i = 0; i < parents.length; i++) {
			String parent = quest.requires.get(i);
			visit(byId.get(parent), visiting, order);
			parents[i] = order.get(parent);
		}
		visiting.remove(quest.id);
		int step = sorted.size();
		order.put(quest.id, step);
		Objective[] objectives = new Objective[quest.goals.size()];
		for (int i = 0; i < objectives.length; i++) {
			Goal goal = quest.goals.get(i);
			String key = goal.key(quest.id);
			require(keys.add(key), "duplicate");
			objectives[i] = new Objective(step, goal, key);
		}
		sorted.add(new Step(quest.id, parents, objectives));
	}

	public static boolean text(String value, int max) {
		return value != null && !value.isBlank() && value.length() <= max && clean(value);
	}

	private static boolean clean(String value) {
		return value.chars().noneMatch(c -> Character.isISOControl(c) || c == 167);
	}

	private static boolean resource(String value) {
		return value.length() <= 128 && RESOURCE.matcher(value).matches();
	}

	public static void require(boolean valid, String message) {
		if (!valid) {
			throw new IllegalArgumentException(message);
		}
	}

	public String json() {
		return json;
	}

	public static QuestBook parse(String json) {
		return new QuestBook(JSON.fromJson(json, Plan.class));
	}

	public Quest get(String id) {
		return byId.get(id);
	}

	public List<Quest> quests() {
		return List.copyOf(byId.values());
	}

	public QuestBook change(String id, Quest replacement) {
		var next = new LinkedHashMap<>(byId);
		if (replacement == null) {
			require(next.remove(id) != null, "missing");
		} else {
			require(id.equals(replacement.id), "id");
			next.put(id, replacement);
		}
		return withQuests(List.copyOf(next.values()));
	}

	private boolean[] completion(Map<String, Integer> progress) {
		boolean[] done = new boolean[sorted.size()];
		for (int i = 0; i < done.length; i++) {
			Step step = sorted.get(i);
			done[i] = step.unlocked(done) && step.complete(progress);
		}
		return done;
	}

	public Set<String> completed(Map<String, Integer> progress) {
		boolean[] done = completion(progress);
		Set<String> result = new HashSet<>();
		for (int i = 0; i < done.length; i++) {
			if (done[i]) {
				result.add(sorted.get(i).id);
			}
		}
		return result;
	}

	/** Include only the unfinished prerequisite branch of the requested quest. */
	public List<Quest> unfinishedBranch(String id, Set<String> done) {
		require(get(id) != null, "missing");
		var needed = new HashSet<String>();
		needed.add(id);
		var branch = new ArrayList<Quest>();
		for (var step : sorted.reversed()) {
			if (needed.contains(step.id) && !done.contains(step.id)) {
				Quest quest = get(step.id);
				branch.add(quest);
				needed.addAll(quest.requires);
			}
		}
		return branch.reversed();
	}

	/** A single event only counts towards objectives already unlocked when it occurred. */
	public boolean advance(Map<String, Integer> progress, Kind kind, ToIntFunction<Goal> amount) {
		var candidates = index.get(kind);
		if (candidates == null) {
			return false;
		}
		boolean[] done = completion(progress);
		boolean changed = false;
		for (Objective objective : candidates) {
			if (done[objective.step] || !sorted.get(objective.step).unlocked(done)) {
				continue;
			}
			Goal goal = objective.goal;
			int old = progress.getOrDefault(objective.key, 0);
			if (old < goal.count) {
				int n = Math.clamp(amount.applyAsInt(goal), 0, goal.count);
				int next = kind == Kind.HAVE ? Math.max(n, old) : Math.min(old + n, goal.count);
				if (next > old) {
					progress.put(objective.key, next);
					changed = true;
				}
			}
		}
		return changed;
	}

	public boolean usesSignal(String target) {
		return signals.containsKey(target);
	}

	/** Publish one physical survey total to each unlocked copy without adding it again on the next inspection. */
	public boolean observeSignal(Map<String, Integer> progress, String target, int total) {
		var objectives = signals.get(target);
		if (objectives == null || total <= 0) {
			return false;
		}
		boolean[] done = null;
		boolean changed = false;
		for (var objective : objectives) {
			int observed = Math.min(total, objective.goal.count);
			if (progress.getOrDefault(objective.key, 0) >= observed) {
				continue;
			}
			if (done == null) {
				done = completion(progress);
			}
			if (sorted.get(objective.step).unlocked(done)) {
				progress.put(objective.key, observed);
				changed = true;
			}
		}
		return changed;
	}

	public boolean activeKey(String key) {
		return keys.contains(key);
	}
}
