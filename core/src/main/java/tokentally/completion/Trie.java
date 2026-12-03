package tokentally.completion;

import java.util.ArrayList;
import java.util.TreeMap;

/**
 * Trie of words with a count per word, for word completion. Every node is one letter; a word is
 * the path from the root to a node whose count is above 0.
 *
 * <p>It holds the same vocabulary as the spell checker (page words and model ids, built in
 * {@code SnapshotBuilder}), and the count is how often the word occurs.
 *
 * @author Aakriti Mainali
 */
public class Trie {

    /** A word and how often it occurs. */
    public record WordCount(String word, int count) {
    }

    static class Node {
        TreeMap<Character, Node> children = new TreeMap<>();
        int count; // 0 = no word ends here
    }

    private final Node root = new Node();
    private int size;

    /**
     * Adds a word, or adds to its count when it is already there. Walks one node per letter and
     * makes the missing ones. O(L) for a word of L letters.
     */
    public void insert(String word, int times) {
        if (word == null || word.isEmpty() || times <= 0) {
            return; // ignore
        }
        Node cur = root;
        for (char c : word.toLowerCase().toCharArray()) {
            cur = cur.children.computeIfAbsent(c, k -> new Node());
        }
        if (cur.count == 0) {
            size++;
        }
        cur.count += times;
    }

    /** How often a word occurs, 0 when it is not in the trie. O(L). */
    public int count(String word) {
        if (word == null || word.isEmpty()) {
            return 0;
        }
        Node n = find(word.toLowerCase());
        return n == null ? 0 : n.count;
    }

    /** Number of different words in the trie. */
    public int size() {
        return size;
    }

    // walks the letters of the prefix, null when a letter is missing
    private Node find(String prefix) {
        Node cur = root;
        for (char c : prefix.toCharArray()) {
            cur = cur.children.get(c);
            if (cur == null) {
                return null;
            }
        }
        return cur;
    }

    /**
     * Every word that starts with the prefix, with its count. Walks down the letters of the prefix
     * (O(P)), then visits every node below it depth first (O(size of that part of the trie)).
     * No other word is looked at.
     */
    public ArrayList<WordCount> wordsWithPrefix(String prefix) {
        ArrayList<WordCount> out = new ArrayList<>();
        if (prefix == null || prefix.isEmpty()) {
            return out;
        }
        String p = prefix.toLowerCase();
        Node start = find(p);
        if (start != null) {
            collect(start, new StringBuilder(p), out);
        }
        return out;
    }

    // depth first: the path so far is the word, add it when a word ends at this node
    private void collect(Node node, StringBuilder path, ArrayList<WordCount> out) {
        if (node.count > 0) {
            out.add(new WordCount(path.toString(), node.count));
        }
        for (var e : node.children.entrySet()) {
            path.append(e.getKey());
            collect(e.getValue(), path, out);
            path.setLength(path.length() - 1);
        }
    }
}
