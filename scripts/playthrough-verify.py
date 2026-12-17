"""Reports every step of docs/playthrough.md from the last unit, game and server test results.

Usage: playthrough-verify.py <repo> <steps.tsv> [skipped]. Each line of the steps file names the
checks that cover a step. A step passes when all of them passed, and the exit code is 1 otherwise.
The optional last argument lists, comma separated, the parts of game scenario names that the run
left out on purpose. A step that depends on one of them and has nothing failing shows as skipped.
"""
import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

repo, steps_file = sys.argv[1], sys.argv[2]
skipped = [part for part in (sys.argv[3] if len(sys.argv) > 3 else "").split(",") if part]


def report(path):
    results = {}
    if os.path.exists(path):
        for line in open(path):
            match = re.match(r"(PASS|FAIL)\s+(\S+)", line)
            if match:
                results[match.group(2)] = match.group(1)
    return results


game = report(os.path.join(repo, "build/game-tests/report.txt"))
# The server phases each write their own report. A missing one is not an error, and a FAIL in any
# phase wins over a PASS of the same scenario.
server = {}
for name in ("report.txt", "report-after-restart.txt", "report-worldgen.txt"):
    for scenario, state in report(os.path.join(repo, "build/server-tests", name)).items():
        if server.get(scenario) != "FAIL":
            server[scenario] = state
unit = {}
for path in glob.glob(os.path.join(repo, "build/test-results/test/TEST-*.xml")):
    for case in ET.parse(path).getroot().iter("testcase"):
        name = case.get("classname").rsplit(".", 1)[-1]
        failed = case.find("failure") is not None or case.find("error") is not None
        if failed or name not in unit:
            unit[name] = "FAIL" if failed else "PASS"


# So Many Enchantments has no cost file in the playthrough, so the mod reports each of its enchantments.
# Those reports, and the join warning they cause, are the only ones the playthrough expects.
SME_MISSING = re.compile(
    r"ERROR\].*immersiveenchanting\]: enchantment_costs/somanyenchantments/\S+ is missing: "
    r"no cost file for somanyenchantments:"
)
COST_WARNING = "There are invalid or missing enchantment cost files"


def warnings():
    """The warning lines the dedicated run produced, or None when it left no logs."""
    client = os.path.join(repo, "run/server-tests/client/logs/latest.log")
    console = os.path.join(repo, "build/server-tests/server-console.txt")
    if not os.path.exists(client) or not os.path.exists(console):
        return None
    chat = [l for l in open(client, errors="replace") if re.search(r"\[CHAT\] \[ImmersiveEnchanting\]", l, re.I)]
    errors = [l for l in open(console, errors="replace") if re.search(r"ERROR\] \[immersiveenchanting\]", l, re.I)]
    others = [l for l in errors if not SME_MISSING.search(l)]
    # The join warning is about missing cost files of any id, so it is expected only when all of them are SME's.
    found = [l for l in chat if not (COST_WARNING in l and not others)]
    return found + others


def check(item):
    kind, _, name = item.partition(":")
    if kind == "game" and any(part in name for part in skipped) and name not in game:
        return "SKIP"
    if kind == "log":
        found = warnings()
        return "MISSING" if found is None else ("FAIL" if found else "PASS")
    return {"game": game, "server": server, "unit": unit}[kind].get(name, "MISSING")


counts = {"PASS": 0, "SKIP": 0, "FAIL": 0, "MISSING": 0}
for line in open(steps_file):
    if line.startswith("#") or not line.strip():
        continue
    step, text, items = line.rstrip("\n").split("\t")
    names = items.split(",")
    states = [check(item) for item in names]
    state = (
        "FAIL"
        if "FAIL" in states
        else "MISSING"
        if "MISSING" in states
        else "SKIP"
        if "SKIP" in states
        else "PASS"
    )
    counts[state] += 1
    print(f"{state:<7} step {step:>2}  {text}")
    for item, one in zip(names, states):
        if one != "PASS":
            print(f"          {one}: {item}")
print()
skips = f", {counts['SKIP']} skipped" if skipped else ""
print(f"{counts['PASS']} steps pass{skips}, {counts['FAIL']} fail, {counts['MISSING']} have no result")
print("Steps 1 and 4 are the setup the script does. The by-hand looks are at the top of docs/playthrough.md.")
sys.exit(0 if counts["FAIL"] == 0 and counts["MISSING"] == 0 else 1)
