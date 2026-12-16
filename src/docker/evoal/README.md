# EvoAl image

Runtime image of EvoAl: Java 25 (JRE), OpenBLAS (for smile) and the Linux
package of EvoAl in `/opt/evoal` (`EVOAL_HOME`, `bin/` is on the `PATH`), with its
Node.js 26 in `node/`, which runs the language server and `evoal-lang.sh`. It runs
as user `evoal` (uid 5001, group 0) in `/home/evoal`. The images are built for
amd64, `2026.4.0` (and so `latest`) also for arm64. Macs with Apple silicon run
`nightly` and the other releases with emulation.

| Tag | Content | Platforms |
|---|---|---|
| `nightly` | the branch `release`, updated every night | amd64 |
| `<version>`, e.g. `2026.4.0` | a release, from 2025.4.0 on | amd64, `2026.4.0` also arm64 |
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

## Running an example

```sh
docker run --rm -it ghcr.io/evoaloss/evoal:nightly
cp -r "$EVOAL_HOME/examples/random-search" . && cd random-search
bash 01-run-search.sh
evoal-lang.sh check search.ol
```

This works with `nightly` and the releases from 2027.4.0 on. For older releases,
see [Releases before 2027.4.0](#releases-before-202740).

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
