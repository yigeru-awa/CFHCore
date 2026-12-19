package com.onehumanawa.cfhcore.content.quest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.onehumanawa.cfhcore.content.quest.QuestBook.Quest;

/** World-owned state. Identities are authenticated UUIDs, never display names or client-supplied sender IDs. */
public final class QuestLedger {
	public static final int LIMIT = 16;
	public static final long INVITE_MS = 30 * 60 * 1000L;
	private final Map<String, Profile> profiles = new HashMap<>();
	private final Map<String, Team> teams = new LinkedHashMap<>();

	private static final class Profile {
		String name = "";
		String team = "";
		String pin = "";
		final Map<String, Integer> solo = new HashMap<>();
		final Set<String> claimed = new HashSet<>();
		final Map<String, Long> invitations = new LinkedHashMap<>();
	}

	private static final class Team {
		String name;
		String owner;
		final Set<String> members = new LinkedHashSet<>();
		final Map<String, Integer> progress = new HashMap<>();
	}

	public record Member(String id, String name) {}
	public record Invitation(String id, String name, String owner, long expires) {}
	public record View(String self, String scope, String name, String owner, List<Member> members,
			List<Invitation> invitations, Map<String, Integer> progress, Set<String> claimed, String pin, boolean editor) {
		public boolean grouped() {
			return !scope.isEmpty();
		}

		public boolean leader() {
			return self.equals(owner);
		}
	}

	private Profile profile(String player) {
		return profiles.computeIfAbsent(player, ignored -> new Profile());
	}

	public boolean identify(String player, String name) {
		Profile profile = profile(player);
		if (profile.name.equals(name)) {
			return false;
		}
		profile.name = name;
		return true;
	}

	public String scope(String player) {
		return profile(player).team;
	}

	public List<String> members(String player) {
		Team team = teams.get(scope(player));
		return team == null ? List.of(player) : List.copyOf(team.members);
	}

	public Map<String, Integer> progress(String player) {
		Team team = teams.get(scope(player));
		return team == null ? profile(player).solo : team.progress;
	}

	public View view(String player, boolean editor, QuestBook book, long now) {
		Profile profile = profile(player);
		Team team = teams.get(profile.team);
		var invites = new ArrayList<Invitation>();
		profile.invitations.forEach((id, expires) -> {
			Team from = teams.get(id);
			if (from != null && expires > now) {
				invites.add(new Invitation(id, from.name, profile(from.owner).name, expires));
			}
		});
		var people = members(player).stream().map(id -> new Member(id, profile(id).name)).toList();
		var counts = new HashMap<>(progress(player));
		counts.keySet().removeIf(key -> !book.activeKey(key));
		var claimed = new HashSet<>(profile.claimed);
		claimed.removeIf(id -> book.get(id) == null);
		return new View(player, profile.team, team == null ? "" : team.name, team == null ? "" : team.owner,
			people, invites, counts, claimed, profile.pin, editor);
	}

	public void create(String actor, String name) {
		Profile user = profile(actor);
		QuestBook.require(user.team.isEmpty(), "grouped");
		checkName(name);
		Team team = new Team();
		team.name = name;
		team.owner = actor;
		team.members.add(actor);
		team.progress.putAll(user.solo);
		user.team = UUID.randomUUID().toString();
		user.invitations.clear();
		teams.put(user.team, team);
	}

	private void checkName(String name) {
		QuestBook.require(QuestBook.text(name, 28) && name.equals(name.strip()), "name");
		QuestBook.require(teams.values().stream().noneMatch(t -> t.name.equalsIgnoreCase(name)), "taken");
	}

	private Team owned(String actor) {
		Team team = teams.get(scope(actor));
		QuestBook.require(team != null && team.owner.equals(actor), "leader");
		return team;
	}

	public void rename(String actor, String name) {
		Team team = owned(actor);
		checkName(name);
		team.name = name;
	}

	public void invite(String actor, String target, long now) {
		Team team = owned(actor);
		QuestBook.require(team.members.size() < LIMIT, "full");
		Profile user = profile(target);
		QuestBook.require(user.team.isEmpty(), "grouped");
		user.invitations.entrySet().removeIf(e -> e.getValue() <= now || !teams.containsKey(e.getKey()));
		QuestBook.require(!user.invitations.containsKey(scope(actor)), "invited");
		QuestBook.require(user.invitations.size() < LIMIT, "full");
		user.invitations.put(scope(actor), now + INVITE_MS);
	}

	public void reply(String actor, String id, boolean accept, long now) {
		Profile user = profile(actor);
		Team team = teams.get(id);
		QuestBook.require(user.team.isEmpty() && user.invitations.getOrDefault(id, 0L) > now && team != null, "expired");
		if (!accept) {
			user.invitations.remove(id);
			return;
		}
		QuestBook.require(team.members.size() < LIMIT, "full");
		// A returning player must not add an already shared counter to itself.
		user.solo.forEach((key, value) -> team.progress.merge(key, value, Math::max));
		team.members.add(actor);
		user.team = id;
		user.invitations.clear();
	}

	public void transfer(String actor, String target) {
		Team team = owned(actor);
		QuestBook.require(!actor.equals(target) && team.members.contains(target), "member");
		team.owner = target;
	}

	public void leave(String actor, String target) {
		Team team = actor.equals(target) ? teams.get(scope(actor)) : owned(actor);
		QuestBook.require(team != null && team.members.contains(target), "member");
		QuestBook.require(!team.owner.equals(target), "transfer");
		remove(team, target);
	}

	public void disband(String actor) {
		Team team = owned(actor);
		teams.remove(scope(actor));
		for (String id : List.copyOf(team.members)) {
			remove(team, id);
		}
	}

	private void remove(Team team, String player) {
		Profile user = profile(player);
		team.members.remove(player);
		user.solo.putAll(team.progress);
		user.team = "";
	}

	public void pin(String player, String quest) {
		profile(player).pin = quest;
	}

	public Quest unlocked(QuestBook book, String player, String id) {
		Quest quest = book.get(id);
		QuestBook.require(quest != null, "missing");
		QuestBook.require(book.completed(progress(player)).containsAll(quest.requires()), "locked");
		return quest;
	}

	/** Editor action. Preserve excess progress and all personal reward claims. */
	public void finish(QuestBook book, String player, String id, boolean includeParents) {
		var counts = progress(player);
		var branch = book.unfinishedBranch(id, book.completed(counts));
		QuestBook.require(!branch.isEmpty(), "complete");
		QuestBook.require(includeParents || branch.size() == 1, "locked");
		for (var quest : branch) {
			for (var goal : quest.goals()) {
				counts.merge(goal.key(quest.id()), goal.count(), Math::max);
			}
		}
	}

	public Quest claim(QuestBook book, String player, String id) {
		Quest quest = unlocked(book, player, id);
		QuestBook.require(quest.pays() && book.completed(progress(player)).contains(id), "locked");
		QuestBook.require(profile(player).claimed.add(id), "claimed");
		return quest;
	}

	public List<Quest> claimAll(QuestBook book, String player) {
		var done = book.completed(progress(player));
		var claimed = profile(player).claimed;
		List<Quest> result = new ArrayList<>();
		for (Quest quest : book.quests()) {
			if (quest.pays() && done.contains(quest.id()) && claimed.add(quest.id())) {
				result.add(quest);
			}
		}
		return result;
	}
}
