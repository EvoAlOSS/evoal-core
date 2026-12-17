# EvoAl runtime image, e.g., as base image of GitLab workspaces (see README.md):
#   Java 25 (JRE), OpenBLAS (for smile) and the Linux package of EvoAl in
#   /opt/evoal, with its Node.js 26 (node/), which runs the language server and
#   evoal-lang (bin/evoal-lang.sh) and needs libatomic1. The pipeline builds it
#   for the branch release (tags nightly and nightly-<commit>) and for every tag
#   (tags <version> and latest) into the project's registry, and
#   image:evoal:github copies nightly, <version> and latest to the public
#   ghcr.io/evoaloss/evoal. Each platform is built natively on its own machine
#   (amd64 by image:evoal, arm64 by image:evoal:arm64 on the arm64 group runner
#   or by hand with build-arm64-image.sh), and the two images are combined into
#   one index by their digests.
#
# Build context: a folder with this Dockerfile and the Linux package of the
#   platform as evoal-<PLATFORM>.zip (in the pipeline the package that the smoke
#   test of its platform downloaded and tested).
#
# Build arguments:
#   - PLATFORM: the package, linux-x86_64 or linux-arm64. It has to match the
#     platform of the build, since the RUN steps run there. No default.
#   - EVOAL_VERSION (<version> or nightly) and EVOAL_REVISION (the commit), shown
#     in the labels of the image.

# The first stage unpacks the package, so that the zip (about 250 MB) stays out
#   of the image: the final stage takes only the unpacked /opt/evoal.
FROM docker.io/library/eclipse-temurin:25-jre-noble AS package

ARG PLATFORM

RUN test -n "$PLATFORM" || { echo "The build argument PLATFORM (linux-x86_64 or linux-arm64) is missing." >&2; exit 1; } \
 && apt-get update \
 && apt-get install --yes --no-install-recommends unzip \
 && rm -rf /var/lib/apt/lists/*

COPY evoal-${PLATFORM}.zip /tmp/evoal.zip
RUN unzip -q /tmp/evoal.zip -d /tmp/unpacked \
 && mv "/tmp/unpacked/evoal-$PLATFORM" /opt/evoal \
 && chmod -R a+rX /opt/evoal

FROM docker.io/library/eclipse-temurin:25-jre-noble

ARG EVOAL_VERSION=unknown
ARG EVOAL_REVISION=unknown

# title and ref.name replace those of the Ubuntu base. The source label links the
#   package on ghcr.io to the repository on GitHub. No licenses label: the image
#   bundles Ubuntu, the JRE, EvoAl's libraries and Node.js, whose licences are in
#   /opt/evoal (licenses/, NOTICE, node/LICENSE)
LABEL org.opencontainers.image.title="EvoAl" \
      org.opencontainers.image.ref.name="$EVOAL_VERSION" \
      org.opencontainers.image.source="https://github.com/EvoAlOSS/evoal-core" \
      org.opencontainers.image.description="EvoAl, a data-science tool-suite for (evolutionary) optimisation, with Java 25, OpenBLAS and Node.js 26" \
      org.opencontainers.image.version="$EVOAL_VERSION" \
      org.opencontainers.image.revision="$EVOAL_REVISION"

# OpenBLAS is the serial variant: the multithreaded default (libopenblas0-pthread)
#   crashes when smile calls it from the JVM (segmentation fault in the example
#   surrogate.adaption-training). The link libopenblas.so is made in the library
#   folder of the platform (x86_64-linux-gnu or aarch64-linux-gnu). unzip stays
#   in the image for its users.
RUN apt-get update \
 && apt-get install --yes --no-install-recommends bash ca-certificates curl git libatomic1 libopenblas0-serial unzip \
 && ln -sf "/usr/lib/$(uname -m)-linux-gnu/libopenblas.so.0" "/usr/lib/$(uname -m)-linux-gnu/libopenblas.so" \
 && rm -rf /var/lib/apt/lists/*

COPY --from=package /opt/evoal /opt/evoal

ENV EVOAL_HOME=/opt/evoal
ENV PATH=/opt/evoal/bin:$PATH

# GitLab workspaces start the container with an arbitrary non-root user (uid 5001
#   by default) in group 0, so the home folder is writable for group 0.
RUN useradd --uid 5001 --gid 0 --create-home --home-dir /home/evoal --shell /bin/bash evoal \
 && chmod -R g+rwX /home/evoal
ENV HOME=/home/evoal
USER 5001
WORKDIR /home/evoal

CMD ["bash"]
