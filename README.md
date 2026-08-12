# Java Big Data Streaming Framework

Minimal integrated Java streaming framework with:

- Event producer / ingestion / validation
- Partitioning, filtering, transformation, aggregation, windowing
- State + checkpointing
- Retry + dead-letter handling
- Frontend HTML dashboard + backend HTTP API
- Shared quality tooling under `quality/`
- Exactly 20 FE/BE Java version branches (`Java_FE*_BE*`, FE != BE)

## Requirements

- JDK 8, 11, 17, 21, 25 (Temurin recommended)
- Apache Maven 3.9+
- Python 3 for `build.py`
- Optional: Git Bash for `quality/scripts/*.sh`

## Quick start (current branch)

```bash
python build.py
```

Or:

```bash
bash build.sh
```

## Manual run

```bash
# Build with backend JDK on PATH/JAVA_HOME
mvn -q clean test

# Start backend (port 8080)
java -cp "backend_java/target/backend_java-1.0.0.jar;shared/target/shared-1.0.0.jar;%USERPROFILE%/.m2/repository/org/json/json/20240303/json-20240303.jar" backend.BackendApplication

# Start frontend dashboard (port 8081)
java -cp "frontend_java/target/frontend_java-1.0.0.jar;shared/target/shared-1.0.0.jar;%USERPROFILE%/.m2/repository/org/json/json/20240303/json-20240303.jar" frontend.FrontendApplication
```

`build.py` prints the verified local URLs after startup.

## Branch model

Branch name encodes versions:

`Java_FE8_BE11` => Frontend Java 8, Backend Java 11

See [docs/version-matrix.md](docs/version-matrix.md).
