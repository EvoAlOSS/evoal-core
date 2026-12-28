# EvoAl image

Runtime image of EvoAl: Java 25 (JRE), OpenBLAS (for smile) and the Linux
package of EvoAl in `/opt/evoal` (`EVOAL_HOME`, `bin/` is on the `PATH`), with its
Node.js 26 in `node/`, which runs the language server and `evoal-lang.sh`. It runs
as user `evoal` (uid 5001, group 0) in `/home/evoal`. From 2027.4.0 on, a tag
holds one image for amd64 and one for arm64, and Docker picks the one of its
machine, so Macs with Apple silicon run EvoAl without emulation. The results of
the two platforms may differ in the last digits, as OpenBLAS computes with other
kernels on each of them.

| Tag | Content | Platforms |
|---|---|---|
| `nightly` | the branch `release`, updated every night | amd64, arm64 when the arm64 jobs ran for that night (see below) |
| `<version>`, e.g. `2026.4.0` | a release, from 2025.4.0 on | amd64, from 2027.4.0 on and for `2026.4.0` also arm64 |
| `latest` | the newest release | as that release |

The public image is on GitHub's container registry:

```
ghcr.io/evoaloss/evoal:nightly
```

The pipeline builds the image from the Linux package in the package registry
(job `image:evoal`, after the smoke test `evoal:package-smoke-test`) into the
registry of the GitLab project, and `image:evoal:github` copies it to ghcr.io,
see `.gitlab-ci.yml`. The GitLab copy
(`gitlab.informatik.uni-bremen.de:5005/evoal/source/evoal-core/evoal/evoal`) also
has the tag `nightly-<commit>` of every nightly build. It needs a GitLab login
when the project is not public.

The labels `org.opencontainers.image.version` and
`org.opencontainers.image.revision` name the version (or `nightly`) and the commit
of an image.

## Building the image

The `Dockerfile` builds the image of one platform from the Linux package of that
platform. The build argument `PLATFORM` names the package, `linux-x86_64` or
`linux-arm64`, and the build context holds it as `evoal-<PLATFORM>.zip`. Its
`RUN` steps run on the platform of the image, so each platform is built on a
machine of its own (or with emulation). A first stage unpacks the zip, and the
image takes only the unpacked `/opt/evoal`, so the zip is not in its layers. The
build arguments `EVOAL_VERSION` and `EVOAL_REVISION` set the labels.

```sh
cp evoal-<version>-linux-arm64.zip src/docker/evoal/evoal-linux-arm64.zip
docker build --platform linux/arm64 --build-arg PLATFORM=linux-arm64 \
  --build-arg EVOAL_VERSION=<version> --build-arg EVOAL_REVISION=<commit> \
  -t evoal:<version> src/docker/evoal
```

## The arm64 image

The project's runners are amd64. The arm64 image is built natively by the first
two of these jobs on the arm64 group runner (tag `arm64`, protected refs only),
which runs only at times as it is started by hand. The third runs on the amd64
runners:

1. `evoal:package-smoke-test:arm64-native` runs the smoke test of
   `evoal:package-smoke-test` with the package `linux-arm64`, the Java examples
   included. Both smoke tests run the examples `surrogate.adaption-training`
   (smile with OpenBLAS) and `surrogate.onnx.simple` (ONNX Runtime), so that
   both native libraries are tested on each platform.
2. `image:evoal:arm64` builds the arm64 image from that package with Kaniko and
   pushes it to the GitLab tag `<version>-arm64` (`nightly-<commit>-arm64` for
   `release`).
3. `image:evoal:multi-platform` combines it by digest with the amd64 image of
   `image:evoal` into one index, and pushes the index to the GitLab tags of the
   pipeline and, after `image:evoal:github`, to those on ghcr.io. The amd64 image
   keeps the digest that the pipeline built and tested.

On tags the jobs start by themselves and may fail: if the runner is not online,
GitLab drops the jobs on it as stuck after about an hour and does not retry them,
the pipeline passes with a warning, and the tag holds amd64 only until the jobs
are retried by hand. On `release` they are started by hand.

Every `release` pipeline replaces the nightly package. The smoke tests therefore
check that the package was built from the commit of their pipeline
(`git.commit.id` of the `core.main` jar). If a newer pipeline has replaced the
package before the jobs of an older one are started, the smoke test fails with
both commits. Start the jobs of the newer pipeline instead.

Kaniko does not build reproducibly. A retry of `image:evoal` after
`image:evoal:multi-platform` pushes an amd64 image with a new digest over the
index on GitLab, while ghcr.io keeps the old index, so a rerun of
`image:evoal:multi-platform` alone pushes nothing. Retry `image:evoal`, then
`image:evoal:github`, then `image:evoal:multi-platform`, the last within a week,
while the artifact `image-arm64.digest` of `image:evoal:arm64` exists. A retry of
`image:evoal:github` alone copies the index again.

