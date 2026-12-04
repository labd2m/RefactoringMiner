# How to build RefactoringMiner
Since release 3.0.0, RefactoringMiner requires **Java 17** or newer and **Gradle 7.4** or newer.

In order to build the project, run `./gradlew jar` (or `gradlew jar`, in Windows) in the project's root directory.
Alternatively, you can generate a complete distribution zip including all runtime dependencies running `./gradlew distZip`.

You can also work with the project with Eclipse IDE. First, run `./gradlew eclipse` to generate Eclipse project metadata files. Then, import it into Eclipse using the *Import Existing Project* feature.

# How to test RefactoringMiner
As of release 3.0, all RefactoringMiner tests have been migrated to JUnit 5 and do not require any more to clone repositories.
Moreover, all unit tests can be executed in parallel. The more CPU cores, the faster the test suites will execute.
You can run `gradle test` to execute all tests.
The available test suites are:
* [src/test/java/org/refactoringminer/test/TestAllRefactorings](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestAllRefactorings.java) : Tests the overall precision and recall of RefactoringMiner on the Refactoring Oracle (547 commits)
* [src/test/java/org/refactoringminer/test/TestAllRefactoringsByCommit](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestAllRefactoringsByCommit.java) : Tests the number of True Positives, False Positives and False Negatives, separately for each commit of the Refactoring Oracle (547 commits)
* [src/test/java/org/refactoringminer/test/TestStatementMappings](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestStatementMappings.java): Tests the statement mapping accuracy of RefactoringMiner (142 commits)
* [src/test/java/org/refactoringminer/test/TestJavadocDiff](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestJavadocDiff.java): Tests the comment and Javadoc mapping accuracy of RefactoringMiner
* [src/test/java/org/refactoringminer/test/TestCommandLine](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestCommandLine.java): Tests the command-line functionality of RefactoringMiner
* [src/test/java/org/refactoringminer/test/TestParameterizeTestRefactoring](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestParameterizeTestRefactoring.java): Tests the Parameterize Test Refactoring detection
* [src/test/java/org/refactoringminer/test/TestElixirRefactorings](https://github.com/labd2m/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestElixirRefactorings.java): Tests the detection of refactorings in Elixir code (Rename, Extract and Move Method, Rename Class, and others)
* [src/test/java/org/refactoringminer/test/TestElixirCatalogRefactorings](https://github.com/labd2m/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestElixirCatalogRefactorings.java): Tests the detection of the refactorings of the [catalog of Elixir refactorings](https://github.com/lucasvegi/Elixir-Refactorings), each on its example in the catalog, and their names in the catalog in the output
* [src/test/java/org/refactoringminer/test/TestElixirLangAST](https://github.com/labd2m/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestElixirLangAST.java): Tests the Lang AST built from Elixir code (run all the Elixir tests with `./gradlew test --tests '*Elixir*'`)
* [src/test/java/org/refactoringminer/test/TestElixirParsing](https://github.com/labd2m/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestElixirParsing.java): Tests the choice of the Elixir parser and the fallback from the official Elixir parser to the hand-written one (the tests that need Elixir are skipped when it is not installed); `RM_ELIXIR_PARSER=official ./gradlew test --tests '*Elixir*'` runs all the Elixir tests with the official parser
* [src/test/java/org/refactoringminer/astDiff/tests/Defects4JPerfectDiffTest](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/astDiff/tests/Defects4JPerfectDiffTest.java): Tests the AST node mapping accuracy of RefactoringMiner on the Defects4J dataset
* [src/test/java/org/refactoringminer/astDiff/tests/RefactoringOraclePerfectDiffTest](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/astDiff/tests/RefactoringOraclePerfectDiffTest.java): Tests the AST node mapping accuracy of RefactoringMiner on the Refactoring Oracle dataset
* [src/test/java/org/refactoringminer/astDiff/tests/SpecificCasesTest](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/astDiff/tests/SpecificCasesTest.java): Tests the AST node mapping accuracy of RefactoringMiner on some specific cases

# How to use RefactoringMiner as a maven dependency
[![Maven Central Version](https://img.shields.io/maven-central/v/com.github.tsantalis/refactoring-miner)](https://mvnrepository.com/artifact/com.github.tsantalis/refactoring-miner)

Since version 2.0, RefactoringMiner is available in the [Maven Central Repository](https://mvnrepository.com/artifact/com.github.tsantalis/refactoring-miner).
In order to use RefactoringMiner as a maven dependency in your project, add the following snippet to your project's build configuration file:

**pom.xml**

    <dependency>
      <groupId>com.github.tsantalis</groupId>
      <artifactId>refactoring-miner</artifactId>
      <version>3.1.5</version>
    </dependency>

**build.gradle**

    implementation 'com.github.tsantalis:refactoring-miner:3.1.5'

# How to use RefactoringMiner as a docker image
<a href="https://hub.docker.com/r/tsantalis/refactoringminer"><img src="https://img.shields.io/badge/dockerhub-images-important.svg?logo=Docker"></a>

Since version 3.0, RefactoringMiner is available in [DockerHub](https://hub.docker.com/r/tsantalis/refactoringminer).
A new image is created automatically after each commit passing all tests.
You can find detailed instructions on how to install and use the image at [Docker README](https://github.com/tsantalis/RefactoringMiner/blob/master/docker/README.md).

# How to use RefactoringMiner as a GitHub action
You can run RefactoringMiner as a [GitHub action](https://github.com/marketplace/actions/refactoringminer-action) in your repository.
The action automatically executes RefactoringMiner upon the creation or update of a Pull Request and generates a Refactoring report as a comment in the PR.
The refactoring descriptions include links to the exact location of the refactored program elements in the corresponding GitHub commit diff page.
The action also generates fine-grained AST diff for the Pull Request, which is saved as a `pages-store` artifact, so that it can be accessed on demand.

# How to use RefactoringMiner as a Chrome extension
[![Chrome Web Store Version](https://img.shields.io/chrome-web-store/v/lnloiaibmonmmpnfibfjjlfcddoppmgd)](https://chrome.google.com/webstore/detail/refactoring-aware-commit/lnloiaibmonmmpnfibfjjlfcddoppmgd)

If you want to get refactoring information when inspecting a commit on GitHub,
you can install our [Refactoring Aware Commit Review](https://chrome.google.com/webstore/detail/refactoring-aware-commit/lnloiaibmonmmpnfibfjjlfcddoppmgd) Chrome extension.

The Chrome extension can detect refactorings for **public** projects and commits matching the following URL patterns:
* `https://github.com/user/project/commit/id`
* `https://github.com/user/project/pull/id/commits/id`
* `https://github.com/user/project/pull/id/files`
* `https://github.com/user/project/pull/id/changes`

[![Refactoring Aware Commit Review Chrome Extension](https://img.youtube.com/vi/eLCOk-38T2g/hqdefault.jpg)](http://www.youtube.com/watch?v=eLCOk-38T2g)

# How to run RefactoringMiner from the command line
## Refactoring detection command line options
When you build a distributable application with `./gradlew distZip`, you can run Refactoring Miner as a command line application. Extract the file under `build/distribution/RefactoringMiner-version.zip` in the desired location, and cd into the `bin` folder (or include it in your path). Then, run `RefactoringMiner -h` to show its usage:

    > ./RefactoringMiner -h

	-h											Show options
	-a <git-repo-folder> <branch> -json <path-to-json-file>					Detect all refactorings at <branch> for <git-repo-folder>. If <branch> is not specified, commits from all branches are analyzed.
	-bc <git-repo-folder> <start-commit-sha1> <end-commit-sha1> -json <path-to-json-file>	Detect refactorings between <start-commit-sha1> and <end-commit-sha1> for project <git-repo-folder>
	-bt <git-repo-folder> <start-tag> <end-tag> -json <path-to-json-file>			Detect refactorings between <start-tag> and <end-tag> for project <git-repo-folder>
	-c <git-repo-folder> <commit-sha1> -json <path-to-json-file>				Detect refactorings at specified commit <commit-sha1> for project <git-repo-folder>
	-gc <git-URL> <commit-sha1> <timeout> -json <path-to-json-file>				Detect refactorings at specified commit <commit-sha1> for project <git-URL> within the given <timeout> in seconds. All required information is obtained directly from GitHub using the OAuth token in github-oauth.properties
	-gp <git-URL> <pull-request> <timeout> -json <path-to-json-file>			Detect refactorings at specified pull request <pull-request> for project <git-URL> within the given <timeout> in seconds for each commit in the pull request. All required information is obtained directly from GitHub using the OAuth token in github-oauth.properties
	
With a locally cloned repository, run:

    > git clone https://github.com/danilofes/refactoring-toy-example.git refactoring-toy-example
    > ./RefactoringMiner -c refactoring-toy-example 36287f7c3b09eff78395267a3ac0d7da067863fd

If you don't want to clone locally the repository, run:

    > ./RefactoringMiner -gc https://github.com/danilofes/refactoring-toy-example.git 36287f7c3b09eff78395267a3ac0d7da067863fd 10

**For all options you can add the `-json <path-to-json-file>` command arguments to save the JSON output in a file. The results are appended to the file after each processed commit.**

A refactoring of Elixir code (`.ex` and `.exs` files) also has its name in the [catalog of Elixir refactorings](https://github.com/lucasvegi/Elixir-Refactorings) in the JSON output, in a `catalogName` field, i.e., `"catalogName": "Extract constant"` for an Extract Attribute.

For the `-gc` and `-gp` options you must provide a valid OAuth token in the `github-oauth.properties` file stored in the `bin` folder.
You can generate an OAuth token in GitHub `Settings` -> `Developer settings` -> `Personal access tokens`.

In both cases, you will get the output in JSON format:

```json
{
  "commits": [{
    "repository": "https://github.com/danilofes/refactoring-toy-example.git",
    "sha1": "36287f7c3b09eff78395267a3ac0d7da067863fd",
    "url": "https://github.com/danilofes/refactoring-toy-example/commit/36287f7c3b09eff78395267a3ac0d7da067863fd",
    "refactorings": [{
        "type": "Pull Up Attribute",
        "description": "Pull Up Attribute private age : int from class org.animals.Labrador to class org.animals.Dog",
        "leftSideLocations": [{
          "filePath": "src/org/animals/Labrador.java",
          "startLine": 5,
          "endLine": 5,
          "startColumn": 14,
          "endColumn": 21,
          "codeElementType": "FIELD_DECLARATION",
          "description": "original attribute declaration",
          "codeElement": "age : int"
        }],
        "rightSideLocations": [{
          "filePath": "src/org/animals/Dog.java",
          "startLine": 5,
          "endLine": 5,
          "startColumn": 14,
          "endColumn": 21,
          "codeElementType": "FIELD_DECLARATION",
          "description": "pulled up attribute declaration",
          "codeElement": "age : int"
        }]
      },
      {
        "type": "Pull Up Attribute",
        "description": "Pull Up Attribute private age : int from class org.animals.Poodle to class org.animals.Dog",
        "leftSideLocations": [{
          "filePath": "src/org/animals/Poodle.java",
          "startLine": 5,
          "endLine": 5,
          "startColumn": 14,
          "endColumn": 21,
          "codeElementType": "FIELD_DECLARATION",
          "description": "original attribute declaration",
          "codeElement": "age : int"
        }],
        "rightSideLocations": [{
          "filePath": "src/org/animals/Dog.java",
          "startLine": 5,
          "endLine": 5,
          "startColumn": 14,
          "endColumn": 21,
          "codeElementType": "FIELD_DECLARATION",
          "description": "pulled up attribute declaration",
          "codeElement": "age : int"
        }]
      },
      {
        "type": "Pull Up Method",
        "description": "Pull Up Method public getAge() : int from class org.animals.Labrador to public getAge() : int from class org.animals.Dog",
        "leftSideLocations": [{
          "filePath": "src/org/animals/Labrador.java",
          "startLine": 7,
          "endLine": 9,
          "startColumn": 2,
          "endColumn": 3,
          "codeElementType": "METHOD_DECLARATION",
          "description": "original method declaration",
          "codeElement": "public getAge() : int"
        }],
        "rightSideLocations": [{
          "filePath": "src/org/animals/Dog.java",
          "startLine": 7,
          "endLine": 9,
          "startColumn": 2,
          "endColumn": 3,
          "codeElementType": "METHOD_DECLARATION",
          "description": "pulled up method declaration",
          "codeElement": "public getAge() : int"
        }]
      },
      {
        "type": "Pull Up Method",
        "description": "Pull Up Method public getAge() : int from class org.animals.Poodle to public getAge() : int from class org.animals.Dog",
        "leftSideLocations": [{
          "filePath": "src/org/animals/Poodle.java",
          "startLine": 7,
          "endLine": 9,
          "startColumn": 2,
          "endColumn": 3,
          "codeElementType": "METHOD_DECLARATION",
          "description": "original method declaration",
          "codeElement": "public getAge() : int"
        }],
        "rightSideLocations": [{
          "filePath": "src/org/animals/Dog.java",
          "startLine": 7,
          "endLine": 9,
          "startColumn": 2,
          "endColumn": 3,
          "codeElementType": "METHOD_DECLARATION",
          "description": "pulled up method declaration",
          "codeElement": "public getAge() : int"
        }]
      }
    ]
  }]
}
```

## AST diff command line options
When you build a distributable application with `./gradlew distZip`, you can run Refactoring Miner as a command line application. Extract the file under `build/distribution/RefactoringMiner-version.zip` in the desired location, and cd into the `bin` folder (or include it in your path). Then, run `RefactoringMiner diff -h` to show its usage:

    > ./RefactoringMiner diff -h

    --url <commit-url> 				Run the diff with a GitHub commit url
    --url <pr-url> 					Run the diff with a GitHub PullRequest url
    --src <folder1> --dst <folder2> 		Run the diff with two local directories
    --repo <repo-folder-path> --commit <commitID>	Run the diff with a locally cloned GitHub repository

Each command creates a jetty server instance to visualize the AST diff in your web browser http://127.0.0.1:6789 

To export the mappings/actions, add `--export` to the end of the command. The files are saved by default in the RefactoringMiner `bin` directory.

To exclude diffs including only comment formatting changes, add `--ignore-formatting` to the end of the command.

For example, to visualize the diff of a GitHub Pull Request, run

    > ./RefactoringMiner diff --url https://github.com/JabRef/jabref/pull/11180

To visualize the diff of a GitHub commit, run

    > ./RefactoringMiner diff --url https://github.com/JetBrains/intellij-community/commit/7ed3f273ab0caf0337c22f0b721d51829bb0c877

For the `--url` option you must provide a valid OAuth token in the `github-oauth.properties` file stored in the `bin` folder.
You can generate an OAuth token in GitHub `Settings` -> `Developer settings` -> `Personal access tokens`.

# How to read Elixir files with the official Elixir parser
By default, RefactoringMiner reads Elixir files (`.ex` and `.exs`) with its own hand-written parser, which needs nothing but Java.
It can read them with the official Elixir parser instead, through [Sourceror](https://github.com/doorgan/sourceror), which keeps the positions of the code:

    > JAVA_OPTS="-Drm.elixir.parser=official" ./RefactoringMiner -c /path/to/phoenix 4a6a1d2

or, with the same effect, `export RM_ELIXIR_PARSER=official` before running RefactoringMiner (also in the API, the tests and the MCP server).

Requirements:
* Elixir 1.18 or later, as `elixir` on the `PATH`, or given with `-Drm.elixir.executable=/path/to/bin/elixir`. Older versions lack the metadata of the parentheses that the trees need. It was tested with Elixir 1.18.4 on Erlang/OTP 25.
* Nothing to download: Sourceror 1.13.0 is shipped inside RefactoringMiner (under the Apache License 2.0, see `src/main/resources/elixir/sourceror/NOTICE.md`), and compiled when the Elixir process starts, in about a second.

RefactoringMiner starts one Elixir process for the whole run, sends it each file, and turns the official tree into the tree of the hand-written parser, so the rest of RefactoringMiner is unchanged.
The analysis never stops for the parser. A file falls back to the hand-written parser, with a warning, when:
* Elixir is not installed, cannot be run, or is older than 1.18: one warning for the run, i.e., `Warning: the official Elixir parser is unavailable (Elixir 1.18 or later is required, found 1.15.8); the built-in parser reads the Elixir files`;
* the official parser rejects the file, as in a broken intermediate commit: `Warning: the official Elixir parser could not read lib/foo.ex (line 6: syntax error before: 'end'); the built-in parser reads it`;
* its tree has a construct that the conversion does not support, or the parser takes more than 60 seconds.

At the end of the run, RefactoringMiner prints how many files each parser read, and why each fallback happened, i.e., for the last 1000 commits of Phoenix LiveView, `Elixir files read by the official parser: 2418; by the built-in parser: 2 (0 by choice, 2 as a fallback: 2 rejected by the official parser, 0 not converted, 0 timed out, 0 with Elixir unavailable)`. A file is counted each time a model is built with it, i.e., once in each version of a commit. With `-Drm.elixir.parser.stats=counts.json`, the counts are also written as JSON, with the list of the files that fell back and why:

```json
{"official":2418,"builtin":0,"fallback":{"syntax":2,"unsupported":0,"timeout":0,"unavailable":0},"fallbacks":["SYNTAX lib/phoenix_live_view/colocated_js.ex: line 131: unexpected token: \"`\" (column 3, code point U+0060)", "..."]}
```

The official parser is slower: the benchmark of the 10 most popular Elixir repositories takes 64 minutes instead of 25, since each file, and each part of a file that the detectors of the catalog parse again, goes to the Elixir process and back. A file that is not Elixir code, such as the `.ex` templates of the generators of Phoenix, which hold EEx tags, falls back to the hand-written parser too.

The docker image does not include Elixir, so the official parser is unavailable in it, and the hand-written parser reads the files.
