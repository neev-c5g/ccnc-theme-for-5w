#!/bin/sh
set -eu
project=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
workspace=$(CDPATH= cd -- "$project/.." && pwd)
jdk="$workspace/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
out=$(mktemp -d "${TMPDIR:-/tmp}/split-pager-test.XXXXXX")
trap 'rm -rf "$out"' EXIT HUP INT TERM
"$jdk/javac" --release 8 -d "$out" $(find "$project/tests/pager-stubs" -name '*.java') "$project/app/src/kr/blackr/split/addons/PageOrdering.java" "$project/app/src/kr/blackr/split/addons/AddonPager.java" "$project/tests/AddonPagerWrapTest.java"
"$jdk/java" -cp "$out" kr.blackr.split.addons.AddonPagerWrapTest
