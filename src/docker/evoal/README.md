# EvoAl image

Runtime image of EvoAl: Java 25 (JRE), OpenBLAS (for smile) and the Linux
package of EvoAl in `/opt/evoal` (`EVOAL_HOME`, `bin/` is on the `PATH`). It runs
as user `evoal` (uid 5001, group 0) in `/home/evoal`. The image is built for
amd64 only, so Macs with Apple silicon run it with emulation.

| Tag | Content |
|---|---|
| `nightly` | the branch `release`, updated every night |
| `<version>`, e.g. `2027.4.0` | a release (from 2027.4.0 on) |
| `latest` | the newest release (from 2027.4.0 on) |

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
```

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
