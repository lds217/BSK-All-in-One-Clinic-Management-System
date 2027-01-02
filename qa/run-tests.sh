#!/usr/bin/env bash
# Runs the whole suite in parallel groups, each with its own scratch database. Usage: qa/run-tests.sh
# One group only (GitHub runs each on its own machine): qa/run-tests.sh 3
# Set MVN if Maven is not on the PATH.
cd "$(dirname "$0")/.." || exit 1
MVN="${MVN:-mvn}"
# Groups of about equal length. A new test class must be added to one of them.
# A new group must also be added to .github/workflows/tests.yml.
tests=(
  [1]='QueueTest,!QueueTest#lastBroadcastIsCurrent,DurabilityTest,TransactionTest'
  [2]='QueueTest#lastBroadcastIsCurrent,DeleteAndImageTest,VisitImagesTest,PatientTest,PatientSearchTest,DuplicatePatientPromptTest,NameSearchSyncTest'
  [3]='SaveCheckupTest,SecurityTest,VisitShareTest,UltrasoundFolderTest'
  [4]='SessionTest,AdminDataTest,SummaryTest,DateRangeTest,TemplateTest,PrescriptionInputTest,RoomCallsTest,CallPageTest,CallVoiceTest,PortCheckTest'
)
groups=("${!tests[@]}")
if [ $# -gt 0 ]; then
  [ -n "${tests[$1]}" ] || { echo "No test group '$1'"; exit 1; }
  groups=("$1")
fi
"$MVN" -q -f qa/pom.xml test-compile || exit 1
run() { "$MVN" -f qa/pom.xml surefire:test "-Dqa.run=$1" "-Dtest=${tests[$1]}" > "qa/target/$1.log" 2>&1; }
pids=()
for g in "${groups[@]}"; do run "$g" & pids+=($!); done
status=0
for p in "${pids[@]}"; do wait "$p" || status=1; done
for g in "${groups[@]}"; do
  grep -aE "^\[ERROR\]   |^\[(INFO|ERROR|WARNING)\] Tests run:.*[0-9]$|COMPILATION|BUILD ERROR" "qa/target/$g.log"
done
exit $status
