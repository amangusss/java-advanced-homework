#!/usr/bin/env bash
# Runs the tests of all three tasks, no manual steps and no network needed.
# Extra Maven arguments are passed through, e.g.:  ./run-all-tests.sh -Djacoco.skip=true -DforkCount=0
#   (those two are needed on a Windows account whose name contains a parenthesis)
# Opt-in smoke test against the real Wikidata:  ./run-all-tests.sh -Dwikidata.live=true
set -u
cd "$(dirname "$0")"
failed=()
for task in task-01-etl task-02-api task-03-backpressure; do
    echo "=================== $task"
    (cd "$task" && mvn -B -q verify "$@") || failed+=("$task")
done
echo "==================="
if [ ${#failed[@]} -eq 0 ]; then
    echo "ALL TASKS PASSED"
else
    echo "FAILED: ${failed[*]}"
    exit 1
fi
