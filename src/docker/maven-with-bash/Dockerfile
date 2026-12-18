# Image of the EvoAl Maven jobs: Maven 3.9 with JDK 25, bash, zsh, zip and unzip
#   (pack the release packages with their file modes and check them with zipinfo),
#   OpenBLAS (for smile), libatomic1 (for the Node.js of the Linux package, with
#   which evoal:release checks an example) and the third-party dependencies of the
#   EvoAl build in /opt/m2-tail.
#   The pipeline uses /opt/m2-tail as read-only tail repository
#   (-Dmaven.repo.local.tail), so the jobs do not download these dependencies.
#   Missing ones still come from the remote repositories.
#
# Build context: the root of the repository. The job image:maven-with-bash
#   builds the image on develop when this folder, .dockerignore or a pom of
#   src/evoal changes, and on merge requests and branches with such a change as
#   the tag <version>-<branch> for testing. There it is started by hand when
#   src/languages changes too, as the image compiles against the DSLs of develop.

# Ubuntu (glibc) like the runtime image src/docker/evoal: native libraries such as the
#   ONNX Runtime are built for glibc and do not load on Alpine (musl). OpenBLAS is the
#   serial variant: the multithreaded default (libopenblas0-pthread) crashes when smile
#   calls it from the JVM (segmentation fault in the example surrogate.adaption-training).
FROM docker.io/library/maven:3.9.12-eclipse-temurin-25-noble AS base
RUN apt-get update \
 && apt-get install --yes --no-install-recommends zsh zip unzip libopenblas0-serial libatomic1 \
 && ln -sf /usr/lib/x86_64-linux-gnu/libopenblas.so.0 /usr/lib/x86_64-linux-gnu/libopenblas.so \
 && rm -rf /var/lib/apt/lists/* \
 && sed -i -e "s;/bin/.*sh$;/bin/bash;g" /etc/passwd

# Fills the tail repository by running the build of the merge request pipeline
#   (unit tests, JaCoCo and the regressions profile without the regressions).
#   -DskipITs also leaves out the release that the regressions run against
#   (execution create-release of de.evoal.releng.regressions), which needs the
#   bundle of evoal-lang and Node.js that the build context does not have.
#   The unit tests that read DSL files need both as well (EVOAL_LANG_HOME, which
#   the jobs of the pipeline set) and fail here at once without them.
#   Test failures are ignored, only the dependencies matter. The EvoAl
#   artifacts are removed, the pipeline builds or downloads them.
# mvn runs under tini as subreaper (-s): Kaniko's PID 1 reaps no orphans, so a
#   killed process whose parent has ended stays a zombie, and a test that waits
#   for its end (EvoalLangTest) runs into its time-out. Only this stage has tini.
FROM base AS dependencies
ARG EVOAL_LANGUAGES_VERSION=2027.4.0-SNAPSHOT
RUN apt-get update \
 && apt-get install --yes --no-install-recommends tini \
 && rm -rf /var/lib/apt/lists/*
COPY . /src
WORKDIR /src
RUN tini -s -- mvn --batch-mode -f src/evoal/pom.xml \
        -Dmaven.repo.local=/opt/m2-tail \
        -Dbranch=develop \
        -Devoal.languages.version=${EVOAL_LANGUAGES_VERSION} \
        -Pjacoco,regressions -DskipITs -Dmaven.test.failure.ignore=true \
        flatten:flatten verify \
 && rm -rf /opt/m2-tail/de/evoal \
 && find /opt/m2-tail \( -name "*.lastUpdated" -o -name "resolver-status.properties" \) -delete

FROM base
COPY --from=dependencies /opt/m2-tail /opt/m2-tail

ENTRYPOINT ["/usr/local/bin/mvn-entrypoint.sh"]
CMD ["mvn"]
