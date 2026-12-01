# PerfoRT: Performance Regression Tool

PerfoRT is a tool that automates the measurement of performance regression in Java projects and helps developers mine performance regressions from software repositories. For each version (commit) of a target project, PerfoRT runs the project's JUnit test cases under instrumentation and stores in a database runtime performance information such as the number of calls and duration of methods, classes, packages and versions. It also collects test code coverage, process and system resource usage (CPU, memory, I/O, swap) and Java Virtual Machine (JVM) events.

## How it works

1. Clones the target repository (`repository` in `.env`) into `<base_dir>/repos/<repo_name>`.
2. Reads the list of commits to measure from `.versions/<package>`.
3. For each commit:
   - checks out the commit and stores its metadata (author, committer, files) in the database;
   - detects the build tool (Maven or Gradle) and, for Maven, the Java version declared in `pom.xml`;
   - builds the project and runs its tests (`mvn clean install`, `mvn clean test`), collecting coverage with JaCoCo;
   - runs each test case individually `runs` times with the PerfoRT tracer (AspectJ weaver + `PerfoRTTracer-1-java*.jar`) and Java Flight Recorder enabled, sampling process resources every `monitoring_time` seconds.
4. Stores everything in PostgreSQL (tables are created automatically on startup).

## Requirements

PerfoRT runs on **Linux** (it relies on `bash` and on Linux paths). Install:

- [Go](https://go.dev/doc/install) 1.19 or newer
- [PostgreSQL](https://www.postgresql.org/download/)
- [Maven](https://maven.apache.org/install.html) (and [Gradle](https://gradle.org/install/) for Gradle projects)
- Every Java version used by the target project, installed at **`/usr/lib/jvm/java-<N>-openjdk-amd64`** (e.g. `java-8-openjdk-amd64`, `java-11-openjdk-amd64`). PerfoRT reads the version from `pom.xml` and uses Java 11 when none is declared.
- The `jfr` command (shipped with the JDK) available in `PATH`.

The other runtime dependencies (tracer, AspectJ, JUnit console launcher, PostgreSQL JDBC driver, HikariCP, SLF4J and JaCoCo 0.8.6) are already included in this repository.

> **Note:** for Java 11+ targets the tracer classpath expects `HikariCP-6.3.0.jar` in the PerfoRT root directory, which is not included in the repository. Only `HikariCP-4.0.3.jar` (used for Java 8 targets) is present.

## Setup

### 1. Database

Create an empty PostgreSQL database with the name you will use in `db_name`:

```sql
CREATE DATABASE perfort;
```

### 2. JaCoCo agent

Export `MAVEN_OPTS` so that Maven runs with the JaCoCo agent:

```bash
export MAVEN_OPTS="-javaagent:/<path>/<to>/PerfoRT/jacoco-0.8.6/jacocoagent.jar"
```

Add it to `~/.profile` (together with `JAVA_HOME` and the Go/Maven entries in `PATH`) to make it permanent.

### 3. `.env` file

Create a `.env` file in the PerfoRT root directory. See [`bcel.env`](bcel.env) for an example.

| Variable | Description | Default |
|---|---|---|
| `db_user`, `db_pass`, `db_name`, `db_host`, `db_port` | PostgreSQL connection settings | — |
| `repository` | URL of the target repository, in the form `https://github.com/<owner>/<repo>` | — |
| `package` | Root package of the target project, with a trailing dot (e.g. `org.apache.bcel.`) | — |
| `runs` | Number of times each test case is executed | `1` |
| `testcase_timeout` | Timeout per test case execution, in seconds | `3600` |
| `monitoring_time` | Interval between resource samples, in seconds (e.g. `0.1`) | `1` |
| `min_test_time` | Test cases faster than this (in seconds, as reported by Surefire) are skipped | `0` |

Example:

```env
db_user="postgres"
db_pass="password"
db_name="perfort"
db_host="localhost"
db_port="5432"
repository="https://github.com/apache/commons-bcel"
package="org.apache.bcel."
runs=1
min_test_time=0.0
monitoring_time=0.1
testcase_timeout=1800
```

### 4. `.versions` — commits to measure

The `.versions` folder contains one file per target project, listing the commit hashes to be measured, one per line. The file name is the `package` value **without the trailing dot**.

For Apache Commons BCEL (`package="org.apache.bcel."`) the file is `.versions/org.apache.bcel`.

### 5. `.tcignore` — test cases to skip (optional)

Some test cases never finish. List them in `.tcignore/<package without the trailing dot>`, one per line, in the format `<fully.qualified.ClassName>#<method>`:

```
org.apache.bcel.PerformanceTest#testPerformance
```

Test cases that are not ignored are stopped after `testcase_timeout` seconds, but ignoring them is better because it saves time and resources.

## Running

From the PerfoRT root directory:

```bash
go run . <base_dir>
```

`<base_dir>` is where the target repository is cloned (in `<base_dir>/repos/`). PerfoRT must be run from its root directory because `.env`, `.versions`, `.tcignore`, the `jfr` settings and the bundled JARs are read from there.

Execution logs are written to `PerfoRT.log`. Intermediate files are written to `coverage/` and `jfr/`. Run `./clean.sh` to remove them.

## Demo

https://youtu.be/73IS_yqKkbU

## Files

- https://github.com/paulorfarah/PerfoRT-Tracer
- https://drive.google.com/file/d/1sucy7lFECozBqTTnUTC4VxjwUsR9bws0/view?usp=share_link

## How to contribute?

Just submit a PR.

## How to cite?

Please use the following entry to cite PerfoRT:

```bibtex
@InProceedings{farahvergilio2023perfort,
   title     = {PerfoRT: A Tool for Software Performance Regression},
   author    = {Paulo Roberto Farah and Silvia Regina Vergilio},
   booktitle = {ACM/SPEC International Conference on Performance Engineering},
   year      = 2023,
   doi       = {10.1145/3578245.3584928},
   note      = {Available on https://github.com/paulorfarah/perfort}
}
```
