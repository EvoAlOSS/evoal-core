# EvoAl runtime image, e.g., as base image of GitLab workspaces (see README.md):
#   Java 25 (JRE), OpenBLAS (for smile) and the Linux package of EvoAl in
#   /opt/evoal. The pipeline builds it for the branch release (tags nightly and
#   nightly-<commit>) and for every tag (tags <version> and latest) into the
#   project's registry, and image:evoal:github copies nightly, <version> and
#   latest to the public ghcr.io/evoaloss/evoal.
#
# Build context: a folder with the Linux package as evoal.zip (in the pipeline the
#   package that evoal:package-smoke-test downloaded and tested).
#
# Build arguments: EVOAL_VERSION (<version> or nightly) and EVOAL_REVISION (the
#   commit), shown in the labels of the image.

FROM docker.io/library/eclipse-temurin:25-jre-noble

ARG EVOAL_VERSION=unknown
ARG EVOAL_REVISION=unknown

# title and ref.name replace those of the Ubuntu base. The source label links the
#   package on ghcr.io to the repository on GitHub. No licenses label: the image
#   bundles Ubuntu, the JRE and EvoAl's libraries, whose licences are in
#   /opt/evoal (licenses/, NOTICE)
LABEL org.opencontainers.image.title="EvoAl" \
      org.opencontainers.image.ref.name="$EVOAL_VERSION" \
      org.opencontainers.image.source="https://github.com/EvoAlOSS/evoal-core" \
      org.opencontainers.image.description="EvoAl, a data-science tool-suite for (evolutionary) optimisation, with Java 25 and OpenBLAS" \
      org.opencontainers.image.version="$EVOAL_VERSION" \
      org.opencontainers.image.revision="$EVOAL_REVISION"

# OpenBLAS is the serial variant: the multithreaded default (libopenblas0-pthread)
#   crashes when smile calls it from the JVM (segmentation fault in the example
#   surrogate.adaption-training).
RUN apt-get update \
 && apt-get install --yes --no-install-recommends bash ca-certificates curl git libopenblas0-serial unzip \
 && ln -sf /usr/lib/x86_64-linux-gnu/libopenblas.so.0 /usr/lib/x86_64-linux-gnu/libopenblas.so \
 && rm -rf /var/lib/apt/lists/*

# The package stores no execute bits (jar does not keep them, #391), so the
#   scripts in bin/ are made executable here: they are on the PATH.
COPY evoal.zip /tmp/evoal.zip
RUN unzip -q /tmp/evoal.zip -d /opt \
 && mv /opt/evoal-linux-x86_64 /opt/evoal \
 && rm /tmp/evoal.zip \
 && chmod -R a+rX /opt/evoal \
 && chmod a+x /opt/evoal/bin/*.sh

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