The jobs run `build-arm64-image.sh` (usage in its header), which is also the
fallback by hand on a Mac with Apple silicon or another arm64 machine, with
docker and crane logged in to both registries:

```sh
REGISTRY=gitlab.informatik.uni-bremen.de:5005/evoal/source/evoal-core/evoal/evoal
src/docker/evoal/build-arm64-image.sh build evoal-<version>-linux-arm64.zip \
  "$REGISTRY:<version>-arm64" arm64.digest <version> <commit of the tag>
src/docker/evoal/build-arm64-image.sh combine "$REGISTRY:<version>" \
  "$REGISTRY@$(cat arm64.digest)" \
  "$REGISTRY:<version>" "$REGISTRY:latest" \
  ghcr.io/evoaloss/evoal:<version> ghcr.io/evoaloss/evoal:latest
```

`<commit of the tag>` is the full commit hash of 40 characters, as the pipeline
labels the amd64 image with `$CI_COMMIT_SHA`. `combine` pushes nothing if a
destination holds another amd64 image than the tag `<version>` or if the two
images name different commits.

## Running an example

```sh
docker run --rm -it ghcr.io/evoaloss/evoal:nightly
cp -r "$EVOAL_HOME/examples/random-search" . && cd random-search
evoal run search.ol --output output --seed 42
bash 01-run-search.sh
evoal-lang.sh check search.ol
```

`evoal run` is the launcher of the release (README of `de.evoal.core.main`,
`evoal run --help`), and `01-run-search.sh` runs the example with the older
script `evoal-search.sh`. Both work with `nightly` and the releases from
2027.4.0 on. For older releases, see
[Releases before 2027.4.0](#releases-before-202740).

A Java debugger outside the container can only connect with the host `*`,
e.g. `docker run -p 5005:5005 ...` and `evoal run search.ol --output output
--jdwp='*:5005'`. Anyone who reaches the port can then run code in EvoAl, so
publish it only to this machine, e.g. `-p 127.0.0.1:5005:5005`.

## Releases before 2027.4.0

The images of 2025.4.0, 2025.10.0 and 2026.4.0 were built by hand on 2026-12-04,
not by the pipeline. Their tags are older than `image:evoal`, so a new run of an
old tag pipeline does not touch them. 2024.10.0 has no Linux package and no image.

They were built from:

- the release asset `evoal-<version>-linux-x86_64.zip` on GitHub (the same file as
  in the package registry) as `evoal.zip` in the build context
- the Dockerfile of commit `e63c7b4f` with the build arguments
  `EVOAL_VERSION=<version>` and `EVOAL_REVISION=<commit of the tag>`. For arm64
  (only 2026.4.0), the OpenBLAS link uses `/usr/lib/$(uname -m)-linux-gnu`
  instead of `/usr/lib/x86_64-linux-gnu`. The Linux package of 2026.4.0 also runs on
  arm64: onnxruntime, snappy-java and jansi bring their native libraries for both
  platforms, and OpenBLAS comes from Ubuntu. A package with native jars for x86_64
  only does not.
- this layer on top:

  ```dockerfile
  USER 0
  RUN chmod a+x /opt/evoal/bin/*.sh
  ENV OPENBLAS_NUM_THREADS=1
  USER 5001
  ```

  The packages before 2027.4.0 do not mark the scripts in `bin/` as executable,
  and the Dockerfile of `e63c7b4f` does not make them executable. 2025.4.0 and
  2025.10.0 bring their own multithreaded OpenBLAS, which crashes in the example
  `surrogate.adaption-training` unless it runs with one thread.
- `docker buildx build --platform linux/amd64`, for 2026.4.0 also
  `linux/arm64`, both combined into one index with
  `docker buildx imagetools create`

Their example scripts set `EVOAL_HOME` from their own folder and fail in a copy.
In a copy, run the command of the script instead:

```sh
docker run --rm -it ghcr.io/evoaloss/evoal:2026.4.0
cp -r "$EVOAL_HOME/examples/search-with-hill-climbing" . && cd search-with-hill-climbing
evoal-search.sh . search.ol output
```

The example `surrogate.adaption-training` of 2026.4.0 is broken in the release
itself (`training.mll` fails its validation), not in the image.

## GitLab workspaces

A project uses the image as the main container of its workspaces with a
`.devfile.yaml` in its root:

```yaml
schemaVersion: 2.2.0
components:
  - name: evoal
    attributes:
      gl/inject-editor: true
    container:
      image: ghcr.io/evoaloss/evoal:nightly
      memoryLimit: 4Gi
      cpuLimit: "2"
```

Workspaces start the container with an arbitrary non-root user. The home
folder is writable for group 0, EvoAl is readable for everyone.
