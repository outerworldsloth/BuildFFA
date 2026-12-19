package james.cyflixel.buildffa.rotation;

import james.cyflixel.buildffa.arena.Arena;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** One round of voting between a handful of candidate arenas. One vote per player, changeable until it ends. */
public final class MapVote {

    private final List<Arena> candidates;
    private final Map<UUID, String> votes = new HashMap<>();

    public MapVote(List<Arena> candidates) {
        this.candidates = Collections.unmodifiableList(new ArrayList<>(candidates));
    }

    public List<Arena> candidates() {
        return candidates;
    }

    public boolean isCandidate(String arenaId) {
        for (Arena arena : candidates) {
            if (arena.id().equals(arenaId)) {
                return true;
            }
        }
        return false;
    }

    /** @return {@code false} if the arena is not one of the candidates. */
    public boolean cast(UUID voter, String arenaId) {
        if (!isCandidate(arenaId)) {
            return false;
        }
        votes.put(voter, arenaId);
        return true;
    }

    public void withdraw(UUID voter) {
        votes.remove(voter);
    }

    public String votedFor(UUID voter) {
        return votes.get(voter);
    }

    public int count(String arenaId) {
        int total = 0;
        for (String choice : votes.values()) {
            if (choice.equals(arenaId)) {
                total++;
            }
        }
        return total;
    }

    /** The arena with the most votes; ties and an empty ballot are settled at random. */
    public Arena winner() {
        int best = -1;
        List<Arena> leaders = new ArrayList<>();
        for (Arena arena : candidates) {
            int count = count(arena.id());
            if (count > best) {
                best = count;
                leaders.clear();
                leaders.add(arena);
            } else if (count == best) {
                leaders.add(arena);
            }
        }
        return leaders.get(ThreadLocalRandom.current().nextInt(leaders.size()));
    }
}
