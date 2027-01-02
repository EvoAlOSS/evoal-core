# Selection of ci/clean-snapshots.sh: what the cleanup of the package registry deletes. The functions only
#   select, so that ci/clean-snapshots-test.sh can test them without GitLab. Input and output are in the
#   format of the REST API of GitLab.

# snapshot_packages($branches): of a list of packages, the Maven packages with a version <version>-SNAPSHOT
#   whose name starts with the folder of one of the branches (develop/de/evoal/core.main), with their branch.
def snapshot_packages($branches):
  map(select(.package_type == "maven")
      | select((.version // "") | endswith("-SNAPSHOT"))
      | (.name | split("/")) as $path
      | select(($path | length) > 1 and any($branches[]; . == $path[0]))
      | {id, name, version, branch: $path[0]});

# build($package): the timestamp of the build of a file, e.g. 20270102.093655 for
#   core.main-2027.4.0-rc1-20270102.093655-12-sources.jar, or null if the name does not have exactly this
#   form (maven-metadata.xml).
def build($package):
  (($package.name | split("/") | last) + "-" + ($package.version | rtrimstr("SNAPSHOT"))) as $prefix
  | .file_name
  | if startswith($prefix)
    then [ltrimstr($prefix) | capture("^(?<timestamp>[0-9]{8}\\.[0-9]{6})-[0-9]+[-.]")] | .[0].timestamp
    else null
    end;

# old_files($package; $keep): of the list of all files of a package, the files of all builds but the $keep
#   newest ones, the oldest build first. Files without a timestamp are never part of it.
def old_files($package; $keep):
  map({id, file_name, size, build: build($package)} | select(.build != null))
  | group_by(.build)
  | .[:([length - $keep, 0] | max)]
  | add // [];
