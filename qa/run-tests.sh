#!/usr/bin/env bash
# Runs the whole suite in parallel groups, each with its own scratch database. Usage: qa/run-tests.sh
# Set MVN if Maven is not on the PATH.
cd "$(dirname "$0")/.." || exit 1
MVN="${MVN:-mvn}"
"$MVN" -q -f qa/pom.xml test-compile || exit 1
run() { "$MVN" -f qa/pom.xml surefire:test "-Dqa.run=$1" "-Dtest=$2" > "qa/target/$1.log" 2>&1; }
pids=()
# Groups of about equal length. A new test class must be added to one of them.
run 1 'QueueTest,!QueueTest#lastBroadcastIsCurrent,DurabilityTest,TransactionTest' & pids+=($!)
run 2 'QueueTest#lastBroadcastIsCurrent,DeleteAndImageTest,PatientTest' & pids+=($!)
run 3 'SaveCheckupTest,SecurityTest' & pids+=($!)
run 4 'SessionTest,AdminDataTest' & pids+=($!)
status=0
for p in "${pids[@]}"; do wait "$p" || status=1; done
grep -ahE "^\[ERROR\]   |^\[(INFO|ERROR|WARNING)\] Tests run:.*[0-9]$|COMPILATION|BUILD ERROR" qa/target/{1,2,3,4}.log
exit $status
