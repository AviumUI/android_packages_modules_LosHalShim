#!/usr/bin/env python3
# Copyright (C) 2026 The AviumUI Project
# SPDX-License-Identifier: Apache-2.0
"""Generate org.lineageos.platform.internal.R and lineageos.platform.R from LosHalShimRes.apk.

Parses `aapt2 dump resources` on the compiled LosHalShimRes resource APK (package ID 0x3f)
and emits exact `public static final int` resource IDs so LineageOS device apps and Parts
APKs compile and resolve live RRO-overlaid resources from LosHalShimRes without creating any
`package="lineageos.platform"` APK.
"""

import argparse
from collections import defaultdict
import os
import re
import subprocess
import sys

RESOURCE_LINE_RE = re.compile(
    r"^\s*resource\s+(0x[0-9a-fA-F]+)\s+([a-zA-Z0-9_]+)/([a-zA-Z0-9_.$]+)\b"
)

TARGET_PACKAGES = (
    "org.lineageos.platform.internal",
    "lineageos.platform",
)


def parse_resources(aapt2_path: str, apk_path: str) -> dict[str, list[tuple[str, str]]]:
    proc = subprocess.run(
        [aapt2_path, "dump", "resources", apk_path],
        check=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )
    by_type: dict[str, dict[str, str]] = defaultdict(dict)
    for line in proc.stdout.splitlines():
        match = RESOURCE_LINE_RE.match(line)
        if not match:
            continue
        res_id, res_type, raw_name = match.groups()
        java_name = raw_name.replace(".", "_")
        by_type[res_type][java_name] = res_id.lower()

    if not by_type:
        raise RuntimeError(f"No resources parsed from {apk_path}")

    return {
        res_type: sorted(entries.items(), key=lambda item: item[0])
        for res_type, entries in sorted(by_type.items(), key=lambda item: item[0])
    }


def render_r_java(package_name: str, resources: dict[str, list[tuple[str, str]]]) -> str:
    lines = [
        "/* AUTO-GENERATED FILE from LosHalShimRes.apk (package ID 0x3f). DO NOT MODIFY. */",
        "",
        f"package {package_name};",
        "",
        "/**",
        " * Bridged resource IDs mapped identically to {@code org.avium.loshalshim.res}",
        " * (package ID {@code 0x3f}) for LineageOS compatibility without a separate",
        " * {@code lineageos.platform} APK.",
        " */",
        "public final class R {",
        "    private R() {",
        "    }",
    ]
    for res_type, entries in resources.items():
        lines.append("")
        lines.append(f"    public static final class {res_type} {{")
        lines.append(f"        private {res_type}() {{")
        lines.append("        }")
        for name, res_id in entries:
            lines.append(f"        public static final int {name} = {res_id};")
        lines.append("    }")
    lines.append("}")
    lines.append("")
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Generate LineageOS R.java bridges from LosHalShimRes.apk"
    )
    parser.add_argument("--aapt2", required=True, help="Path to aapt2 host binary")
    parser.add_argument("--apk", required=True, help="Path to LosHalShimRes resource APK")
    parser.add_argument("--out-dir", required=True, help="Output source root directory")
    args = parser.parse_args()

    resources = parse_resources(args.aapt2, args.apk)
    for pkg in TARGET_PACKAGES:
        pkg_dir = os.path.join(args.out_dir, *pkg.split("."))
        os.makedirs(pkg_dir, exist_ok=True)
        out_file = os.path.join(pkg_dir, "R.java")
        with open(out_file, "w", encoding="utf-8") as f:
            f.write(render_r_java(pkg, resources))
    return 0


if __name__ == "__main__":
    sys.exit(main())
