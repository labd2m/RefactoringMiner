import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.*;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.util.io.DisabledOutputStream;
import org.refactoringminer.api.*;
import org.refactoringminer.rm1.GitHistoryRefactoringMinerImpl;

/**
 * Runs RefactoringMiner on the Elixir files (.ex and .exs) changed by each of a list of commits, with a timeout for each commit,
 * and writes the refactorings as the JSON of the command line, i.e., {"commits": [{"sha1": .., "refactorings": [..]}]}.
 * Usage: ElixirRunner <repository> <file with one commit id per line> <output json> <timeout in seconds>
 */
public class ElixirRunner {
	public static void main(String[] args) throws Exception {
		Repository repository = new FileRepositoryBuilder().setGitDir(new File(args[0], ".git")).build();
		List<String> commits = Files.readAllLines(Path.of(args[1]));
		int timeout = Integer.parseInt(args[3]);
		GitHistoryRefactoringMinerImpl miner = new GitHistoryRefactoringMinerImpl();
		int done = 0, errors = 0, timeouts = 0, skipped = 0;
		try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(Path.of(args[2]), StandardCharsets.UTF_8)); RevWalk walk = new RevWalk(repository)) {
			out.println("{\"commits\": [");
			boolean first = true;
			for (String id : commits) {
				if (id.isBlank()) continue;
				RevCommit commit = walk.parseCommit(repository.resolve(id));
				if (commit.getParentCount() != 1) { skipped++; continue; }
				RevCommit parent = walk.parseCommit(commit.getParent(0));
				Map<String, String> before = new LinkedHashMap<>(), after = new LinkedHashMap<>();
				try (DiffFormatter diff = new DiffFormatter(DisabledOutputStream.INSTANCE)) {
					diff.setRepository(repository);
					diff.setDetectRenames(true);
					for (DiffEntry entry : diff.scan(parent.getTree(), commit.getTree())) {
						if (entry.getOldPath().matches(".*\\.exs?$") && entry.getChangeType() != DiffEntry.ChangeType.ADD) before.put(entry.getOldPath(), read(repository, parent, entry.getOldPath()));
						if (entry.getNewPath().matches(".*\\.exs?$") && entry.getChangeType() != DiffEntry.ChangeType.DELETE) after.put(entry.getNewPath(), read(repository, commit, entry.getNewPath()));
					}
				}
				List<Refactoring> found = new ArrayList<>();
				if (!before.isEmpty() || !after.isEmpty()) {
					ExecutorService executor = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r); t.setDaemon(true); return t; });
					Future<?> future = executor.submit(() -> miner.detectAtFileContents(before, after, new RefactoringHandler() {
						@Override
						public void handle(String commitId, List<Refactoring> refactorings) { found.addAll(refactorings); }
						@Override
						public void handleException(String commitId, Exception e) { throw new RuntimeException(e); }
					}));
					try {
						future.get(timeout, TimeUnit.SECONDS);
					} catch (TimeoutException e) {
						future.cancel(true); timeouts++; found.clear();
						System.err.println("TIMEOUT " + id);
					} catch (Exception e) {
						errors++; found.clear();
						System.err.println("ERROR " + id + " " + e);
						if (System.getenv("RMTRACE") != null) { Throwable t = e; while (t.getCause() != null) t = t.getCause(); t.printStackTrace(); } // RMTRACE=1 prints the stack trace of each error
					}
					executor.shutdownNow();
				}
				out.print(first ? "" : ",\n");
				first = false;
				out.print("{\"sha1\": \"" + commit.getName() + "\", \"refactorings\": [");
				for (int i = 0; i < found.size(); i++) out.print((i > 0 ? ",\n" : "\n") + found.get(i).toJSON());
				out.print("]}");
				out.flush();
				if (++done % 50 == 0) System.err.println("DONE " + done);
			}
			out.println("\n]}");
		}
		System.err.println("FINISHED commits=" + done + " merges=" + skipped + " errors=" + errors + " timeouts=" + timeouts);
		System.exit(0);
	}

	private static String read(Repository repository, RevCommit commit, String path) throws IOException {
		try (TreeWalk tree = TreeWalk.forPath(repository, path, commit.getTree())) {
			return tree == null ? "" : new String(repository.open(tree.getObjectId(0)).getBytes(), StandardCharsets.UTF_8);
		}
	}
}
